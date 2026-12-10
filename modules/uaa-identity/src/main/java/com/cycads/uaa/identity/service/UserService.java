package com.cycads.uaa.identity.service;

import com.cycads.uaa.common.api.PageResult;
import com.cycads.uaa.common.exception.BusinessException;
import com.cycads.uaa.common.exception.ErrorCode;
import com.cycads.uaa.identity.command.UserCommand;
import com.cycads.uaa.identity.entity.Organization;
import com.cycads.uaa.identity.entity.Role;
import com.cycads.uaa.identity.entity.User;
import com.cycads.uaa.identity.entity.UserRole;
import com.cycads.uaa.identity.entity.UserStatus;
import com.cycads.uaa.identity.repository.OrganizationRepository;
import com.cycads.uaa.identity.repository.RolePermissionRepository;
import com.cycads.uaa.identity.repository.RoleRepository;
import com.cycads.uaa.identity.repository.UserRepository;
import com.cycads.uaa.identity.repository.UserRoleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 用户领域服务。承载账号生命周期、凭据变更与登录风控。
 */
@Service
@Transactional
public class UserService {

    public static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final OrganizationRepository organizationRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       UserRoleRepository userRoleRepository,
                       RoleRepository roleRepository,
                       RolePermissionRepository rolePermissionRepository,
                       OrganizationRepository organizationRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.organizationRepository = organizationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PageResult<User> search(String keyword, String status, Long orgId, int page, int size) {
        int currentPage = Math.max(page, 1);
        int pageSize = Math.min(Math.max(size, 1), 200);
        Pageable pageable = PageRequest.of(currentPage - 1, pageSize, Sort.by(Sort.Direction.DESC, "id"));
        Page<User> result = userRepository.search(keyword == null ? "" : keyword.trim(), parseStatus(status), orgId, pageable);
        return PageResult.of(result.getContent(), result.getTotalElements(), currentPage, pageSize);
    }

