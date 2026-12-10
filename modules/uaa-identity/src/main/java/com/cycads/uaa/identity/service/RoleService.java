package com.cycads.uaa.identity.service;

import com.cycads.uaa.common.exception.BusinessException;
import com.cycads.uaa.common.exception.ErrorCode;
import com.cycads.uaa.identity.command.RoleCommand;
import com.cycads.uaa.identity.entity.Role;
import com.cycads.uaa.identity.entity.RolePermission;
import com.cycads.uaa.identity.repository.ClientRoleRepository;
import com.cycads.uaa.identity.repository.PermissionRepository;
import com.cycads.uaa.identity.repository.RolePermissionRepository;
import com.cycads.uaa.identity.repository.RoleRepository;
import com.cycads.uaa.identity.repository.UserRoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 角色领域服务。角色可全局（appId 为空）或归属某个应用。
 */
@Service
@Transactional
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserRoleRepository userRoleRepository;
    private final ClientRoleRepository clientRoleRepository;

    public RoleService(RoleRepository roleRepository,
                       PermissionRepository permissionRepository,
                       RolePermissionRepository rolePermissionRepository,
                       UserRoleRepository userRoleRepository,
                       ClientRoleRepository clientRoleRepository) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.userRoleRepository = userRoleRepository;
        this.clientRoleRepository = clientRoleRepository;
    }

    @Transactional(readOnly = true)
    public List<Role> list(String keyword, Long appId) {
        return roleRepository.search(keyword == null ? "" : keyword.trim(), appId);
    }

    @Transactional(readOnly = true)
    public Optional<Role> findByCode(String code, Long appId) {
        return appId == null
                ? roleRepository.findByAppIdIsNullAndCodeAndDeletedFalse(code)
                : roleRepository.findByAppIdAndCodeAndDeletedFalse(appId, code);
    }

    @Transactional(readOnly = true)
    public Role get(Long id) {
        return roleRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "角色不存在"));
    }

    public Role create(RoleCommand command) {
        String code = requireText(command.code(), "角色编码不能为空").trim();
        if (command.appId() == null
                ? roleRepository.existsByAppIdIsNullAndCodeAndDeletedFalse(code)
                : roleRepository.existsByAppIdAndCodeAndDeletedFalse(command.appId(), code)) {
            throw new BusinessException(ErrorCode.CONFLICT, "角色编码已存在");
        }
        Role role = new Role();
        role.setCode(code);
        role.setName(requireText(command.name(), "角色名称不能为空"));
        role.setAppId(command.appId());
        role.setRemark(command.remark());
        return roleRepository.save(role);
    }

    public Role update(Long id, RoleCommand command) {
        Role role = get(id);
        if (role.isBuiltin()) {
            role.setName(requireText(command.name(), "角色名称不能为空"));
            role.setRemark(command.remark());
            return roleRepository.save(role);
        }
        role.setName(requireText(command.name(), "角色名称不能为空"));
        role.setAppId(command.appId());
        role.setRemark(command.remark());
        return roleRepository.save(role);
    }

    public void delete(Long id) {
        Role role = get(id);
        if (role.isBuiltin()) {
            throw new BusinessException("内置角色不允许删除");
        }
        role.setDeleted(true);
        roleRepository.save(role);
        userRoleRepository.deleteByRoleId(id);
        rolePermissionRepository.deleteByRoleId(id);
        clientRoleRepository.deleteByRoleId(id);
    }

    public void assignPermissions(Long roleId, List<Long> permissionIds) {
        get(roleId);
        List<Long> distinct = permissionIds == null ? List.of() : permissionIds.stream().distinct().toList();
        for (Long permissionId : distinct) {
            if (permissionRepository.findByIdAndDeletedFalse(permissionId).isEmpty()) {
                throw new BusinessException("权限不存在：" + permissionId);
            }
        }
        rolePermissionRepository.deleteByRoleId(roleId);
        if (!distinct.isEmpty()) {
            List<RolePermission> links = new ArrayList<>();
            for (Long permissionId : distinct) {
                links.add(new RolePermission(roleId, permissionId));
            }
            rolePermissionRepository.saveAll(links);
        }
    }

    @Transactional(readOnly = true)
    public List<Long> permissionIdsOf(Long roleId) {
        return rolePermissionRepository.findByRoleId(roleId).stream()
                .map(RolePermission::getPermissionId)
                .toList();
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
}
