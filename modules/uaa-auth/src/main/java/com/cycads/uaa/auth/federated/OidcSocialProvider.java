package com.cycads.uaa.auth.federated;

import com.cycads.uaa.identity.entity.IdentityProvider;
import com.cycads.uaa.identity.service.FederatedProfile;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 标准 OIDC 身份源（Google、Apple、Azure AD、Keycloak、本平台自己 …）。
 *
 * <p>端点全部来自上游的 discovery 文档，因此新增一个 OIDC 源只需要在控制台填 issuer 与 client 信息。
 * ID Token 必须验签（{@link IdTokenVerifier}），用户信息从 claims 里取，必要时再调 {@code userinfo}。</p>
 */
@Component
public class OidcSocialProvider implements SocialProvider {

    private final JsonHttp http;
    private final IdTokenVerifier verifier;
    private final JsonMapper json = JsonMapper.builder().build();
    /** issuer → discovery 元数据 */
    private final Map<String, Map<String, Object>> metadata = new ConcurrentHashMap<>();

    public OidcSocialProvider(JsonHttp http, IdTokenVerifier verifier) {
        this.http = http;
        this.verifier = verifier;
    }

    @Override
    public String type() {
        return "OIDC";
    }

    @Override
    public String authorizeUrl(IdentityProvider provider, String state, String nonce, String codeChallenge) {
        Map<String, Object> meta = discover(provider.getIssuer());
        Map<String, String> params = new LinkedHashMap<>();
        params.put("response_type", "code");
        params.put("client_id", provider.getClientId());
        params.put("redirect_uri", provider.getRedirectUri());
        params.put("scope", StringUtils.hasText(provider.getScopes()) ? provider.getScopes() : "openid profile email");
        params.put("state", state);
        if (nonce != null) {
            params.put("nonce", nonce);
        }
        if (codeChallenge != null) {
            params.put("code_challenge", codeChallenge);
            params.put("code_challenge_method", "S256");
        }
        return meta.get("authorization_endpoint") + "?" + query(params);
    }

