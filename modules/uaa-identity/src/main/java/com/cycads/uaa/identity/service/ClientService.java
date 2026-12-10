package com.cycads.uaa.identity.service;

import com.cycads.uaa.common.exception.BusinessException;
import com.cycads.uaa.common.exception.ErrorCode;
import com.cycads.uaa.common.util.CsvUtils;
import com.cycads.uaa.identity.command.ClientCommand;
import com.cycads.uaa.identity.entity.AccessPolicy;
import com.cycads.uaa.identity.entity.Client;
import com.cycads.uaa.identity.entity.ClientRole;
import com.cycads.uaa.identity.entity.ClientStatus;
import com.cycads.uaa.identity.entity.ClientType;
import com.cycads.uaa.identity.entity.ClientUser;
import com.cycads.uaa.identity.entity.Role;
import com.cycads.uaa.identity.repository.ClientRepository;
import com.cycads.uaa.identity.repository.ClientRoleRepository;
import com.cycads.uaa.identity.repository.ClientUserRepository;
import com.cycads.uaa.identity.repository.ScopeRepository;
import com.cycads.uaa.identity.repository.UserRoleRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 客户端（接入应用）领域服务：注册、密钥轮换、访问策略。
 */
@Service
@Transactional
public class ClientService {

    private static final Pattern CLIENT_ID_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{3,64}$");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ClientRepository clientRepository;
    private final ClientRoleRepository clientRoleRepository;
    private final ClientUserRepository clientUserRepository;
    private final ScopeRepository scopeRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;

