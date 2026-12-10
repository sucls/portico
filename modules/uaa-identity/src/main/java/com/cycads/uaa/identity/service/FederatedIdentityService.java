package com.cycads.uaa.identity.service;

import com.cycads.uaa.common.exception.BusinessException;
import com.cycads.uaa.common.exception.ErrorCode;
import com.cycads.uaa.identity.entity.IdentityProvider;
import com.cycads.uaa.identity.entity.User;
import com.cycads.uaa.identity.entity.UserIdentity;
import com.cycads.uaa.identity.entity.UserStatus;
import com.cycads.uaa.identity.repository.IdentityProviderRepository;
import com.cycads.uaa.identity.repository.UserIdentityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 身份源配置与绑定关系的领域服务。
 *
 * <p>只负责数据与策略判断，不碰 HTTP：换令牌、验签在 uaa-auth 的适配器里做。</p>
 */
@Service
public class FederatedIdentityService {

    private final IdentityProviderRepository providerRepository;
    private final UserIdentityRepository identityRepository;
    private final UserService userService;

    public FederatedIdentityService(IdentityProviderRepository providerRepository,
                                    UserIdentityRepository identityRepository,
                                    UserService userService) {
        this.providerRepository = providerRepository;
        this.identityRepository = identityRepository;
        this.userService = userService;
    }

    /** 登录页要展示的身份源：仅启用状态。 */
    @Transactional(readOnly = true)
    public List<IdentityProvider> activeProviders() {
        return providerRepository.findByStatusAndDeletedFalseOrderBySortNoAscIdAsc("ACTIVE");
    }

    @Transactional(readOnly = true)
    public List<IdentityProvider> allProviders() {
        return providerRepository.findByDeletedFalseOrderBySortNoAscIdAsc();
    }

