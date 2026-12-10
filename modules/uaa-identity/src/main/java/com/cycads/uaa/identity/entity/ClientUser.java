package com.cycads.uaa.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

/**
 * 应用白名单用户：AccessPolicy=USER 时生效。
 */
@Getter
@Setter
@Entity
@Table(name = "uaa_client_user",
        uniqueConstraints = @UniqueConstraint(name = "uk_uaa_client_user", columnNames = {"client_id", "user_id"}))
public class ClientUser extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "client_id", nullable = false)
    private Long clientId;

    @Column(name = "user_id", nullable = false)
    private Long userId;
}
