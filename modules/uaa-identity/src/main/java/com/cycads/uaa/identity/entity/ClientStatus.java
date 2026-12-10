package com.cycads.uaa.identity.entity;

/**
 * 客户端状态。仅 ACTIVE 允许发起授权与获取令牌。
 */
public enum ClientStatus {
    ACTIVE,
    DISABLED
}
