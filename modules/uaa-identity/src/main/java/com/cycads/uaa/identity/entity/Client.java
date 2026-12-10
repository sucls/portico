package com.cycads.uaa.identity.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 接入应用（OAuth2 客户端）。
 *
 * <p>该表是管理面的数据源，通过 {@code UaaRegisteredClientRepository} 转换为
 * Spring Authorization Server 的 {@code RegisteredClient}。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "uaa_client")
public class Client extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "client_id", nullable = false, unique = true, length = 100)
    private String clientId;

    /** 已编码的客户端密钥；公开客户端为空 */
    @JsonIgnore
    @Column(name = "client_secret", length = 255)
    private String clientSecret;

    @Column(name = "client_name", nullable = false, length = 128)
    private String clientName;

    @Enumerated(EnumType.STRING)
    /** 客户端类型，决定默认的授权类型、认证方式与是否强制 PKCE */
    @Column(name = "client_type", nullable = false, length = 32)
    private ClientType clientType = ClientType.WEB_SERVER;

    /** 逗号分隔：authorization_code,refresh_token,client_credentials */
    @Column(name = "grant_types", nullable = false, length = 255)
    private String grantTypes = "authorization_code,refresh_token";

    /** 逗号分隔：client_secret_basic,client_secret_post,none */
    @Column(name = "auth_methods", nullable = false, length = 128)
    private String authMethods = "client_secret_basic";

    /** 逗号分隔的回调地址，精确匹配 */
    @Column(name = "redirect_uris", columnDefinition = "text")
    private String redirectUris;

    /** 逗号分隔的登出后跳转地址；未登记的回调会在登出时被拒绝 */
    @Column(name = "post_logout_redirect_uris", columnDefinition = "text")
    private String postLogoutRedirectUris;

    /** 逗号分隔的授权范围 */
    @Column(name = "scopes", length = 512)
    private String scopes = "openid,profile";

    /** 访问令牌有效期（分钟），越短越安全，但会增加刷新频率 */
    @Column(name = "access_token_ttl", nullable = false)
    private int accessTokenTtlMinutes = 30;

    /** 刷新令牌有效期（分钟），决定用户可免登录的最长时间 */
    @Column(name = "refresh_token_ttl", nullable = false)
    private int refreshTokenTtlMinutes = 1440;

    @Column(name = "authorization_code_ttl", nullable = false)
    private int authorizationCodeTtlMinutes = 5;

    @Column(name = "id_token_ttl", nullable = false)
    private int idTokenTtlMinutes = 30;

    /** 是否强制 PKCE；公开客户端恒为 true，机密客户端可按需开启 */
    @Column(name = "require_pkce", nullable = false)
    private boolean requirePkce = false;

    /** 是否要求用户逐次确认授权范围；关闭后首次授权不留同意记录 */
    @Column(name = "require_consent", nullable = false)
    private boolean requireConsent = false;

    @Enumerated(EnumType.STRING)
    /** 应用级访问策略：全部有效用户、指定角色、指定用户，授权前校验 */
    @Column(name = "access_policy", nullable = false, length = 16)
    private AccessPolicy accessPolicy = AccessPolicy.ALL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ClientStatus status = ClientStatus.ACTIVE;

    /** 业务系统首页地址，用于控制台「平台」页的进入入口；为空表示无可用入口 */
    @Column(name = "app_url", length = 512)
    private String appUrl;

    @Column(name = "logo_url", length = 512)
    private String logoUrl;

    @Column(name = "theme_color", length = 32)
    private String themeColor;

    /** 逗号分隔的 IP 白名单，为空表示不限制 */
    @Column(name = "ip_whitelist", length = 512)
    private String ipWhitelist;

    @Column(length = 512)
    private String remark;
}
