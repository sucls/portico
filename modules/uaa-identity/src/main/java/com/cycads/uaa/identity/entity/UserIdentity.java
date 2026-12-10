package com.cycads.uaa.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 本地账号与外部身份的绑定关系。
 *
 * <p>{@code (idp_code, external_id)} 唯一：同一个外部身份只能绑到一个本地账号，
 * 这是防「一个微信绑两个账号」的硬约束。</p>
 */
@Getter
@Setter
@Entity
@Table(name = "uaa_user_identity")
public class UserIdentity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "idp_code", nullable = false, length = 32)
    private String idpCode;

    /** 上游不可变标识：Google 的 sub、GitHub 的 id、微信的 openid。 */
    @Column(name = "external_id", nullable = false, length = 128)
    private String externalId;

    /** 微信 unionid 等跨应用标识。 */
    @Column(name = "external_union_id", length = 128)
    private String externalUnionId;

    @Column(name = "external_name", length = 128)
    private String externalName;

    @Column(name = "email", length = 128)
    private String email;

    @Column(name = "avatar", length = 512)
    private String avatar;

    /** 上游返回的原始 profile，排查用。 */
    @Column(name = "raw_profile", columnDefinition = "text")
    private String rawProfile;

    @Column(name = "bind_time")
    private LocalDateTime bindTime;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;
}
