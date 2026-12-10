package com.cycads.uaa.client;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

/**
 * 单点登出自动配置（OIDC RP-Initiated Logout）。
 *
 * <p>生效条件：{@code uaa.client.sso-logout=true} 且已有
 * {@link ClientRegistrationRepository}（即配置了 {@code uaa.client.client-id}）。
 * 之所以单独成一个自动配置类而不是塞进 {@link UaaClientAutoConfiguration}，
 * 是因为 {@code @ConditionalOnBean} 只能看到「更早处理」的自动配置注册的 Bean，
 * 同类内的 Bean 方法尚不可见，会导致条件恒为 false。</p>
 */
@AutoConfiguration(after = UaaClientAutoConfiguration.class)
@EnableConfigurationProperties(UaaClientProperties.class)
@ConditionalOnProperty(prefix = "uaa.client", name = "sso-logout", havingValue = "true")
@ConditionalOnBean(ClientRegistrationRepository.class)
public class UaaSsoLogoutAutoConfiguration {

    /**
     * 本地登出成功后，携带 {@code id_token_hint} 跳转认证中心的 {@code end_session_endpoint}，
     * 使认证中心会话一并失效。
     *
     * <p>使用方在 {@code logout(...)} 中把它设为 {@code logoutSuccessHandler} 即可；
     * 未开启 {@code sso-logout} 时该 Bean 不存在，应用应退回 {@code logoutSuccessUrl}，
     * 此时只清本地会话，认证中心会话仍存活，下次登录会被静默单点登入。</p>
     *
     * <p>处理器依赖注册信息里的 {@code end_session_endpoint}（本 SDK 已声明为
     * {@code {issuer}/connect/logout}）；缺失时拼出的地址为空，登出会退化为本地登出。</p>
     */
    @Bean
    @ConditionalOnMissingBean(OidcClientInitiatedLogoutSuccessHandler.class)
    public OidcClientInitiatedLogoutSuccessHandler uaaSsoLogoutSuccessHandler(
            ClientRegistrationRepository clientRegistrationRepository,
            UaaClientProperties properties) {
        OidcClientInitiatedLogoutSuccessHandler handler =
                new OidcClientInitiatedLogoutSuccessHandler(clientRegistrationRepository);
        // {baseUrl} 在跳转时展开；取值必须与认证中心登记的 post_logout_redirect_uris 一致
        handler.setPostLogoutRedirectUri(properties.getPostLogoutRedirectUri());
        return handler;
    }
}
