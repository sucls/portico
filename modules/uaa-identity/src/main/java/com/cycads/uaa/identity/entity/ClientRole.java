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
 * 应用授权角色：AccessPolicy=ROLE 时，持有这些角色的用户可登录该应用。
 */
@Getter
@Setter
@Entity
@Table(name = "uaa_client_role",
        uniqueConstraints = @UniqueConstraint(name = "uk_uaa_client_role", columnNames = {"client_id", "role_id"}))
public class ClientRole extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "client_id", nullable = false)
    private Long clientId;

    @Column(name = "role_id", nullable = false)
    private Long roleId;
}
