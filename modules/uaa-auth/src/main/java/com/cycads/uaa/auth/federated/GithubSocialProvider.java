package com.cycads.uaa.auth.federated;

import com.cycads.uaa.identity.entity.IdentityProvider;
import com.cycads.uaa.identity.service.FederatedProfile;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GitHub（纯 OAuth2，没有 id_token）。
 *
 * <p>没有 ID Token 就没有签名可验，安全性只能靠「HTTPS + 官方 API」；
 * 因此{{@code redirect_uri} 必须精确匹配，且不能把 access_token 透给浏览器。
 * 用户标识用数字 {@code id}（{@code login} 可以改名）。</p>
 */
@Component
public class GithubSocialProvider implements SocialProvider {

    private static final String AUTHORIZE = "https://github.com/login/oauth/authorize";
    private static final String TOKEN = "https://github.com/login/oauth/access_token";
    private static final String API = "https://api.github.com";

    private final JsonHttp http;
    private final JsonMapper json = JsonMapper.builder().build();

    public GithubSocialProvider(JsonHttp http) {
        this.http = http;
    }

    @Override
    public String type() {
        return "OAUTH2";
    }

    @Override
    public String authorizeUrl(IdentityProvider provider, String state, String nonce, String codeChallenge) {
        // GitHub 支持 PKCE（自 2022 起），code_challenge 可直接带上
        StringBuilder url = new StringBuilder(AUTHORIZE)
                .append("?client_id=").append(JsonHttp.encode(provider.getClientId()))
                .append("&redirect_uri=").append(JsonHttp.encode(provider.getRedirectUri()))
                .append("&response_type=code")
                .append("&scope=").append(JsonHttp.encode(
                        StringUtils.hasText(provider.getScopes()) ? provider.getScopes() : "read:user user:email"))
                .append("&state=").append(JsonHttp.encode(state))
                .append("&allow_signup=true");
        if (codeChallenge != null) {
            url.append("&code_challenge=").append(JsonHttp.encode(codeChallenge))
                    .append("&code_challenge_method=S256");
        }
        return url.toString();
    }

    @Override
    public FederatedProfile fetchProfile(IdentityProvider provider, String code, String codeVerifier, String expectedNonce) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("client_id", provider.getClientId());
        form.put("client_secret", provider.getClientSecret());
        form.put("code", code);
        form.put("redirect_uri", provider.getRedirectUri());
        if (codeVerifier != null) {
            form.put("code_verifier", codeVerifier);
        }
        JsonHttp.Response tokenResponse = http.postForm(TOKEN, form, Map.of());
        Map<String, Object> token = parse(tokenResponse.body(), "换取 GitHub 令牌");
        String accessToken = (String) token.get("access_token");
        if (!tokenResponse.ok() || !StringUtils.hasText(accessToken)) {
            throw new FederatedLoginException("GitHub 换取令牌失败：" + token.get("error")
                    + " " + token.get("error_description"));
        }

        Map<String, String> headers = Map.of(
                "Authorization", "Bearer " + accessToken,
                "Accept", "application/vnd.github+json",
                "User-Agent", "portico-uaa",
                "X-GitHub-Api-Version", "2022-11-28");
        Map<String, Object> user = parse(http.get(API + "/user", headers).body(), "读取 GitHub 用户");
        Object id = user.get("id");
        if (id == null) {
            throw new FederatedLoginException("GitHub 未返回用户 id");
        }

        String email = primaryVerifiedEmail(headers);
        return new FederatedProfile(
                String.valueOf(id),
                null,
                asText(user.get("login")),
                StringUtils.hasText(asText(user.get("name"))) ? asText(user.get("name")) : asText(user.get("login")),
                email,
                asText(user.get("avatar_url")),
                json.writeValueAsString(user));
    }

    /**
     * 取主邮箱且必须 verified——未验证的邮箱不能用于账号关联，否则等于允许冒用。
     */
    @SuppressWarnings("unchecked")
    private String primaryVerifiedEmail(Map<String, String> headers) {
        try {
            JsonHttp.Response response = http.get(API + "/user/emails", headers);
            if (!response.ok()) {
                return null;
            }
            List<Map<String, Object>> emails = (List<Map<String, Object>>) json.readValue(response.body(), List.class);
            String fallback = null;
            for (Map<String, Object> item : emails) {
                boolean verified = Boolean.TRUE.equals(item.get("verified"));
                if (!verified) {
                    continue;
                }
                if (Boolean.TRUE.equals(item.get("primary"))) {
                    return asText(item.get("email"));
                }
                if (fallback == null) {
                    fallback = asText(item.get("email"));
                }
            }
            return fallback;
        } catch (RuntimeException e) {
            // 没申请 user:email 权限时会失败，不影响登录
            return null;
        }
    }

    private Map<String, Object> parse(String text, String action) {
        if (text == null || text.isBlank()) {
            throw new FederatedLoginException(action + "失败：响应为空");
        }
        Object value = json.readValue(text, Object.class);
        if (!(value instanceof Map)) {
            throw new FederatedLoginException(action + "失败：响应不是 JSON 对象");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) value;
        return map;
    }

    private static String asText(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
