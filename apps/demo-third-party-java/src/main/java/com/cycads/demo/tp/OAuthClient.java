package com.cycads.demo.tp;

import org.springframework.stereotype.Component;

import java.math.BigInteger;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.RSAPublicKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 与 Portico 认证中心的全部协议交互，只用 JDK 自带的 HttpClient 与 Signature。
 *
 * <p>注册成 Spring Bean，但**没有借用任何 OAuth/OIDC 库**：没有 oauth2-client，也没有 Nimbus。
 *
 * <p>不使用任何 OAuth/OIDC 库：拼授权地址、换令牌、验签、登出逐条手写，
 * 目的是让第三方团队看清每一步的 HTTP 报文；换成 .NET / PHP / Go 时照抄报文即可。</p>
 */
@Component
public class OAuthClient {

    private final OAuthProperties props;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    /** discovery 结果缓存：只要 issuer 不变，端点就不用重复拉。 */
    private volatile Map<String, Object> metadata;
    /** JWKS 公钥缓存，按 kid 索引；认证中心轮换密钥后 kid 变化会自动回源。 */
    private final Map<String, PublicKey> keyCache = new ConcurrentHashMap<>();

    public OAuthClient(OAuthProperties props) {
        this.props = props;
    }

    public OAuthProperties properties() {
        return props;
    }

    /* ------------------------------------------------------------------ *
     * 0. 发现：只配 issuer，其余端点从元数据里取
     * ------------------------------------------------------------------ */

    @SuppressWarnings("unchecked")
    public Map<String, Object> discover() {
        Map<String, Object> cached = this.metadata;
        if (cached != null) {
            return cached;
        }
        String url = props.getIssuer() + "/.well-known/openid-configuration";
        HttpResponse<String> res = get(url, null);
        if (res.statusCode() != 200) {
            throw new OAuthException("读取 discovery 失败：" + res.statusCode() + " " + url);
        }
        Map<String, Object> meta = Json.parseObject(res.body());
        Object issuer = meta.get("issuer");
        if (!props.getIssuer().equals(issuer)) {
            // issuer 不一致说明指错了环境，继续下去只会在验签阶段报更晦涩的错
            throw new OAuthException("discovery 的 issuer（" + issuer + "）与配置（" + props.getIssuer() + "）不一致");
        }
        this.metadata = meta;
        return meta;
    }

    public String endpoint(String name) {
        Object value = discover().get(name);
        if (value == null) {
            throw new OAuthException("元数据缺少 " + name);
        }
        return value.toString();
    }

    /* ------------------------------------------------------------------ *
     * 1. 授权请求
     * ------------------------------------------------------------------ */

    /** PKCE 一对：verifier 随机串，challenge = SHA-256(verifier) 的 base64url。 */
    public record Pkce(String verifier, String challenge) {
    }

    public static Pkce createPkce() {
        byte[] random = randomBytes(32);
        String verifier = base64Url(random);
        String challenge = base64Url(sha256(verifier.getBytes(StandardCharsets.US_ASCII)));
        return new Pkce(verifier, challenge);
    }

    public static String randomToken(int bytes) {
        return base64Url(randomBytes(bytes));
    }