    @Override
    @SuppressWarnings("unchecked")
    public FederatedProfile fetchProfile(IdentityProvider provider, String code, String codeVerifier, String expectedNonce) {
        Map<String, Object> meta = discover(provider.getIssuer());
        String tokenEndpoint = String.valueOf(meta.get("token_endpoint"));

        Map<String, String> form = new LinkedHashMap<>();
        form.put("grant_type", "authorization_code");
        form.put("code", code);
        form.put("redirect_uri", provider.getRedirectUri());
        if (codeVerifier != null) {
            form.put("code_verifier", codeVerifier);
        }
        Map<String, String> headers = new LinkedHashMap<>();
        if (StringUtils.hasText(provider.getClientSecret())) {
            String basic = provider.getClientId() + ":" + provider.getClientSecret();
            headers.put("Authorization", "Basic " + Base64.getEncoder()
                    .encodeToString(basic.getBytes(StandardCharsets.UTF_8)));
        } else {
            form.put("client_id", provider.getClientId());
        }

        JsonHttp.Response response = http.postForm(tokenEndpoint, form, headers);
        Map<String, Object> body = parse(response.body());
        if (!response.ok()) {
            throw new FederatedLoginException("上游换取令牌失败：" + response.status()
                    + " " + body.getOrDefault("error", "") + " " + body.getOrDefault("error_description", ""));
        }

        String idToken = (String) body.get("id_token");
        Map<String, Object> claims;
        if (StringUtils.hasText(idToken)) {
            claims = verifier.verify(provider.getIssuer(), idToken, provider.getClientId(), expectedNonce);
        } else {
            // 上游没有返回 id_token（非严格 OIDC）：退回 userinfo，安全性由 TLS 与官方端点保证
            claims = userInfo(meta, body, provider);
        }

        String externalId = claim(claims, "sub", null);
        if (!StringUtils.hasText(externalId)) {
            throw new FederatedLoginException("上游未返回 sub，无法确定用户标识");
        }
        return new FederatedProfile(
                externalId,
                null,
                firstText(claim(claims, provider.getUserNameAttr(), null), claim(claims, "preferred_username", null), externalId),
                firstText(claim(claims, "name", null), claim(claims, "preferred_username", null), externalId),
                claim(claims, provider.getEmailAttr(), "email"),
                claim(claims, provider.getAvatarAttr(), "picture"),
                json.writeValueAsString(claims));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> userInfo(Map<String, Object> meta, Map<String, Object> token, IdentityProvider provider) {
        Object endpoint = meta.get("userinfo_endpoint");
        Object accessToken = token.get("access_token");
        if (endpoint == null || accessToken == null) {
            throw new FederatedLoginException("上游既未返回 id_token，也无法调用 userinfo");
        }
        JsonHttp.Response response = http.get(String.valueOf(endpoint),
                Map.of("Authorization", "Bearer " + accessToken, "Accept", "application/json"));
        if (!response.ok()) {
            throw new FederatedLoginException("读取上游 userinfo 失败：" + response.status());
        }
        Map<String, Object> info = parse(response.body());
        // userinfo 的 sub 同样必须存在；iss 一致性由端点本身保证
        if (!StringUtils.hasText(claim(info, "sub", null))) {
            throw new FederatedLoginException("上游 userinfo 缺少 sub");
        }
        info.putIfAbsent("email", info.get(provider.getEmailAttr()));
        return info;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> discover(String issuer) {
        if (!StringUtils.hasText(issuer)) {
            throw new FederatedLoginException("OIDC 身份源缺少 issuer");
        }
        return metadata.computeIfAbsent(issuer, key -> {
            String url = key + "/.well-known/openid-configuration";
            JsonHttp.Response response = http.get(url, Map.of("Accept", "application/json"));
            if (!response.ok()) {
                throw new FederatedLoginException("读取上游 discovery 失败：" + response.status() + " " + url);
            }
            Object value = json.readValue(response.body(), Object.class);
            if (!(value instanceof Map)) {
                throw new FederatedLoginException("上游 discovery 不是 JSON 对象");
            }
            Map<String, Object> meta = (Map<String, Object>) value;
            if (!key.equals(meta.get("issuer"))) {
                throw new FederatedLoginException("上游 discovery 的 issuer 与配置不一致：" + meta.get("issuer"));
            }
            return meta;
        });
    }

    private Map<String, Object> parse(String text) {
        if (text == null || text.isBlank()) {
            throw new FederatedLoginException("上游返回为空");
        }
        Object value = json.readValue(text, Object.class);
        if (!(value instanceof Map)) {
            throw new FederatedLoginException("上游返回的不是 JSON 对象");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) value;
        return map;
    }

    /** 先取配置指定的属性名，再退到默认属性名；都没有则返回 null。 */
    private static String claim(Map<String, Object> claims, String preferred, String fallback) {
        if (StringUtils.hasText(preferred) && claims.get(preferred) != null) {
            return String.valueOf(claims.get(preferred));
        }
        return fallback == null ? null : (claims.get(fallback) == null ? null : String.valueOf(claims.get(fallback)));
    }

    private static String firstText(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }

    private static String query(Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        params.forEach((k, v) -> {
            if (!StringUtils.hasText(v)) {
                return;
            }
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(JsonHttp.encode(k)).append('=').append(JsonHttp.encode(v));
        });
        return sb.toString();
    }

    /** 供管理台「连通性测试」使用：返回 discovery 的关键端点。 */
    @SuppressWarnings("unchecked")
    public Map<String, Object> probe(String issuer) {
        Map<String, Object> meta = discover(issuer);
        Map<String, Object> result = new LinkedHashMap<>();
        for (String key : List.of("issuer", "authorization_endpoint", "token_endpoint", "jwks_uri", "userinfo_endpoint")) {
            result.put(key, meta.get(key));
        }
        return result;
    }
}
