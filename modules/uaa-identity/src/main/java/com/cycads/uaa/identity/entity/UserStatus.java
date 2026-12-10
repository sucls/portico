package com.cycads.uaa.identity.entity;

/**
 * 用户状态。仅 ACTIVE 允许登录。
 */
public enum UserStatus {

    /** 正常 */
    ACTIVE,
    /** 禁用（管理员操作） */
    DISABLED,
    /** 锁定（登录失败超限，自动解锁） */
    LOCKED,
    /** 已过期 */
    EXPIRED
}
