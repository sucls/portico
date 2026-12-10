package com.cycads.uaa.auth.client;

import com.cycads.uaa.common.util.CsvUtils;
import com.cycads.uaa.identity.entity.Client;
import com.cycads.uaa.identity.service.ClientService;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.OAuth2TokenFormat;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 将管理面的 {@code uaa_client} 映射为 Spring Authorization Server 的 {@link RegisteredClient}。
 *
 * <p>这样管理属性（品牌、访问策略、状态）与协议模型解耦，协议层只读取必要字段。</p>
 */
@Component
public class UaaRegisteredClientRepository implements RegisteredClientRepository {

    private final ClientService clientService;

    public UaaRegisteredClientRepository(ClientService clientService) {
        this.clientService = clientService;
    }

    @Override
    public void save(RegisteredClient registeredClient) {
        throw new UnsupportedOperationException("客户端请通过管理控制台注册，协议层不提供动态注册");
    }

    @Override
    public RegisteredClient findById(String id) {
        try {
            Client client = clientService.findByIdOrNull(Long.valueOf(id));
            return client == null ? null : toRegisteredClient(client);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public RegisteredClient findByClientId(String clientId) {
        Client client = clientService.findByClientIdOrNull(clientId);
        return client == null ? null : toRegisteredClient(client);
    }

    private RegisteredClient toRegisteredClient(Client client) {
        Duration accessTtl = Duration.ofMinutes(client.getAccessTokenTtlMinutes());
        Duration refreshTtl = Duration.ofMinutes(Math.max(client.getRefreshTokenTtlMinutes(),
                client.getAccessTokenTtlMinutes()));

        RegisteredClient.Builder builder = RegisteredClient.withId(String.valueOf(client.getId()))
                .clientId(client.getClientId())
                .clientName(client.getClientName())
                .clientSettings(ClientSettings.builder()
                        .requireAuthorizationConsent(client.isRequireConsent())
                        .requireProofKey(client.isRequirePkce())
                        .build())
                .tokenSettings(TokenSettings.builder()
                        .accessTokenFormat(OAuth2TokenFormat.SELF_CONTAINED)
                        .accessTokenTimeToLive(accessTtl)
                        .refreshTokenTimeToLive(refreshTtl)
                        .authorizationCodeTimeToLive(Duration.ofMinutes(client.getAuthorizationCodeTtlMinutes()))
                        .reuseRefreshTokens(false)
                        .idTokenSignatureAlgorithm(SignatureAlgorithm.RS256)
                        .build());

        if (client.getClientSecret() != null && !client.getClientSecret().isBlank()) {
            builder.clientSecret(client.getClientSecret());
        }
        for (String grantType : CsvUtils.split(client.getGrantTypes())) {
            builder.authorizationGrantType(new AuthorizationGrantType(grantType));
        }
        for (String method : CsvUtils.split(client.getAuthMethods())) {
            builder.clientAuthenticationMethod(new ClientAuthenticationMethod(method));
        }
        for (String redirectUri : CsvUtils.split(client.getRedirectUris())) {
            builder.redirectUri(redirectUri);
        }
        for (String logoutUri : CsvUtils.split(client.getPostLogoutRedirectUris())) {
            builder.postLogoutRedirectUri(logoutUri);
        }
        for (String scope : CsvUtils.split(client.getScopes())) {
            builder.scope(scope);
        }
        return builder.build();
    }
}
