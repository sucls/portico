package com.cycads.demo.tp;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * 接入参数，对应 {@code demo.oauth.*}（可被同名环境变量覆盖）。
 *
 * <p>与注册在认证中心里的值必须逐字符一致：{@code redirectUri}、{@code postLogoutRedirectUri}、{@code issuer}。</p>
 */
@ConfigurationProperties(prefix = "demo.oauth")
public class OAuthProperties {

    /** 认证中心地址；只配这一项即可，其余端点从 discovery 元数据取。 */
    private String issuer = "http://localhost:9000";

    /** 应用标识（client_id）。 */
    private String clientId = "demo-third-party-java";

    /** 密钥；留空即公开客户端（认证方式 none，必须 PKCE）。 */
    private String clientSecret = "";

    /** 回调地址，必须与登记值一致。 */
    private String redirectUri = "http://localhost:9600/callback";

    /** 登出后回跳地址，必须登记在该应用的 post_logout_redirect_uris 中。 */
    private String postLogoutRedirectUri = "http://localhost:9600/";

    /** 申请的授权范围；openid 必填，roles / perms 决定令牌里是否有对应声明。 */
    private List<String> scopes = List.of("openid", "profile", "roles");

    /** 无密钥即公开客户端。 */
    public boolean isPublicClient() {
        return clientSecret == null || clientSecret.isBlank();
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer == null ? null : issuer.replaceAll("/+$", "");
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

    public String getRedirectUri() {
        return redirectUri;
    }

    public void setRedirectUri(String redirectUri) {
        this.redirectUri = redirectUri;
    }

    public String getPostLogoutRedirectUri() {
        return postLogoutRedirectUri;
    }

    public void setPostLogoutRedirectUri(String postLogoutRedirectUri) {
        this.postLogoutRedirectUri = postLogoutRedirectUri;
    }

    public List<String> getScopes() {
        return scopes;
    }

    public void setScopes(List<String> scopes) {
        this.scopes = scopes;
    }
}