    /**
     * 授权地址。state 防登录 CSRF，nonce 防 ID Token 重放，
     * code_challenge 保证授权码即使被截获也换不到令牌。
     */
    public String authorizeUrl(String state, String nonce, String codeChallenge) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("response_type", "code");
        params.put("client_id", props.getClientId());
        params.put("redirect_uri", props.getRedirectUri());
        params.put("scope", String.join(" ", props.getScopes()));
        params.put("state", state);
        params.put("nonce", nonce);
        if (codeChallenge != null) {
            params.put("code_challenge", codeChallenge);
            params.put("code_challenge_method", "S256");
        }
        return endpoint("authorization_endpoint") + "?" + form(params);
    }

    /* ------------------------------------------------------------------ *
     * 2. 令牌请求
     * ------------------------------------------------------------------ */

    /**
     * 授权码换令牌。机密客户端用 HTTP Basic 传密钥（不放请求体，避免进日志）；
     * 公开客户端只带 client_id 与 code_verifier。
     */
    public Map<String, Object> exchangeCode(String code, String codeVerifier) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("grant_type", "authorization_code");
        form.put("code", code);
        form.put("redirect_uri", props.getRedirectUri());
        if (codeVerifier != null) {
            form.put("code_verifier", codeVerifier);
        }

        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Content-Type", "application/x-www-form-urlencoded");
        headers.put("Accept", "application/json");
        if (props.isPublicClient()) {
            form.put("client_id", props.getClientId());
        } else {
            String basic = props.getClientId() + ":" + props.getClientSecret();
            headers.put("Authorization", "Basic " + Base64.getEncoder()
                    .encodeToString(basic.getBytes(StandardCharsets.UTF_8)));
        }

        HttpResponse<String> res = post(endpoint("token_endpoint"), form(form), headers);
        Map<String, Object> body = res.body() == null || res.body().isBlank()
                ? Map.of() : Json.parseObject(res.body());
        if (res.statusCode() != 200) {
            throw new OAuthException("换取令牌失败：" + res.statusCode()
                    + " " + body.getOrDefault("error", "") + " " + body.getOrDefault("error_description", ""));
        }
        return body;
    }

    /* ------------------------------------------------------------------ *
     * 3. 校验 ID Token 与读取用户信息
     * ------------------------------------------------------------------ */

    /**
     * 校验 ID Token：RS256 签名（JWKS 公钥）、iss、aud、exp、nonce。
     *
     * <p>只 base64 解码看 payload 等于没验，任何人都能伪造；生产环境这几步一个都不能省。</p>
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> verifyIdToken(String idToken, String expectedNonce) {
        if (idToken == null || idToken.split("\\.").length != 3) {
            throw new OAuthException("ID Token 格式不正确");
        }
        String[] parts = idToken.split("\\.");
        Map<String, Object> header = Json.parseObject(new String(base64UrlDecode(parts[0]), StandardCharsets.UTF_8));
        Map<String, Object> claims = Json.parseObject(new String(base64UrlDecode(parts[1]), StandardCharsets.UTF_8));

        if (!"RS256".equals(header.get("alg"))) {
            throw new OAuthException("不支持的签名算法：" + header.get("alg"));
        }
        PublicKey key = publicKey(String.valueOf(header.get("kid")));
        try {
            Signature verifier = Signature.getInstance("SHA256withRSA");
            verifier.initVerify(key);
            verifier.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
            if (!verifier.verify(base64UrlDecode(parts[2]))) {
                throw new OAuthException("ID Token 签名校验失败");
            }
        } catch (OAuthException e) {
            throw e;
        } catch (Exception e) {
            throw new OAuthException("ID Token 验签异常：" + e.getMessage());
        }

        if (!props.getIssuer().equals(claims.get("iss"))) {
            throw new OAuthException("ID Token 的 iss 不正确：" + claims.get("iss"));
        }
        Object aud = claims.get("aud");
        boolean audOk = aud instanceof List<?> list
                ? list.contains(props.getClientId())
                : props.getClientId().equals(aud);
        if (!audOk) {
            throw new OAuthException("ID Token 的 aud 不包含本应用");
        }
        long exp = ((Number) claims.getOrDefault("exp", 0)).longValue();
        if (exp * 1000 <= System.currentTimeMillis()) {
            throw new OAuthException("ID Token 已过期");
        }
        if (expectedNonce != null && !expectedNonce.equals(claims.get("nonce"))) {
            throw new OAuthException("ID Token 的 nonce 不匹配");
        }
        return claims;
    }

    /** JWK（n / e）转 Java 公钥：base64url 解码成大整数，再构造 RSAPublicKey。 */
    @SuppressWarnings("unchecked")
    public PublicKey publicKey(String kid) {
        PublicKey cached = keyCache.get(kid);
        if (cached != null) {
            return cached;
        }
        HttpResponse<String> res = get(endpoint("jwks_uri"), Map.of("Accept", "application/json"));
        if (res.statusCode() != 200) {
            throw new OAuthException("读取 JWKS 失败：" + res.statusCode());
        }
        Map<String, Object> body = Json.parseObject(res.body());
        List<Map<String, Object>> keys = (List<Map<String, Object>>) body.get("keys");
        if (keys != null) {
            for (Map<String, Object> jwk : keys) {
                try {
                    BigInteger modulus = new BigInteger(1, base64UrlDecode(String.valueOf(jwk.get("n"))));
                    BigInteger exponent = new BigInteger(1, base64UrlDecode(String.valueOf(jwk.get("e"))));
                    PublicKey key = KeyFactory.getInstance("RSA")
                            .generatePublic(new RSAPublicKeySpec(modulus, exponent));
                    keyCache.put(String.valueOf(jwk.get("kid")), key);
                } catch (Exception e) {
                    throw new OAuthException("解析 JWK 失败：" + e.getMessage());
                }
            }
        }
        PublicKey key = keyCache.get(kid);
        if (key == null) {
            throw new OAuthException("JWKS 中没有 kid=" + kid + " 的公钥");
        }
        return key;
    }

    public Map<String, Object> userInfo(String accessToken) {
        HttpResponse<String> res = get(endpoint("userinfo_endpoint"),
                Map.of("Authorization", "Bearer " + accessToken, "Accept", "application/json"));
        if (res.statusCode() != 200) {
            throw new OAuthException("读取用户信息失败：" + res.statusCode() + " " + res.body());
        }
        return Json.parseObject(res.body());
    }

    /* ------------------------------------------------------------------ *
     * 4. 登出
     * ------------------------------------------------------------------ */

    /**
     * 认证中心登出地址（RP-Initiated Logout）。
     * id_token_hint 告诉中心是哪个会话要退；post_logout_redirect_uri 必须已登记。
     */
    public String logoutUrl(String idToken, String state) {
        Map<String, String> params = new LinkedHashMap<>();
        if (idToken != null) {
            params.put("id_token_hint", idToken);
        }
        params.put("post_logout_redirect_uri", props.getPostLogoutRedirectUri());
        if (state != null) {
            params.put("state", state);
        }
        return endpoint("end_session_endpoint") + "?" + form(params);
    }

    /* ------------------------------------------------------------------ *
     * HTTP / 编码小工具
     * ------------------------------------------------------------------ */

    private HttpResponse<String> get(String url, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10)).GET();
        if (headers != null) {
            headers.forEach(builder::header);
        }
        return send(builder.build());
    }

    private HttpResponse<String> post(String url, String body, Map<String, String> headers) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        headers.forEach(builder::header);
        return send(builder.build());
    }

    private HttpResponse<String> send(HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new OAuthException("调用认证中心失败：" + e.getMessage());
        }
    }

    private static String form(Map<String, String> params) {
        StringBuilder sb = new StringBuilder();
        params.forEach((k, v) -> {
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(URLEncoder.encode(k, StandardCharsets.UTF_8))
                    .append('=')
                    .append(URLEncoder.encode(v, StandardCharsets.UTF_8));
        });
        return sb.toString();
    }

    private static byte[] randomBytes(int n) {
        byte[] bytes = new byte[n];
        new java.security.SecureRandom().nextBytes(bytes);
        return bytes;
    }

    private static String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static byte[] base64UrlDecode(String value) {
        return Base64.getUrlDecoder().decode(value);
    }

    private static byte[] sha256(byte[] input) {
        try {
            return java.security.MessageDigest.getInstance("SHA-256").digest(input);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** 协议层错误，页面会把消息原样展示出来方便排查。 */
    public static class OAuthException extends RuntimeException {
        public OAuthException(String message) {
            super(message);
        }
    }
}
