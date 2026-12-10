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
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 平台用户（统一账号）。
 */
@Getter
@Setter
@Entity
@Table(name = "uaa_user")
public class User extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String username;

    @JsonIgnore
    @Column(nullable = false, length = 255)
    private String password;

    @Column(name = "password_updated_at")
    private LocalDateTime passwordUpdatedAt;

    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword = false;

    @Column(length = 64)
    private String nickname;

    @Column(name = "real_name", length = 64)
    private String realName;

    @Column(length = 128)
    private String email;

    @Column(length = 32)
    private String phone;

    @Column(length = 512)
    private String avatar;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "org_id")
    private Long orgId;

    @Column(name = "mfa_enabled", nullable = false)
    private boolean mfaEnabled = false;

    @JsonIgnore
    @Column(name = "mfa_secret", length = 128)
    private String mfaSecret;

    @Column(name = "failed_count", nullable = false)
    private int failedCount = 0;

    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @Column(name = "last_login_ip", length = 64)
    private String lastLoginIp;

    /** 扩展属性，JSON 文本；不进入 Token，按需通过 userinfo 暴露。 */
    @Column(columnDefinition = "text")
    private String attributes;

    @Column(length = 512)
    private String remark;

    @Version
    @Column(nullable = false)
    private Long version = 0L;
}
