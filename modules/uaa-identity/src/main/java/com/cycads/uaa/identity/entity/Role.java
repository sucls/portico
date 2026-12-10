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
 * 角色。appId 为空表示全局角色（跨应用），否则为某应用私有角色。
 */
@Getter
@Setter
@Entity
@Table(name = "uaa_role", indexes = {
        @Index(name = "idx_uaa_role_app", columnList = "app_id")
})
public class Role extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "app_id")
    private Long appId;

    @Column(nullable = false, length = 64)
    private String code;

    @Column(nullable = false, length = 128)
    private String name;

    @Column(nullable = false)
    private boolean builtin = false;

    @Column(length = 512)
    private String remark;
}
