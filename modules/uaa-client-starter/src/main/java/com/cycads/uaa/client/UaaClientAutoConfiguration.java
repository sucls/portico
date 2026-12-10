package com.cycads.uaa.client;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * 接入 SDK 自动配置：OAuth2 登录客户端 + 资源服务器令牌校验。
 */
@AutoConfiguration
@EnableConfigurationProperties(UaaClientProperties.class)
@ConditionalOnProperty(prefix = "uaa.client", name = "issuer")
public class UaaClientAutoConfiguration {

    @Bean
    @ConditionalOnProperty(prefix = "uaa.client", name = "client-id")
    @ConditionalOnMissingBean(ClientRegistrationRepository.class)
    public ClientRegistrationRepository uaaClientRegistrationRepository(UaaClientProperties properties) {
        // 空字符串同样按公开客户端处理，避免配置里留空却走了 Basic 认证
        boolean publicClient = !StringUtils.hasText(properties.getClientSecret());
        ClientRegistration registration = ClientRegistration
                .withRegistrationId(properties.getRegistrationId())
                .clientId(properties.getClientId())
                .clientSecret(publicClient ? null : properties.getClientSecret())
                .clientAuthenticationMethod(publicClient
                        ? ClientAuthenticationMethod.NONE
                        : ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(properties.getRedirectUri())
                .scope(properties.getScopes())
                .issuerUri(properties.getIssuer())
                .authorizationUri(properties.getIssuer() + "/oauth2/authorize")
                .tokenUri(properties.getIssuer() + "/oauth2/token")
                .jwkSetUri(properties.getIssuer() + "/oauth2/jwks")
                .userInfoUri(properties.getIssuer() + "/userinfo")
                // 登出时 OidcClientInitiatedLogoutSuccessHandler 只认这项元数据；
                // 缺失会导致只清本地会话、认证中心会话仍存活
                .providerConfigurationMetadata(Map.of(
                        "end_session_endpoint", properties.getIssuer() + "/connect/logout"))
                .userNameAttributeName("sub")
                .clientName("统一认证中心")
                .build();
        return new InMemoryClientRegistrationRepository(registration);
    }

    @Bean
    @ConditionalOnMissingBean(JwtDecoder.class)
    public JwtDecoder uaaJwtDecoder(UaaClientProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withJwkSetUri(properties.getIssuer() + "/oauth2/jwks")
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.getIssuer()));
        return decoder;
    }

    /**
     * 将 roles 映射为 ROLE_*，authorities 原样映射为权限码。
     */
    @Bean
    @ConditionalOnMissingBean(JwtAuthenticationConverter.class)
    public JwtAuthenticationConverter uaaJwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");

        JwtGrantedAuthoritiesConverter permissions = new JwtGrantedAuthoritiesConverter();
        permissions.setAuthoritiesClaimName("authorities");
        permissions.setAuthorityPrefix("");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            var authorities = new java.util.ArrayList<>(roles.convert(jwt));
            authorities.addAll(permissions.convert(jwt));
            return authorities;
        });
        converter.setPrincipalClaimName("username");
        return converter;
    }
}
