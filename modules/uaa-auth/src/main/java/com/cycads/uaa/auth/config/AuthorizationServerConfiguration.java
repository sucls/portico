package com.cycads.uaa.auth.config;

import com.cycads.uaa.auth.jwk.DbJwkSource;
import com.cycads.uaa.auth.security.CaptchaPolicy;
import com.cycads.uaa.auth.security.CaptchaService;
import com.cycads.uaa.auth.security.CaptchaValidationFilter;
import com.cycads.uaa.auth.security.ClientAccessFilter;
import com.cycads.uaa.auth.web.ApiAccessDeniedHandler;
import com.cycads.uaa.auth.web.ApiAuthenticationEntryPoint;
import com.cycads.uaa.auth.web.UaaLoginFailureHandler;
import com.cycads.uaa.auth.web.UaaLoginSuccessHandler;
import com.cycads.uaa.identity.entity.Role;
import com.cycads.uaa.identity.entity.User;
import com.cycads.uaa.identity.service.ClientService;
import com.cycads.uaa.identity.service.UserService;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.OAuth2AuthorizationServerConfiguration;
import org.springframework.security.config.annotation.web.configurers.oauth2.server.authorization.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.oidc.authentication.OidcUserInfoAuthenticationContext;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * 授权服务器与三条过滤器链的装配。
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(UaaProperties.class)
public class AuthorizationServerConfiguration {

    /**
     * 链 1：OAuth2 / OIDC 协议端点。
     *
     * <p>只匹配授权、令牌、JWKS、userinfo、登出等协议路径（由
     * {@code OAuth2AuthorizationServerConfigurer#getEndpointsMatcher} 决定）。
     * 匹配范围必须显式设置，否则该链会吞掉全部请求，导致登录页与管理台不可达。</p>
     *
     * <p>端点级授权规则由 SAS 内部各 configurer 自行注册，此处无需再写
     * {@code authorizeHttpRequests}；CSRF 对协议端点的放行也由 configurer 的 init 完成。</p>
     */
    @Bean
    @Order(1)
    public SecurityFilterChain authorizationServerSecurityFilterChain(
            HttpSecurity http,
            ClientAccessFilter clientAccessFilter,
            Function<OidcUserInfoAuthenticationContext, OidcUserInfo> oidcUserInfoMapper) throws Exception {

        OAuth2AuthorizationServerConfigurer configurer = new OAuth2AuthorizationServerConfigurer();

        http
                .securityMatcher(configurer.getEndpointsMatcher())
                .with(configurer, (authorizationServer) -> authorizationServer
                        .oidc((oidc) -> oidc
                                .userInfoEndpoint((userInfo) -> userInfo.userInfoMapper(oidcUserInfoMapper))
                                .logoutEndpoint(Customizer.withDefaults()))
                        .authorizationEndpoint((authorization) -> authorization.consentPage("/oauth2/consent")))
                .authorizeHttpRequests((authorize) -> authorize.anyRequest().authenticated())
                .exceptionHandling((exceptions) -> exceptions
                        .defaultAuthenticationEntryPointFor(
                                new LoginUrlAuthenticationEntryPoint("/login"),
                                new MediaTypeRequestMatcher(MediaType.TEXT_HTML)))
                // /userinfo 需要校验访问令牌
                .oauth2ResourceServer((resourceServer) -> resourceServer.jwt(Customizer.withDefaults()))
                .addFilterAfter(clientAccessFilter, SecurityContextHolderFilter.class);

        return http.build();
    }

