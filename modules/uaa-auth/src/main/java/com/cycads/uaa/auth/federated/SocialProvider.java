package com.cycads.uaa.auth.federated;

import com.cycads.uaa.identity.entity.IdentityProvider;
import com.cycads.uaa.identity.service.FederatedProfile;

/**
 * 上游身份源适配器。每种 {@code IdentityProvider.type} 对应一个实现。
 *
 * <p>标准 OIDC 与纯 OAuth2 的差异（有没有 id_token、userinfo 字段长什么样）
 * 在这一层被抹平，上层 {@link FederatedLoginService} 只认 {@link FederatedProfile}。</p>
 */
public interface SocialProvider {

    /** 对应的 {@code IdentityProvider.type}：OIDC / OAUTH2 / WECHAT。 */
    String type();

    /**
     * 拼上游授权地址。
     *
     * @param state        防 CSRF，回调时比对
     * @param nonce        OIDC 写入 id_token，回调时比对；OAuth2 型可为 null
     * @param codeChallenge PKCE 挑战值，上游不支持时可忽略
     */
    String authorizeUrl(IdentityProvider provider, String state, String nonce, String codeChallenge);

    /**
     * 用授权码换令牌并取用户信息。
     *
     * @param codeVerifier PKCE 原文；未使用 PKCE 时为 null
     */
    FederatedProfile fetchProfile(IdentityProvider provider, String code, String codeVerifier, String expectedNonce);
}