    public ClientService(ClientRepository clientRepository,
                         ClientRoleRepository clientRoleRepository,
                         ClientUserRepository clientUserRepository,
                         ScopeRepository scopeRepository,
                         UserRoleRepository userRoleRepository,
                         PasswordEncoder passwordEncoder) {
        this.clientRepository = clientRepository;
        this.clientRoleRepository = clientRoleRepository;
        this.clientUserRepository = clientUserRepository;
        this.scopeRepository = scopeRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<Client> list(String keyword) {
        return clientRepository.search(keyword == null ? "" : keyword.trim());
    }

    @Transactional(readOnly = true)
    public long count() {
        return clientRepository.countByDeletedFalse();
    }

    @Transactional(readOnly = true)
    public Client get(Long id) {
        return clientRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "应用不存在"));
    }

    @Transactional(readOnly = true)
    public Client findByClientId(String clientId) {
        return clientRepository.findByClientIdAndDeletedFalse(clientId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "应用不存在"));
    }

    @Transactional(readOnly = true)
    public Client findByIdOrNull(Long id) {
        return id == null ? null : clientRepository.findByIdAndDeletedFalse(id).orElse(null);
    }

    @Transactional(readOnly = true)
    public Client findByClientIdOrNull(String clientId) {
        if (clientId == null || clientId.isBlank()) {
            return null;
        }
        return clientRepository.findByClientIdAndDeletedFalse(clientId).orElse(null);
    }

    /**
     * 注册应用。
     *
     * <p>按类型套用默认规则：公开客户端强制 PKCE 且不保存密钥；服务间调用只允许
     * client_credentials；其余类型使用授权码 + 刷新令牌。密钥仅在此处与重置时返回一次，
     * 库内只保存 BCrypt 摘要，遗失无法找回。</p>
     */
    public ClientSecret create(ClientCommand command) {
        String clientId = requireText(command.clientId(), "应用标识不能为空").trim();
        if (!CLIENT_ID_PATTERN.matcher(clientId).matches()) {
            throw new BusinessException("应用标识仅允许字母、数字、点、下划线与短横线，长度 3-64");
        }
        if (clientRepository.existsByClientIdAndDeletedFalse(clientId)) {
            throw new BusinessException(ErrorCode.CONFLICT, "应用标识已存在");
        }

        Client client = new Client();
        client.setClientId(clientId);
        client.setClientName(requireText(command.clientName(), "应用名称不能为空"));
        client.setStatus(ClientStatus.ACTIVE);
        String plainSecret = applyConfiguration(client, command);
        Client saved = clientRepository.save(client);
        applyAccessPolicy(saved.getId(), command);
        return new ClientSecret(saved, plainSecret);
    }

    /**
     * 更新应用配置。
     *
     * <p>回调地址、scope、令牌有效期与访问策略均即时生效，无需重启；clientId 不可修改。</p>
     */
    public Client update(Long id, ClientCommand command) {
        Client client = get(id);
        client.setClientName(requireText(command.clientName(), "应用名称不能为空"));
        applyConfiguration(client, command);
        Client saved = clientRepository.save(client);
        applyAccessPolicy(saved.getId(), command);
        return saved;
    }

    /**
     * 重置客户端密钥，返回仅此一次可见的明文。
     */
    public String rotateSecret(Long id) {
        Client client = get(id);
        if (client.getClientType() == ClientType.PUBLIC_SPA) {
            throw new BusinessException("公开客户端不使用密钥");
        }
        String plain = newSecret();
        client.setClientSecret(passwordEncoder.encode(plain));
        clientRepository.save(client);
        return plain;
    }

    /**
     * 启用或停用应用。
     *
     * <p>停用后该应用无法再发起授权或换取令牌，已签发的令牌在过期前仍然有效——
     * 需要立即失效请配合会话下线或缩短令牌有效期。</p>
     */
    public void updateStatus(Long id, String status) {
        Client client = get(id);
        try {
            client.setStatus(ClientStatus.valueOf(status.trim().toUpperCase()));
        } catch (RuntimeException e) {
            throw new BusinessException("状态值不合法");
        }
        clientRepository.save(client);
    }

    /**
     * 逻辑删除应用。
     *
     * <p>删除时重命名 clientId 以释放唯一约束，并清理该应用的角色与用户授权关系；
     * 授权记录保留用于审计。</p>
     */
    public void delete(Long id) {
        Client client = get(id);
        if ("uaa-console".equals(client.getClientId())) {
            throw new BusinessException("内置控制台客户端不允许删除");
        }
        client.setDeleted(true);
        client.setClientId(truncate(client.getClientId(), 100) + "#deleted#" + System.currentTimeMillis());
        clientRepository.save(client);
        clientRoleRepository.deleteByClientId(id);
        clientUserRepository.deleteByClientId(id);
    }

    /**
     * 判断用户是否允许登录该应用。
     */
    @Transactional(readOnly = true)
    public boolean canAccess(Client client, Long userId) {
        if (client == null || client.getStatus() != ClientStatus.ACTIVE) {
            return false;
        }
        return switch (client.getAccessPolicy()) {
            case ALL -> true;
            case USER -> clientUserRepository.existsByClientIdAndUserId(client.getId(), userId);
            case ROLE -> {
                List<Long> granted = clientRoleRepository.findByClientId(client.getId()).stream()
                        .map(ClientRole::getRoleId).toList();
                if (granted.isEmpty()) {
                    yield false;
                }
                List<Long> owned = userRoleRepository.findByUserId(userId).stream()
                        .map(ur -> ur.getRoleId()).toList();
                yield owned.stream().anyMatch(granted::contains);
            }
        };
    }

    @Transactional(readOnly = true)
    public List<Long> accessRoleIdsOf(Client client) {
        return clientRoleRepository.findByClientId(client.getId()).stream()
                .map(ClientRole::getRoleId).toList();
    }

    @Transactional(readOnly = true)
    public List<Long> accessUserIdsOf(Client client) {
        return clientUserRepository.findByClientId(client.getId()).stream()
                .map(ClientUser::getUserId).toList();
    }

    private String applyConfiguration(Client client, ClientCommand command) {
        ClientType type = parseType(command.clientType());
        client.setClientType(type);

        Set<String> grants;
        if (command.grantTypes() != null && !command.grantTypes().isEmpty()) {
            grants = new LinkedHashSet<>(command.grantTypes());
        } else {
            grants = defaultGrants(type);
        }

        Set<String> authMethods;
        String plainSecret = null;

        if (type == ClientType.PUBLIC_SPA) {
            authMethods = new LinkedHashSet<>(List.of("none"));
            client.setClientSecret(null);
            client.setRequirePkce(true);
        } else if (type == ClientType.SERVICE) {
            authMethods = new LinkedHashSet<>(List.of("client_secret_basic", "client_secret_post"));
            client.setRequirePkce(false);
            client.setRedirectUris(null);
            client.setRequireConsent(false);
        } else {
            authMethods = new LinkedHashSet<>(List.of("client_secret_basic", "client_secret_post"));
            client.setRequirePkce(Boolean.TRUE.equals(command.requirePkce()));
        }

        List<String> redirects = command.redirectUris() == null ? List.of() : command.redirectUris();
        if ((type == ClientType.WEB_SERVER || type == ClientType.PUBLIC_SPA) && redirects.isEmpty()) {
            throw new BusinessException("Web 与 SPA 类型应用必须配置回调地址");
        }
        validateRedirectUris(redirects);

        List<String> scopes = command.scopes() == null ? List.of("openid", "profile") : command.scopes();
        if (scopes.isEmpty()) {
            throw new BusinessException("至少需要配置一个授权范围");
        }
        for (String scope : scopes) {
            if (scopeRepository.findByCodeAndDeletedFalse(scope).isEmpty()) {
                throw new BusinessException("授权范围未在目录中登记：" + scope);
            }
        }

        client.setGrantTypes(CsvUtils.join(grants));
        client.setAuthMethods(CsvUtils.join(authMethods));
        client.setRedirectUris(CsvUtils.join(redirects));
        client.setPostLogoutRedirectUris(CsvUtils.join(
                command.postLogoutRedirectUris() == null ? List.of() : command.postLogoutRedirectUris()));
        client.setScopes(CsvUtils.join(scopes));

        client.setAccessTokenTtlMinutes(ttl(command.accessTokenTtlMinutes(), client.getAccessTokenTtlMinutes()));
        client.setRefreshTokenTtlMinutes(ttl(command.refreshTokenTtlMinutes(), client.getRefreshTokenTtlMinutes()));
        client.setAuthorizationCodeTtlMinutes(ttl(command.authorizationCodeTtlMinutes(), client.getAuthorizationCodeTtlMinutes()));
        client.setIdTokenTtlMinutes(ttl(command.idTokenTtlMinutes(), client.getIdTokenTtlMinutes()));

        client.setRequireConsent(Boolean.TRUE.equals(command.requireConsent()));
        client.setAccessPolicy(AccessPolicy.parse(command.accessPolicy()));
        client.setAppUrl(command.appUrl());
        client.setLogoUrl(command.logoUrl());
        client.setThemeColor(command.themeColor());
        client.setIpWhitelist(command.ipWhitelist());
        client.setRemark(command.remark());

        if (type != ClientType.PUBLIC_SPA && (client.getClientSecret() == null || client.getClientSecret().isBlank())) {
            plainSecret = newSecret();
            client.setClientSecret(passwordEncoder.encode(plainSecret));
        }
        return plainSecret;
    }

    private static Set<String> defaultGrants(ClientType type) {
        return switch (type) {
            case WEB_SERVER, PUBLIC_SPA -> new LinkedHashSet<>(List.of("authorization_code", "refresh_token"));
            case SERVICE -> new LinkedHashSet<>(List.of("client_credentials"));
            case DEVICE -> new LinkedHashSet<>(List.of("urn:ietf:params:oauth:grant-type:device_code"));
        };
    }

    private void applyAccessPolicy(Long clientId, ClientCommand command) {
        if (command.accessRoleIds() == null && command.accessUserIds() == null) {
            return;
        }
        clientRoleRepository.deleteByClientId(clientId);
        clientUserRepository.deleteByClientId(clientId);

        if (command.accessRoleIds() != null && !command.accessRoleIds().isEmpty()) {
            List<ClientRole> links = new ArrayList<>();
            for (Long roleId : command.accessRoleIds().stream().distinct().toList()) {
                ClientRole link = new ClientRole();
                link.setClientId(clientId);
                link.setRoleId(roleId);
                links.add(link);
            }
            clientRoleRepository.saveAll(links);
        }
        if (command.accessUserIds() != null && !command.accessUserIds().isEmpty()) {
            List<ClientUser> links = new ArrayList<>();
            for (Long userId : command.accessUserIds().stream().distinct().toList()) {
                ClientUser link = new ClientUser();
                link.setClientId(clientId);
                link.setUserId(userId);
                links.add(link);
            }
            clientUserRepository.saveAll(links);
        }
    }

    private static void validateRedirectUris(List<String> uris) {
        for (String uri : uris) {
            if (uri == null || uri.isBlank() || !uri.contains("://") || uri.contains("#")
                    || uri.contains("*")) {
                throw new BusinessException("回调地址不合法（需为绝对地址，禁止通配符与片段）：" + uri);
            }
        }
    }

    private static int ttl(Integer value, int fallback) {
        if (value == null) {
            return fallback;
        }
        if (value < 1 || value > 10080) {
            throw new BusinessException("有效期需在 1 至 10080 分钟之间");
        }
        return value;
    }

    private static ClientType parseType(String type) {
        if (type == null || type.isBlank()) {
            return ClientType.WEB_SERVER;
        }
        try {
            return ClientType.valueOf(type.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("应用类型不合法：" + type);
        }
    }

    private static String newSecret() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() > maxLength ? value.substring(0, maxLength) : value;
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(message);
        }
        return value;
    }

    /**
     * 创建结果：明文密钥仅在创建时返回一次。
     */
    public record ClientSecret(Client client, String plainSecret) {
    }
}