    /**
     * 链 2：登录、登出、验证码等认证入口。
     *
     * <p>面向浏览器交互：表单登录、验证码校验、会话建立与登出。未认证访问受保护资源时，
     * 由本链的入口点重定向到登录页而非返回 401。</p>
     *
     * <p>登录成功后由 {@link com.cycads.uaa.auth.web.UaaLoginSuccessHandler} 记录审计、
     * 刷新登录痕迹，并优先跳转请求中显式指定的 {@code redirect}。</p>
     */
    @Bean
    @Order(2)
    public SecurityFilterChain loginSecurityFilterChain(HttpSecurity http,
                                                        UaaLoginSuccessHandler successHandler,
                                                        UaaLoginFailureHandler failureHandler) throws Exception {
        http
                .securityMatcher("/login", "/logout", "/captcha", "/error", "/access-denied", "/favicon.ico",
                        // 登录页背景图等静态资源：与登录页同属一条链，避免被 requireAll 拦成 302
                        "/login-bg.jpg",
                        "/federated/**")
                .authorizeHttpRequests((authorize) -> authorize.anyRequest().permitAll())
                .formLogin((form) -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .successHandler(successHandler)
                        .failureHandler(failureHandler))
                .logout((logout) -> logout
                        .logoutRequestMatcher((request) -> "/logout".equals(request.getServletPath()))
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("UAA_SESSION"))
                .csrf(Customizer.withDefaults());
        return http.build();
    }

