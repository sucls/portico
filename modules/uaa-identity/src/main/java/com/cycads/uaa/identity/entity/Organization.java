package com.cycads.uaa.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * 组织（部门）树。采用邻接表 + 冗余全路径，便于子树检索。
 */
@Getter
@Setter
@Entity
@Table(name = "uaa_organization")
public class Organization extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(nullable = false, unique = true, length = 64)
    private String code;

    @Column(nullable = false, length = 128)
    private String name;

    /** 形如 /1/3/7/，便于前缀匹配子树 */
    @Column(name = "full_path", length = 512)
    private String fullPath;

    @Column(name = "sort_no", nullable = false)
    private int sortNo = 0;

    @Column(nullable = false, length = 16)
    private String status = "ACTIVE";

    @Column(length = 512)
    private String remark;
}
