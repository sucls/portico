package com.cycads.uaa.auth.federated;

import com.cycads.uaa.identity.entity.IdentityProvider;
import com.cycads.uaa.identity.entity.User;
import com.cycads.uaa.identity.service.FederatedIdentityService;
import com.cycads.uaa.identity.service.FederatedProfile;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 联邦登录的流程编排：发起（存 state/nonce/PKCE）→ 回调（校验、换令牌、落库）。
 *
 * <p>不建会话、不写 SecurityContext——那是 {@link FederatedLoginController} 的事，
 * 这样这个类可以被单测直接调用。</p>
 */
@Service
public class FederatedLoginService {

    private static final String SESSION_PREFIX = "uaa.fed.";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final FederatedIdentityService identities;
    private final Map<String, SocialProvider> providersByType = new LinkedHashMap<>();

    public FederatedLoginService(FederatedIdentityService identities, List<SocialProvider> providers) {
        this.identities = identities;
        for (SocialProvider provider : providers) {
            providersByType.put(provider.type(), provider);
        }
        if (providersByType.isEmpty()) {
            throw new IllegalStateException("没有可用的第三方身份源适配器");
        }
    }

    /** 登录页展示用：已启用的身份源。 */
    public List<IdentityProvider> enabledProviders() {
        return identities.activeProviders();
    }

    /** 第一步：生成 state/nonce/PKCE 存会话，返回上游授权地址。 */
    public String startUrl(String idpCode, HttpSession session) {
        IdentityProvider provider = identities.requireActive(idpCode);
        SocialProvider adapter = adapterOf(provider);

        String state = randomToken(24);
        String nonce = "OIDC".equals(provider.getType()) ? randomToken(24) : null;
        String verifier = randomToken(48);
        String challenge = sha256Base64Url(verifier);

        String key = SESSION_PREFIX + provider.getCode();
        session.setAttribute(key + ".state", state);
        session.setAttribute(key + ".nonce", nonce);
        session.setAttribute(key + ".verifier", verifier);

        return adapter.authorizeUrl(provider, state, nonce, challenge);
    }

    /** 第二步：校验 state，换令牌并取用户信息，落到本地账号。 */
    public Result finish(String idpCode, String code, String state, HttpServletRequest request) {
        IdentityProvider provider = identities.requireActive(idpCode);
        if (!StringUtils.hasText(code)) {
            throw new FederatedLoginException("上游未返回授权码");
        }
        HttpSession session = request.getSession(false);
        if (session == null) {
            throw new FederatedLoginException("会话已过期，请重新发起登录");
        }
        String key = SESSION_PREFIX + provider.getCode();
        Object expectedState = session.getAttribute(key + ".state");
        if (expectedState == null || !expectedState.equals(state)) {
            throw new FederatedLoginException("state 校验失败，请重新发起登录");
        }
        String nonce = (String) session.getAttribute(key + ".nonce");
        String verifier = (String) session.getAttribute(key + ".verifier");
        session.removeAttribute(key + ".state");
        session.removeAttribute(key + ".nonce");
        session.removeAttribute(key + ".verifier");

        SocialProvider adapter = adapterOf(provider);
        FederatedProfile profile = adapter.fetchProfile(provider, code, verifier, nonce);
        FederatedIdentityService.Resolved resolved = identities.resolve(provider, profile);
        return new Result(resolved.user(), provider, resolved.created());
    }

    /** 登录结果：本地账号 + 来源身份源 + 是否本次自动创建。 */
    public record Result(User user, IdentityProvider provider, boolean created) {
    }

    private SocialProvider adapterOf(IdentityProvider provider) {
        SocialProvider adapter = providersByType.get(provider.getType());
        if (adapter == null) {
            throw new FederatedLoginException("暂不支持的身份源类型：" + provider.getType());
        }
        return adapter;
    }

    private static String randomToken(int bytes) {
        byte[] buffer = new byte[bytes];
        RANDOM.nextBytes(buffer);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(buffer);
    }

    private static String sha256Base64Url(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
