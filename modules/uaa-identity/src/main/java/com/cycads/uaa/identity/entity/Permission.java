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

/**
 * 权限码。appId 为空表示全局权限，否则为应用私有权限。
 */
@Getter
@Setter
@Entity
@Table(name = "uaa_permission", indexes = {
        @Index(name = "idx_uaa_permission_app", columnList = "app_id")
})
public class Permission extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "app_id")
    private Long appId;

    @Column(nullable = false, length = 128)
    private String code;

    @Column(nullable = false, length = 128)
    private String name;

    /** MENU / API / BUTTON / DATA，供接入方自行解释 */
    @Column(length = 32)
    private String type = "API";

    @Column(length = 512)
    private String remark;
}
