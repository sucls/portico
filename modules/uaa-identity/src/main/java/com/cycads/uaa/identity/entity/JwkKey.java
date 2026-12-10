package com.cycads.uaa.identity.entity;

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

import java.time.LocalDateTime;

/**
 * JWT 签名密钥。私钥以 AES-GCM 密文存储。
 */
@Getter
@Setter
@Entity
@Table(name = "uaa_jwk")
public class JwkKey extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String kid;

    @Column(nullable = false, length = 16)
    private String algorithm = "RS256";

    /** X.509 公钥，Base64（DER） */
    @Column(name = "public_key", nullable = false, columnDefinition = "text")
    private String publicKey;

    /** PKCS#8 私钥，AES-GCM 加密后的 Base64 */
    @Column(name = "private_key", nullable = false, columnDefinition = "text")
    private String privateKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private JwkStatus status = JwkStatus.ACTIVE;

    @Column(name = "retire_at")
    private LocalDateTime retireAt;

    /** 该密钥从 JWKS 移除的时间，需晚于所有在途 Token 的过期时间 */
    @Column(name = "expire_at")
    private LocalDateTime expireAt;

    public enum JwkStatus {
        ACTIVE,
        RETIRED
    }
}