    @Transactional(readOnly = true)
    public IdentityProvider requireActive(String code) {
        IdentityProvider provider = providerRepository.findByCodeAndDeletedFalse(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "身份源不存在：" + code));
        if (!provider.isActive()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "身份源已停用：" + code);
        }
        return provider;
    }

    @Transactional(readOnly = true)
    public Optional<IdentityProvider> byCode(String code) {
        return providerRepository.findByCodeAndDeletedFalse(code);
    }

    @Transactional(readOnly = true)
    public List<UserIdentity> identitiesOf(Long userId) {
        return identityRepository.findByUserIdOrderByIdAsc(userId);
    }

    /** 联邦登录的落库结果。 */
    public record Resolved(User user, UserIdentity identity, boolean created) {
    }

    /**
     * 按绑定关系决定这次登录落到哪个本地账号。
     *
     * <p>已绑定 → 取原账号；未绑定 → 取决于身份源的 {@code bindingMode}：
     * {@code AUTO_CREATE} 自动建号并绑定，{@code BIND_ONLY} 直接拒绝（提示先登录后绑定）。</p>
     */
    @Transactional
    public Resolved resolve(IdentityProvider provider, FederatedProfile profile) {
        Optional<UserIdentity> existing =
                identityRepository.findByIdpCodeAndExternalId(provider.getCode(), profile.externalId());
        if (existing.isPresent()) {
            UserIdentity identity = existing.get();
            User user = userService.get(identity.getUserId());
            if (user.getStatus() != UserStatus.ACTIVE) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "该账号已停用，请联系管理员");
            }
            identity.setLastLoginAt(LocalDateTime.now());
            identity.setAvatar(profile.avatar());
            identity.setEmail(profile.email());
            identityRepository.save(identity);
            return new Resolved(user, identity, false);
        }

        if (!IdentityProvider.BINDING_AUTO_CREATE.equals(provider.getBindingMode())) {
            throw new BusinessException(ErrorCode.FORBIDDEN,
                    "该第三方账号尚未绑定本地账号，请先用账号密码登录，在「账号安全」中完成绑定");
        }

        String username = buildUsername(provider, profile);
        User user = userService.createFederated(username,
                StringUtils.hasText(profile.nickname()) ? profile.nickname() : profile.username(),
                profile.email(), profile.avatar(), provider.getDefaultOrgId(), provider.getDefaultRoleId());
        UserIdentity identity = doBind(user.getId(), provider, profile);
        return new Resolved(user, identity, true);
    }

    /** 已登录用户主动绑定（例如在个人中心里绑定 GitHub）。 */
    @Transactional
    public UserIdentity bind(Long userId, IdentityProvider provider, FederatedProfile profile) {
        Optional<UserIdentity> byExternal =
                identityRepository.findByIdpCodeAndExternalId(provider.getCode(), profile.externalId());
        if (byExternal.isPresent()) {
            if (byExternal.get().getUserId().equals(userId)) {
                return byExternal.get();
            }
            throw new BusinessException(ErrorCode.CONFLICT, "该第三方账号已绑定到其他用户，请先解绑");
        }
        if (identityRepository.existsByUserIdAndIdpCode(userId, provider.getCode())) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "当前账号已绑定过 " + provider.getName() + "，请先解绑");
        }
        userService.get(userId);
        return doBind(userId, provider, profile);
    }

    /**
     * 解绑。禁止把最后一个登录通道解掉：只有这一条绑定且账号没有本地密码时拒绝。
     */
    @Transactional
    public void unbind(Long userId, Long identityId) {
        UserIdentity identity = identityRepository.findByIdAndUserId(identityId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "绑定关系不存在"));
        User user = userService.get(userId);
        boolean lastBinding = identityRepository.countByUserId(userId) <= 1;
        if (lastBinding && !StringUtils.hasText(user.getPassword())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST,
                    "这是当前账号唯一的登录方式，请先在「个人资料」设置本地密码后再解绑");
        }
        identityRepository.delete(identity);
    }

    private UserIdentity doBind(Long userId, IdentityProvider provider, FederatedProfile profile) {
        UserIdentity identity = new UserIdentity();
        identity.setUserId(userId);
        identity.setIdpCode(provider.getCode());
        identity.setExternalId(profile.externalId());
        identity.setExternalUnionId(profile.externalUnionId());
        identity.setExternalName(profile.username());
        identity.setEmail(profile.email());
        identity.setAvatar(profile.avatar());
        identity.setRawProfile(profile.rawProfile());
        identity.setBindTime(LocalDateTime.now());
        identity.setLastLoginAt(LocalDateTime.now());
        return identityRepository.save(identity);
    }


    /** 管理台提交的身份源参数。{@code clientSecret} 为空表示不修改（编辑场景）。 */
    public record IdentityProviderCommand(
            String code, String name, String type, String issuer, String clientId, String clientSecret,
            String scopes, String redirectUri, String userNameAttr, String emailAttr, String avatarAttr,
            String bindingMode, Long defaultRoleId, Long defaultOrgId, String icon, Integer sortNo,
            String status, String remark) {
    }

    @Transactional
    public IdentityProvider create(IdentityProviderCommand command) {
        String code = requireCode(command.code());
        if (providerRepository.existsByCodeAndDeletedFalse(code)) {
            throw new BusinessException(ErrorCode.CONFLICT, "身份源标识已存在：" + code);
        }
        IdentityProvider provider = new IdentityProvider();
        provider.setCode(code);
        apply(provider, command);
        provider.setClientSecret(command.clientSecret());
        return providerRepository.save(provider);
    }

    @Transactional
    public IdentityProvider update(Long id, IdentityProviderCommand command) {
        IdentityProvider provider = providerRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "身份源不存在"));
        String code = requireCode(command.code());
        if (!code.equals(provider.getCode()) && providerRepository.existsByCodeAndDeletedFalse(code)) {
            throw new BusinessException(ErrorCode.CONFLICT, "身份源标识已存在：" + code);
        }
        provider.setCode(code);
        apply(provider, command);
        // 密钥留空表示不变更，避免页面回显后覆盖
        if (StringUtils.hasText(command.clientSecret())) {
            provider.setClientSecret(command.clientSecret());
        }
        return providerRepository.save(provider);
    }

    @Transactional
    public IdentityProvider updateStatus(Long id, String status) {
        IdentityProvider provider = providerRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "身份源不存在"));
        provider.setStatus("ACTIVE".equalsIgnoreCase(status) ? "ACTIVE" : "DISABLED");
        return providerRepository.save(provider);
    }

    @Transactional
    public void delete(Long id) {
        IdentityProvider provider = providerRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "身份源不存在"));
        long bindings = identityRepository.countByIdpCode(provider.getCode());
        if (bindings > 0) {
            throw new BusinessException(ErrorCode.CONFLICT,
                    "该身份源下还有 " + bindings + " 个绑定关系，请先解绑或改为停用");
        }
        provider.setDeleted(true);
        providerRepository.save(provider);
    }

    private void apply(IdentityProvider provider, IdentityProviderCommand command) {
        provider.setName(requireText(command.name(), "名称不能为空"));
        provider.setType(requireText(command.type(), "类型不能为空"));
        provider.setIssuer(StringUtils.hasText(command.issuer()) ? command.issuer().trim() : null);
        provider.setClientId(requireText(command.clientId(), "client_id 不能为空"));
        provider.setScopes(command.scopes());
        provider.setRedirectUri(requireText(command.redirectUri(), "回调地址不能为空"));
        provider.setUserNameAttr(command.userNameAttr());
        provider.setEmailAttr(command.emailAttr());
        provider.setAvatarAttr(command.avatarAttr());
        provider.setBindingMode(IdentityProvider.BINDING_AUTO_CREATE.equals(command.bindingMode())
                ? IdentityProvider.BINDING_AUTO_CREATE : IdentityProvider.BINDING_BIND_ONLY);
        provider.setDefaultRoleId(command.defaultRoleId());
        provider.setDefaultOrgId(command.defaultOrgId());
        provider.setIcon(command.icon());
        provider.setSortNo(command.sortNo() == null ? 0 : command.sortNo());
        provider.setStatus("DISABLED".equalsIgnoreCase(command.status()) ? "DISABLED" : "ACTIVE");
        provider.setRemark(command.remark());
    }

    private static String requireCode(String code) {
        String value = requireText(code, "标识不能为空").trim().toLowerCase();
        if (!value.matches("[a-z0-9][a-z0-9-]{1,31}")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "标识只能是小写字母、数字与短横线，长度 2-32");
        }
        return value;
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, message);
        }
        return value;
    }

    /** 自动建号时的用户名：{code 前缀}_{上游标识}，只保留安全字符。 */
    private static String buildUsername(IdentityProvider provider, FederatedProfile profile) {
        String code = provider.getCode().replaceAll("[^a-zA-Z0-9]", "");
        String base = StringUtils.hasText(profile.username()) ? profile.username() : profile.externalId();
        String suffix = base.replaceAll("[^a-zA-Z0-9_.-]", "").toLowerCase();
        if (suffix.length() > 40) {
            suffix = suffix.substring(0, 40);
        }
        String prefix = code.length() >= 2 ? code.substring(0, 2) : "id";
        return prefix + "_" + suffix;
    }
}
