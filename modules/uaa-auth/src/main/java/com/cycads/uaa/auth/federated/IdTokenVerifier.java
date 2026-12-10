package com.cycads.uaa.auth.federated;

import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 上游 ID Token 校验：RS256 签名（JWKS）、iss、aud、exp、nonce。
 *
 * <p>只 base64 解码看 payload 等于没验——任何人都能伪造。JWKS 按 issuer 缓存，
 * 上游轮换密钥（kid 变化）时会自动回源。</p>
 */
@Component
public class IdTokenVerifier {

    private final JsonHttp http;
    private final JsonMapper json = JsonMapper.builder().build();
    /** key = issuer#kid */
    private final Map<String, PublicKey> keys = new ConcurrentHashMap<>();
    /** issuer → jwks_uri */
    private final Map<String, String> jwksUris = new ConcurrentHashMap<>();

    public IdTokenVerifier(JsonHttp http) {
        this.http = http;
    }

    /**
     * 校验并返回 claims。
     *
     * @param issuer     期望的签发者（与 IdP 配置一致）
     * @param clientId   期望的受众
     * @param expectedNonce 允许为空（不校验 nonce）
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> verify(String issuer, String idToken, String clientId, String expectedNonce) {
        String[] parts = idToken == null ? new String[0] : idToken.split("\\.");
        if (parts.length != 3) {
            throw new FederatedLoginException("上游 ID Token 格式不正确");
        }
        Map<String, Object> header = parse(new String(decode(parts[0]), java.nio.charset.StandardCharsets.UTF_8));
        Map<String, Object> claims = parse(new String(decode(parts[1]), java.nio.charset.StandardCharsets.UTF_8));

        if (!"RS256".equals(header.get("alg"))) {
            throw new FederatedLoginException("不支持的 ID Token 签名算法：" + header.get("alg"));
        }
        PublicKey key = publicKey(issuer, String.valueOf(header.get("kid")));
        try {
            Signature verifier = Signature.getInstance("SHA256withRSA");
            verifier.initVerify(key);
            verifier.update((parts[0] + "." + parts[1]).getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            if (!verifier.verify(Base64.getUrlDecoder().decode(parts[2]))) {
                throw new FederatedLoginException("上游 ID Token 签名校验失败");
            }
        } catch (FederatedLoginException e) {
            throw e;
        } catch (Exception e) {
            throw new FederatedLoginException("上游 ID Token 验签异常：" + e.getMessage());
        }

        if (!issuer.equals(claims.get("iss"))) {
            throw new FederatedLoginException("上游 ID Token 的 iss 不正确：" + claims.get("iss"));
        }
        Object aud = claims.get("aud");
        boolean audOk = aud instanceof List<?> list ? list.contains(clientId) : clientId.equals(aud);
        if (!audOk) {
            throw new FederatedLoginException("上游 ID Token 的 aud 不包含本应用");
        }
        long exp = claims.get("exp") instanceof Number n ? n.longValue() : 0L;
        if (exp * 1000 <= System.currentTimeMillis()) {
            throw new FederatedLoginException("上游 ID Token 已过期");
        }
        if (expectedNonce != null && !expectedNonce.equals(claims.get("nonce"))) {
            throw new FederatedLoginException("上游 ID Token 的 nonce 不匹配");
        }
        return claims;
    }

    @SuppressWarnings("unchecked")
    private PublicKey publicKey(String issuer, String kid) {
        String cacheKey = issuer + "#" + kid;
        PublicKey cached = keys.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        String jwksUri = jwksUris.computeIfAbsent(issuer, this::discoverJwksUri);
        JsonHttp.Response response = http.get(jwksUri, Map.of("Accept", "application/json"));
        if (!response.ok()) {
            throw new FederatedLoginException("读取上游 JWKS 失败：" + response.status());
        }
        Map<String, Object> body = parse(response.body());
        List<Map<String, Object>> jwks = (List<Map<String, Object>>) body.get("keys");
        if (jwks != null) {
            for (Map<String, Object> jwk : jwks) {
                try {
                    BigInteger n = new BigInteger(1, Base64.getUrlDecoder().decode(String.valueOf(jwk.get("n"))));
                    BigInteger e = new BigInteger(1, Base64.getUrlDecoder().decode(String.valueOf(jwk.get("e"))));
                    PublicKey key = KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(n, e));
                    keys.put(issuer + "#" + jwk.get("kid"), key);
                } catch (Exception ex) {
                    throw new FederatedLoginException("解析上游 JWK 失败：" + ex.getMessage());
                }
            }
        }
        PublicKey key = keys.get(cacheKey);
        if (key == null) {
            throw new FederatedLoginException("上游 JWKS 中没有 kid=" + kid + " 的公钥");
        }
        return key;
    }

    @SuppressWarnings("unchecked")
    private String discoverJwksUri(String issuer) {
        String url = issuer + "/.well-known/openid-configuration";
        JsonHttp.Response response = http.get(url, Map.of("Accept", "application/json"));
        if (!response.ok()) {
            throw new FederatedLoginException("读取上游 discovery 失败：" + response.status() + " " + url);
        }
        Object jwksUri = parse(response.body()).get("jwks_uri");
        if (jwksUri == null) {
            throw new FederatedLoginException("上游元数据缺少 jwks_uri");
        }
        return jwksUri.toString();
    }

    private static byte[] decode(String value) {
        return Base64.getUrlDecoder().decode(value);
    }

    private Map<String, Object> parse(String jsonText) {
        Object value = json.readValue(jsonText, Object.class);
        if (!(value instanceof Map)) {
            throw new FederatedLoginException("上游返回的不是 JSON 对象");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) value;
        return map;
    }
}
