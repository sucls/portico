package com.cycads.uaa.auth.jwk;

import com.cycads.uaa.identity.entity.JwkKey;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSelector;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 基于数据库的 JWK 源。带本地缓存，多实例读取同一数据源，天然一致。
 */
@Component
public class DbJwkSource implements JWKSource<SecurityContext> {

    private static final long CACHE_MILLIS = 60_000L;

    private final KeyStoreService keyStoreService;

    private volatile Cached cached;

    public DbJwkSource(KeyStoreService keyStoreService) {
        this.keyStoreService = keyStoreService;
    }

    @Override
    public List<JWK> get(JWKSelector jwkSelector, SecurityContext context) {
        return jwkSelector.select(currentSet());
    }

    /**
     * 供密钥轮换后主动失效缓存。
     */
    public void invalidate() {
        this.cached = null;
    }

    private JWKSet currentSet() {
        Cached snapshot = this.cached;
        long now = System.currentTimeMillis();
        if (snapshot != null && snapshot.expiresAt() > now) {
            return snapshot.jwkSet();
        }
        synchronized (this) {
            if (this.cached != null && this.cached.expiresAt() > now) {
                return this.cached.jwkSet();
            }
            List<JWK> jwks = keyStoreService.usableKeys().stream()
                    .map(keyStoreService::toRsaKey)
                    .map(JWK.class::cast)
                    .toList();
            JWKSet set = new JWKSet(jwks);
            this.cached = new Cached(set, now + CACHE_MILLIS);
            return set;
        }
    }

    private record Cached(JWKSet jwkSet, long expiresAt) {
    }
}
