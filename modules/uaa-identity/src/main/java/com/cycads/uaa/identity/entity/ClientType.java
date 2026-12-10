package com.cycads.uaa.identity.entity;

/**
 * 客户端类型，决定默认授权模式与密钥策略。
 */
public enum ClientType {

    /** 服务端 Web 应用：授权码，机密客户端 */
    WEB_SERVER,
    /** 单页应用 / 移动端：授权码 + PKCE，公开客户端 */
    PUBLIC_SPA,
    /** 服务间调用：客户端凭证 */
    SERVICE,
    /** 无前端设备：设备码 */
    DEVICE
}
