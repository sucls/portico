package com.cycads.uaa.auth.jwk;

import com.cycads.uaa.auth.config.UaaProperties;
import com.cycads.uaa.identity.entity.JwkKey;
import com.cycads.uaa.identity.repository.JwkKeyRepository;
import com.nimbusds.jose.jwk.RSAKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

/**
 * 签名密钥的生成、加密存储与轮换。
 *
 * <p>私钥使用 AES-256-GCM 加密后入库；密钥材料由 {@code uaa.jwk-secret} 派生。</p>
 */
@Service
public class KeyStoreService {

    private static final Logger log = LoggerFactory.getLogger(KeyStoreService.class);
    private static final String RSA = "RSA";
    private static final int KEY_SIZE = 2048;
    private static final String DEV_SECRET = "uaa-platform-development-secret-do-not-use-in-production";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_LENGTH = 12;

    private final JwkKeyRepository jwkKeyRepository;
    private final SecretKey aesKey;
    private final SecureRandom random = new SecureRandom();

    public KeyStoreService(JwkKeyRepository jwkKeyRepository, UaaProperties properties) {
        this.jwkKeyRepository = jwkKeyRepository;
        String secret = properties.getJwkSecret();
        if (secret == null || secret.isBlank()) {
            log.warn("未配置 uaa.jwk-secret，使用开发默认口令加密私钥；生产环境必须显式配置");
            secret = DEV_SECRET;
        }
        this.aesKey = new SecretKeySpec(sha256(secret), "AES");
    }

    /**
     * 当前用于签发的密钥；不存在时自动生成。
     */
    @Transactional
    public JwkKey activeKey() {
        List<JwkKey> active = jwkKeyRepository.findAllByStatusOrderByIdDesc(JwkKey.JwkStatus.ACTIVE);
        if (!active.isEmpty()) {
            return active.get(0);
        }
        return generate();
    }

    /**
     * 可用于验签的密钥集合（含未过期的退役密钥）。
     */
    @Transactional
    public List<JwkKey> usableKeys() {
        List<JwkKey> keys = jwkKeyRepository.findUsable(
                List.of(JwkKey.JwkStatus.ACTIVE, JwkKey.JwkStatus.RETIRED), LocalDateTime.now());
        if (keys.isEmpty()) {
            generate();
            keys = jwkKeyRepository.findUsable(
                    List.of(JwkKey.JwkStatus.ACTIVE, JwkKey.JwkStatus.RETIRED), LocalDateTime.now());
        }
        return keys;
    }

    /**
     * 轮换：现有 ACTIVE 密钥降级为 RETIRED，并按保留期设定失效时间。
     */
    @Transactional
    public JwkKey rotate(int retentionMinutes) {
        LocalDateTime now = LocalDateTime.now();
        for (JwkKey key : jwkKeyRepository.findAllByStatusOrderByIdDesc(JwkKey.JwkStatus.ACTIVE)) {
            key.setStatus(JwkKey.JwkStatus.RETIRED);
            key.setRetireAt(now);
            key.setExpireAt(now.plusMinutes(Math.max(retentionMinutes, 60)));
            jwkKeyRepository.save(key);
        }
        return generate();
    }

    @Transactional
    public JwkKey generate() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance(RSA);
            generator.initialize(KEY_SIZE, random);
            KeyPair keyPair = generator.generateKeyPair();
            byte[] publicBytes = keyPair.getPublic().getEncoded();
            byte[] privateBytes = keyPair.getPrivate().getEncoded();

            JwkKey key = new JwkKey();
            key.setKid(sha256Hex(publicBytes).substring(0, 16));
            key.setAlgorithm("RS256");
            key.setPublicKey(Base64.getEncoder().encodeToString(publicBytes));
            key.setPrivateKey(encrypt(Base64.getEncoder().encodeToString(privateBytes)));
            key.setStatus(JwkKey.JwkStatus.ACTIVE);
            JwkKey saved = jwkKeyRepository.save(key);
            log.info("已生成 JWT 签名密钥 kid={}", saved.getKid());
            return saved;
        } catch (Exception e) {
            throw new IllegalStateException("生成签名密钥失败", e);
        }
    }

    public RSAKey toRsaKey(JwkKey key) {
        try {
            byte[] publicBytes = Base64.getDecoder().decode(key.getPublicKey());
            byte[] privateBytes = Base64.getDecoder().decode(decrypt(key.getPrivateKey()));
            KeyFactory factory = KeyFactory.getInstance(RSA);
            RSAPublicKey publicKey = (RSAPublicKey) factory.generatePublic(new X509EncodedKeySpec(publicBytes));
            RSAPrivateKey privateKey = (RSAPrivateKey) factory.generatePrivate(new PKCS8EncodedKeySpec(privateBytes));
            return new RSAKey.Builder(publicKey)
                    .privateKey(privateKey)
                    .keyID(key.getKid())
                    .algorithm(com.nimbusds.jose.JWSAlgorithm.RS256)
                    .build();
        } catch (Exception e) {
            throw new IllegalStateException("解析签名密钥失败：kid=" + key.getKid(), e);
        }
    }

    private String encrypt(String plain) {
        try {
            byte[] iv = new byte[IV_LENGTH];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] cipherText = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(cipherText, 0, combined, iv.length, cipherText.length);
            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new IllegalStateException("私钥加密失败", e);
        }
    }

    private String decrypt(String encoded) {
        try {
            byte[] combined = Base64.getDecoder().decode(encoded);
            byte[] iv = new byte[IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, IV_LENGTH);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, aesKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plain = cipher.doFinal(combined, IV_LENGTH, combined.length - IV_LENGTH);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("私钥解密失败，请检查 uaa.jwk-secret 是否与写入时一致", e);
        }
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String sha256Hex(byte[] value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value);
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
