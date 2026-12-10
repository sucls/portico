package com.cycads.demo.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * 演示应用双过滤链：
 * 页面侧走授权码登录（会话），/api 侧走 Bearer 令牌（无状态资源服务器）。
 */
@Configuration
@EnableMethodSecurity
public class DemoSecurityConfig {

    /**
     * API 链：供其他系统携令牌调用，不建立会话。
     */
    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http, JwtAuthenticationConverter converter) throws Exception {
        http.securityMatcher("/api/**")
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .oauth2ResourceServer(server -> server.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)));
        return http.build();
    }

    /**
     * 页面链：未登录时跳转认证中心，登录后建立本地会话。
     *
     * <p>登出行为由 {@code uaa.client.sso-logout} 决定：开启且 SDK 提供了
     * {@link OidcClientInitiatedLogoutSuccessHandler} 时，清理本地会话后继续跳认证中心登出
     * （单点登出）；否则只跳首页，认证中心会话保留。</p>
     */
    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(
            HttpSecurity http,
            ObjectProvider<OidcClientInitiatedLogoutSuccessHandler> ssoLogoutHandler) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/css/**", "/error", "/actuator/health", "/demo/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(login -> login
                        .loginPage("/oauth2/authorization/uaa")
                        .defaultSuccessUrl("/", true))
                .logout(logout -> {
                    logout.invalidateHttpSession(true)
                            .clearAuthentication(true)
                            .deleteCookies("JSESSIONID");
                    OidcClientInitiatedLogoutSuccessHandler handler = ssoLogoutHandler.getIfAvailable();
                    if (handler != null) {
                        // 先清本地会话，再带 id_token_hint 跳认证中心 end_session_endpoint
                        logout.logoutSuccessHandler(handler);
                    } else {
                        logout.logoutSuccessUrl("/");
                    }
                });
        return http.build();
    }
}