    @Transactional(readOnly = true)
    public User get(Long id) {
        return userRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "用户不存在"));
    }

    @Transactional(readOnly = true)
    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsernameAndDeletedFalse(username);
    }

    @Transactional(readOnly = true)
    public long count() {
        return userRepository.countByDeletedFalse();
    }

    /**
     * 创建用户。
     *
     * <p>密码以 BCrypt 存储，长度不足 {@link #MIN_PASSWORD_LENGTH} 会被拒绝；
     * 用户名全局唯一，删除后原用户名不会被复用（删除时会做重命名）。</p>
     */
    public User create(UserCommand command) {
        String username = requireText(command.username(), "用户名不能为空").trim();
        if (userRepository.existsByUsernameAndDeletedFalse(username)) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名已存在");
        }
        validatePasswordStrength(command.password());

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(command.password()));
        user.setPasswordUpdatedAt(LocalDateTime.now());
        applyProfile(user, command);
        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.save(user);

        if (command.roleIds() != null) {
            assignRoles(saved.getId(), command.roleIds());
        }
        return saved;
    }

    /**
     * 更新用户资料。
     *
     * <p>密码留空表示不变更；非空时必须满足长度要求，并重新计算摘要。</p>
     */
    public User update(Long id, UserCommand command) {
        User user = get(id);
        applyProfile(user, command);
        if (command.password() != null && !command.password().isBlank()) {
            validatePasswordStrength(command.password());
            user.setPassword(passwordEncoder.encode(command.password()));
            user.setPasswordUpdatedAt(LocalDateTime.now());
            user.setMustChangePassword(true);
        }
        if (command.roleIds() != null) {
            assignRoles(id, command.roleIds());
        }
        return userRepository.save(user);
    }

    private void applyProfile(User user, UserCommand command) {
        user.setRealName(command.realName());
        user.setNickname(command.nickname());
        user.setEmail(command.email());
        user.setPhone(command.phone());
        user.setAvatar(command.avatar());
        user.setOrgId(command.orgId());
        user.setRemark(command.remark());
    }

    public void delete(Long id) {
        User user = get(id);
        if ("admin".equalsIgnoreCase(user.getUsername())) {
            throw new BusinessException("内置管理员账号不允许删除");
        }
        user.setDeleted(true);
        String suffix = "#deleted#" + System.currentTimeMillis();
        String base = user.getUsername();
        int maxBase = Math.max(64 - suffix.length(), 1);
        user.setUsername((base.length() > maxBase ? base.substring(0, maxBase) : base) + suffix);
        userRepository.save(user);
        userRoleRepository.deleteByUserId(id);
    }

    /**
     * 管理员重置密码。
     *
     * @param mustChange 为 true 时标记强制修改，用户下次登录控制台会看到提示
     */
    public void resetPassword(Long id, String rawPassword, boolean mustChange) {
        validatePasswordStrength(rawPassword);
        User user = get(id);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setPasswordUpdatedAt(LocalDateTime.now());
        user.setMustChangePassword(mustChange);
        user.setFailedCount(0);
        if (user.getStatus() == UserStatus.LOCKED) {
            user.setStatus(UserStatus.ACTIVE);
            user.setLockedUntil(null);
        }
        userRepository.save(user);
    }

    public void changePassword(Long id, String oldPassword, String newPassword) {
        User user = get(id);
        if (oldPassword == null || !passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        validatePasswordStrength(newPassword);
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setPasswordUpdatedAt(LocalDateTime.now());
        user.setMustChangePassword(false);
        userRepository.save(user);
    }

    public void updateStatus(Long id, String status) {
        User user = get(id);
        UserStatus target = parseStatus(status);
        if (target == null) {
            throw new BusinessException("状态值不合法");
        }
        user.setStatus(target);
        if (target == UserStatus.ACTIVE) {
            user.setFailedCount(0);
            user.setLockedUntil(null);
        }
        userRepository.save(user);
    }

    /**
     * 解锁账号：清零失败计数并恢复为正常状态。
     *
     * <p>仅对因连续失败触发的锁定有意义；被管理员手工禁用的账号不会被此方法恢复。</p>
     */
    public void unlock(Long id) {
        User user = get(id);
        user.setStatus(UserStatus.ACTIVE);
        user.setFailedCount(0);
        user.setLockedUntil(null);
        userRepository.save(user);
    }

    /**
     * 覆盖式分配角色：先清空再写入，传空集合等于收回全部角色。
     */
    public void assignRoles(Long userId, List<Long> roleIds) {
        get(userId);
        List<Long> distinct = roleIds == null ? List.of() : roleIds.stream().distinct().toList();
        for (Long roleId : distinct) {
            if (roleRepository.findByIdAndDeletedFalse(roleId).isEmpty()) {
                throw new BusinessException("角色不存在：" + roleId);
            }
        }
        userRoleRepository.deleteByUserId(userId);
        if (!distinct.isEmpty()) {
            List<UserRole> links = new ArrayList<>();
            for (Long roleId : distinct) {
                links.add(new UserRole(userId, roleId));
            }
            userRoleRepository.saveAll(links);
        }
    }

    @Transactional(readOnly = true)
    public List<Role> rolesOf(Long userId) {
        return userRoleRepository.findRolesByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<Long> roleIdsOf(Long userId) {
        return userRoleRepository.findByUserId(userId).stream().map(UserRole::getRoleId).toList();
    }

    @Transactional(readOnly = true)
    public List<String> permissionCodesOf(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return List.of();
        }
        return rolePermissionRepository.findPermissionCodesByRoleIds(roleIds).stream().distinct().toList();
    }

    @Transactional(readOnly = true)
    public String orgPathOf(Long orgId) {
        if (orgId == null) {
            return null;
        }
        return organizationRepository.findByIdAndDeletedFalse(orgId)
                .map(Organization::getFullPath)
                .orElse(null);
    }

    /**
     * 登录成功：刷新登录痕迹并清除失败计数。
     */
    public void markLoginSuccess(Long userId, String ip) {
        userRepository.findByIdAndDeletedFalse(userId).ifPresent(user -> {
            user.setLastLoginAt(LocalDateTime.now());
            user.setLastLoginIp(ip);
            user.setFailedCount(0);
            user.setLockedUntil(null);
            if (user.getStatus() == UserStatus.LOCKED) {
                user.setStatus(UserStatus.ACTIVE);
            }
            userRepository.save(user);
        });
    }

    /**
     * 登录失败：累计失败次数，达到阈值后锁定账号。
     *
     * @return 是否因此次失败锁定
     */
    public boolean registerLoginFailure(Long userId, int maxAttempts, int lockMinutes) {
        Optional<User> found = userRepository.findByIdAndDeletedFalse(userId);
        if (found.isEmpty()) {
            return false;
        }
        User user = found.get();
        int failures = user.getFailedCount() + 1;
        user.setFailedCount(failures);
        boolean locked = false;
        if (failures >= maxAttempts) {
            user.setStatus(UserStatus.LOCKED);
            user.setLockedUntil(LocalDateTime.now().plusMinutes(lockMinutes));
            locked = true;
        }
        userRepository.save(user);
        return locked;
    }

    /**
     * 读取账号时顺带解除已到期的自动锁定。
     */
    public User loadForAuthentication(String username) {
        Optional<User> found = userRepository.findByUsernameAndDeletedFalse(username);
        if (found.isEmpty()) {
            return null;
        }
        User user = found.get();
        if (user.getStatus() == UserStatus.LOCKED
                && user.getLockedUntil() != null
                && user.getLockedUntil().isBefore(LocalDateTime.now())) {
            user.setStatus(UserStatus.ACTIVE);
            user.setFailedCount(0);
            user.setLockedUntil(null);
            user = userRepository.save(user);
        }
        return user;
    }

    /**
     * 联邦登录自动建号：没有本地密码，只能通过已绑定的第三方身份登录。
     *
     * <p>用户名冲突时自动加序号后缀；默认角色 / 组织来自身份源配置，可为空。</p>
     */
    @Transactional
    public User createFederated(String username, String nickname, String email, String avatar,
                                Long orgId, Long roleId) {
        String base = requireText(username, "用户名不能为空").trim();
        String candidate = base;
        int seq = 1;
        while (userRepository.existsByUsernameAndDeletedFalse(candidate)) {
            candidate = base + "_" + seq++;
        }
        User user = new User();
        user.setUsername(candidate);
        user.setNickname(nickname);
        user.setEmail(email);
        user.setAvatar(avatar);
        user.setOrgId(orgId);
        user.setStatus(UserStatus.ACTIVE);
        user.setRemark("第三方登录自动创建");
        User saved = userRepository.save(user);
        if (roleId != null) {
            assignRoles(saved.getId(), List.of(roleId));
        }
        return saved;
    }

    private void validatePasswordStrength(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new BusinessException("密码长度不得少于 " + MIN_PASSWORD_LENGTH + " 位");
        }
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(message);
        }
        return value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static UserStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return UserStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("状态值不合法：" + status);
        }
    }
}
