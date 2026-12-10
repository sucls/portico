package com.cycads.uaa.identity.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 第三方身份源（Google / GitHub / 微信 …）。
 *
 * <p>只描述「怎么连上游」，不放用户数据；绑定关系在 {@link UserIdentity}。
 * {@code type} 决定用哪个适配器：{@code OIDC} 走标准发现与 ID Token 验签，
 * {@code OAUTH2} 只换令牌再调 userinfo（GitHub），{@code WECHAT} 为微信专用适配。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "uaa_identity_provider")
public class IdentityProvider extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 绑定模式：首次登录自动建号 */
    public static final String BINDING_AUTO_CREATE = "AUTO_CREATE";
    /** 绑定模式：必须先在个人中心绑定 */
    public static final String BINDING_BIND_ONLY = "BIND_ONLY";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 32)
    private String code;

    @Column(name = "name", nullable = false, length = 64)
    private String name;

    @Column(name = "type", nullable = false, length = 16)
    private String type;

    /** OIDC 的 issuer；OAuth2 / 微信型可为空。 */
    @Column(name = "issuer", length = 255)
    private String issuer;

    @Column(name = "client_id", nullable = false, length = 255)
    private String clientId;

    /** 上游密钥，页面不回显。 */
    @JsonIgnore
    @Column(name = "client_secret", length = 1024)
    private String clientSecret;

    @Column(name = "scopes", length = 255)
    private String scopes;

    /** 固定为 {issuer}/federated/callback/{code}，需在上游登记。 */
    @Column(name = "redirect_uri", nullable = false, length = 512)
    private String redirectUri;

    @Column(name = "user_name_attr", length = 64)
    private String userNameAttr;

    @Column(name = "email_attr", length = 64)
    private String emailAttr;

    @Column(name = "avatar_attr", length = 64)
    private String avatarAttr;

    @Column(name = "binding_mode", nullable = false, length = 24)
    private String bindingMode = BINDING_BIND_ONLY;

    /** JIT 建号时的默认角色。 */
    @Column(name = "default_role_id")
    private Long defaultRoleId;

    /** JIT 建号时的默认组织。 */
    @Column(name = "default_org_id")
    private Long defaultOrgId;

    @Column(name = "icon", length = 512)
    private String icon;

    @Column(name = "sort_no", nullable = false)
    private int sortNo = 0;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "ACTIVE";

    @Column(name = "remark", length = 512)
    private String remark;

    /** 供管理台展示「密钥是否已配置」，不返回密钥本身。 */
    public boolean isSecretConfigured() {
        return clientSecret != null && !clientSecret.isBlank();
    }

    public boolean isActive() {
        return "ACTIVE".equals(status) && !isDeleted();
    }
}
