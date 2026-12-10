package com.cycads.uaa.identity.entity;

/**
 * 应用级访问控制策略。
 */
public enum AccessPolicy {

    /** 所有有效用户均可登录 */
    ALL,
    /** 仅被授予该应用指定角色的用户可登录 */
    ROLE,
    /** 仅白名单用户可登录 */
    USER;

    public static AccessPolicy parse(String value) {
        if (value == null || value.isBlank()) {
            return ALL;
        }
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return ALL;
        }
    }
}
