package com.cycads.uaa.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 登录日志。成功与失败均记录，用于风控与审计。
 */
@Getter
@Setter
@Entity
@Table(name = "uaa_login_log", indexes = {
        @Index(name = "idx_uaa_login_log_time", columnList = "created_at"),
        @Index(name = "idx_uaa_login_log_username", columnList = "username")
})
public class LoginLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(length = 64)
    private String username;

    @Column(name = "client_id", length = 100)
    private String clientId;

    @Column(name = "login_type", length = 32)
    private String loginType = "password";

    /** 认证来源：{@code pwd} 或 IdP 的 code（google / github / …）。 */
    @Column(name = "auth_provider", length = 32)
    private String authProvider;

    @Column(nullable = false)
    private boolean success;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Column(length = 64)
    private String ip;

    @Column(name = "user_agent", length = 512)
    private String userAgent;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
