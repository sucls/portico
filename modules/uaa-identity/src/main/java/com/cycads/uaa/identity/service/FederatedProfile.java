package com.cycads.uaa.identity.service;

/**
 * 从上游身份源拿到的用户信息，已归一化。
 *
 * <p>{@code externalId} 必须是上游的**不可变标识**（Google 的 sub、GitHub 的 id、微信的 openid），
 * 不能用 email 或昵称，它们都会变。</p>
 */
public record FederatedProfile(
        String externalId,
        String externalUnionId,
        String username,
        String nickname,
        String email,
        String avatar,
        String rawProfile) {
}