    /**
     * 链 3：管理 API 与静态资源。
     *
     * <p>{@code /admin/api/**} 要求 {@code ROLE_ADMIN}，并对 API 路径关闭 CSRF
     * （前端以 JSON 调用，无表单令牌）；其余路径仅要求已认证。</p>
     *
     * <p>异常处理按路径分流：API 返回 JSON 形式的 401/403，页面请求则跳转登录页，
     * 避免前端拿到 HTML 错误页而无法解析。</p>
     */
    @Bean
    @Order(3)
    public SecurityFilterChain applicationSecurityFilterChain(HttpSecurity http) throws Exception {
        RequestMatcher apiMatcher = (request) -> request.getRequestURI()
                .startsWith(request.getContextPath() + "/admin/api");

        http
                .authorizeHttpRequests((authorize) -> authorize
                        .requestMatchers("/admin/api/**").hasRole("ADMIN")
                        .requestMatchers("/admin/**", "/actuator/health", "/actuator/health/**").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling((exceptions) -> exceptions
                        .defaultAuthenticationEntryPointFor(new ApiAuthenticationEntryPoint(), apiMatcher)
                        .defaultAccessDeniedHandlerFor(new ApiAccessDeniedHandler(), apiMatcher)
                        .defaultAuthenticationEntryPointFor(
                                new LoginUrlAuthenticationEntryPoint("/login"), (request) -> true))
                .csrf((csrf) -> csrf.ignoringRequestMatchers(apiMatcher));
        return http.build();
    }

    @Bean
    public AuthorizationServerSettings authorizationServerSettings(UaaProperties properties) {
        return AuthorizationServerSettings.builder()
                .issuer(properties.getIssuer())
                .build();
    }

    @Bean
    public JwtDecoder jwtDecoder(JWKSource<SecurityContext> jwkSource) {
        return OAuth2AuthorizationServerConfiguration.jwtDecoder(jwkSource);
    }

    @Bean
    public JwtEncoder jwtEncoder(JWKSource<SecurityContext> jwkSource) {
        return new NimbusJwtEncoder(jwkSource);
    }

    /**
     * 授权记录落库：支持审计、吊销与多实例部署。
     */
    @Bean
    public OAuth2AuthorizationService authorizationService(JdbcTemplate jdbcTemplate,
                                                           RegisteredClientRepository registeredClientRepository) {
        return new JdbcOAuth2AuthorizationService(jdbcTemplate, registeredClientRepository);
    }

    @Bean
    public OAuth2AuthorizationConsentService authorizationConsentService(
            JdbcTemplate jdbcTemplate, RegisteredClientRepository registeredClientRepository) {
        return new JdbcOAuth2AuthorizationConsentService(jdbcTemplate, registeredClientRepository);
    }

    @Bean
    public ClientAccessFilter clientAccessFilter(ClientService clientService, UserService userService) {
        return new ClientAccessFilter(clientService, userService);
    }

    /**
     * 验证码校验需先于 Spring Security 过滤链执行。
     */
    @Bean
    public FilterRegistrationBean<CaptchaValidationFilter> captchaValidationFilterRegistration(
            CaptchaService captchaService, CaptchaPolicy captchaPolicy) {
        FilterRegistrationBean<CaptchaValidationFilter> registration =
                new FilterRegistrationBean<>(new CaptchaValidationFilter(captchaService, captchaPolicy));
        registration.addUrlPatterns("/login");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }

    /**
     * 令牌声明：白名单式写入，默认不携带用户扩展属性。
     */
    @Bean
    public OAuth2TokenCustomizer<JwtEncodingContext> jwtTokenCustomizer(UserService userService) {
        return (context) -> {
            boolean accessToken = OAuth2TokenType.ACCESS_TOKEN.equals(context.getTokenType());
            boolean idToken = "id_token".equals(context.getTokenType().getValue());
            if (!accessToken && !idToken) {
                return;
            }
            context.getClaims().claim("client_id", context.getRegisteredClient().getClientId());

            String principalName = context.getPrincipal().getName();
            User user = userService.findByUsername(principalName).orElse(null);
            if (user == null) {
                // 客户端凭证模式：机器身份
                context.getClaims()
                        .claim("username", principalName)
                        .claim("name", "服务账号")
                        .claim("roles", new ArrayList<>(List.of("SERVICE")));
                return;
            }

            Set<String> scopes = context.getAuthorizedScopes();
            String displayName = user.getRealName() != null && !user.getRealName().isBlank()
                    ? user.getRealName()
                    : (user.getNickname() != null ? user.getNickname() : user.getUsername());

            context.getClaims()
                    .claim("uid", String.valueOf(user.getId()))
                    .claim("username", user.getUsername())
                    .claim("name", displayName);

            String orgPath = userService.orgPathOf(user.getOrgId());
            if (orgPath != null) {
                context.getClaims().claim("org", orgPath);
            }
            List<Role> roles = userService.rolesOf(user.getId());
            if (scopes.contains("roles")) {
                context.getClaims().claim("roles", new ArrayList<>(roles.stream().map(Role::getCode).toList()));
            }
            if (scopes.contains("perms")) {
                List<Long> roleIds = new ArrayList<>(roles.stream().map(Role::getId).toList());
                context.getClaims().claim("authorities", new ArrayList<>(userService.permissionCodesOf(roleIds)));
            }
            if (accessToken) {
                context.getClaims().claim("amr", new ArrayList<>(List.of("pwd")));
            }
        };
    }

    /**
     * OIDC UserInfo：按 scope 逐步放开字段。
     */
    @Bean
    public Function<OidcUserInfoAuthenticationContext, OidcUserInfo> oidcUserInfoMapper(UserService userService) {
        return (context) -> {
            Set<String> scopes = context.getAuthorization().getAuthorizedScopes();
            String username = context.getAuthorization().getPrincipalName();

            Map<String, Object> claims = new LinkedHashMap<>();
            claims.put("sub", username);
            claims.put("preferred_username", username);

            userService.findByUsername(username).ifPresent(user -> enrich(claims, user, scopes, userService));

            var accessToken = context.getAuthorization().getAccessToken();
            if (accessToken != null) {
                accessToken.getClaims().forEach((key, value) -> {
                    if ("uid".equals(key) || "name".equals(key) || "org".equals(key)
                            || "roles".equals(key) || "authorities".equals(key)) {
                        claims.putIfAbsent(key, value);
                    }
                });
            }
            return new OidcUserInfo(claims);
        };
    }

    private void enrich(Map<String, Object> claims, User user, Set<String> scopes, UserService userService) {
        claims.put("uid", String.valueOf(user.getId()));
        claims.put("preferred_username", user.getUsername());
        String displayName = user.getRealName() != null && !user.getRealName().isBlank()
                ? user.getRealName() : user.getNickname();
        if (displayName != null) {
            claims.put("name", displayName);
        }
        if (scopes.contains("email") && user.getEmail() != null) {
            claims.put("email", user.getEmail());
        }
        if (scopes.contains("phone") && user.getPhone() != null) {
            claims.put("phone_number", user.getPhone());
        }
        if (scopes.contains("roles") || scopes.contains("perms")) {
            List<Role> roles = userService.rolesOf(user.getId());
            if (scopes.contains("roles")) {
                claims.put("roles", new ArrayList<>(roles.stream().map(Role::getCode).toList()));
            }
            if (scopes.contains("perms")) {
                List<Long> roleIds = new ArrayList<>(roles.stream().map(Role::getId).toList());
                claims.put("authorities", new ArrayList<>(userService.permissionCodesOf(roleIds)));
            }
        }
    }
}
