package com.cycads.uaa.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 接入方配置，对应 {@code uaa.client.*}。
 *
 * <p>通常只需填 {@code issuer} 与 {@code clientId}，机密客户端再补 {@code clientSecret}。
 * 授权、令牌、JWKS、userinfo 四个端点由 issuer 自动拼接，无需逐个配置。</p>
 *
 * <p>注意：{@code issuer} 必须与认证中心签发的令牌 {@code iss} 完全一致，
 * 且是浏览器可达的地址；否则登录跳转或令牌校验会失败。</p>
 */
@ConfigurationProperties(prefix = "uaa.client")
public class UaaClientProperties {

    /**
     * 认证中心地址，如 {@code https://uaa.example.com}。
     *
     * <p>该值同时用于拼接各协议端点与校验令牌的 {@code iss}。</p>
     */
    private String issuer;

    /** 在认证中心注册的应用标识（client_id）。 */
    private String clientId;

    /**
     * 应用密钥。
     *
     * <p>机密客户端必填；留空或空字符串时按公开客户端处理，
     * 认证方式取 {@code none} 并自动启用 PKCE。</p>
     */
    private String clientSecret;

    /**
     * Spring Security 的注册标识，默认 {@code uaa}。
     *
     * <p>决定登录入口 {@code /oauth2/authorization/{registrationId}}
     * 与回调路径 {@code /login/oauth2/code/{registrationId}}。</p>
     */
    private String registrationId = "uaa";

    /**
     * 回调地址，默认 {@code {baseUrl}/login/oauth2/code/{registrationId}}。
     *
     * <p>占位符在发起授权时展开，因此这里可以写模板；但认证中心登记的回调地址
     * 必须是展开后的字面量，因为它做精确字符串比较。</p>
     */
    private String redirectUri = "{baseUrl}/login/oauth2/code/{registrationId}";

    /**
     * 申请的授权范围。
     *
     * <p>{@code openid} 是 OIDC 的必需项；{@code roles} 决定令牌是否携带角色，
     * {@code perms} 决定是否携带权限码。缺少对应 scope 时令牌中不会有这些声明。</p>
     */
    private String[] scopes = {"openid", "profile", "roles"};

    /**
     * 本地登出时是否同时登出认证中心，默认 {@code false}（只清理本地会话）。
     *
     * <p>置为 {@code true} 时，{@code /logout} 会先清理本机会话，再携带 {@code id_token_hint}
     * 跳转认证中心的 {@code end_session_endpoint}（RP-Initiated Logout），
     * 使认证中心会话一并失效；否则认证中心会话仍存活，下次登录会静默单点登入，
     * 表现为「点了退出，再点登录就直接进去了」。</p>
     *
     * <p>开启前需满足两个条件：认证中心元数据中存在 {@code end_session_endpoint}
     * （本 SDK 已自动声明为 {@code {issuer}/connect/logout}）；
     * 该应用的 {@code post_logout_redirect_uris} 中已登记
     * {@link #postLogoutRedirectUri} 展开后的字面量。</p>
     */
    private boolean ssoLogout = false;

    /**
     * 认证中心登出后回跳的地址，默认 {@code {baseUrl}/}。
     *
     * <p>支持 {@code {baseUrl}} 占位符，在跳转时按当前请求展开；认证中心做的是精确字符串比较，
     * 因此登记到 {@code post_logout_redirect_uris} 的必须是展开后的值（如 {@code http://localhost:9200/}）。</p>
     *
     * <p>不要指向 {@code /logout}：回跳会再次触发本地登出，而认证中心会话已失效，
     * 结果是在两端之间来回跳转。指向一个公开可达的落地页（首页或「已退出」页）即可。</p>
     */
    private String postLogoutRedirectUri = "{baseUrl}/";

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public void setClientSecret(String clientSecret) {
        this.clientSecret = clientSecret;
    }

    public String getRegistrationId() {
        return registrationId;
    }

    public void setRegistrationId(String registrationId) {
        this.registrationId = registrationId;
    }

    public String getRedirectUri() {
        return redirectUri;
    }

    public void setRedirectUri(String redirectUri) {
        this.redirectUri = redirectUri;
    }

    public String[] getScopes() {
        return scopes;
    }

    public void setScopes(String[] scopes) {
        this.scopes = scopes;
    }

    public boolean isSsoLogout() {
        return ssoLogout;
    }

    public void setSsoLogout(boolean ssoLogout) {
        this.ssoLogout = ssoLogout;
    }

    public String getPostLogoutRedirectUri() {
        return postLogoutRedirectUri;
    }

    public void setPostLogoutRedirectUri(String postLogoutRedirectUri) {
        this.postLogoutRedirectUri = postLogoutRedirectUri;
    }
}
