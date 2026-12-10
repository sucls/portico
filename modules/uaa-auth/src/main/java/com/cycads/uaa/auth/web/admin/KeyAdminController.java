package com.cycads.uaa.auth.web.admin;

import io.swagger.v3.oas.annotations.tags.Tag;

import com.cycads.uaa.auth.config.UaaProperties;
import com.cycads.uaa.auth.jwk.DbJwkSource;
import com.cycads.uaa.auth.jwk.KeyStoreService;
import com.cycads.uaa.identity.entity.JwkKey;
import com.cycads.uaa.identity.repository.JwkKeyRepository;
import org.springframework.security.core.Authentication;
import com.cycads.uaa.identity.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 签名密钥管理：查看与轮换。
 */
@Tag(name = "签名密钥", description = "查看签名密钥状态与触发轮换，轮换后旧密钥保留至过期")
@RestController
@RequestMapping("/admin/api/keys")
public class KeyAdminController {

    private final JwkKeyRepository jwkKeyRepository;
    private final KeyStoreService keyStoreService;
    private final DbJwkSource dbJwkSource;
    private final AuditLogService auditLogService;
    private final UaaProperties properties;

    public KeyAdminController(JwkKeyRepository jwkKeyRepository,
                              KeyStoreService keyStoreService,
                              DbJwkSource dbJwkSource,
                              AuditLogService auditLogService,
                              UaaProperties properties) {
        this.jwkKeyRepository = jwkKeyRepository;
        this.keyStoreService = keyStoreService;
        this.dbJwkSource = dbJwkSource;
        this.auditLogService = auditLogService;
        this.properties = properties;
    }

    @GetMapping
    public List<JwkKey> list() {
        return jwkKeyRepository.findAllByStatusInOrderByIdDesc(
                List.of(JwkKey.JwkStatus.ACTIVE, JwkKey.JwkStatus.RETIRED));
    }

    @PostMapping("/rotate")
    public JwkKey rotate(Authentication authentication, HttpServletRequest request) {
        JwkKey created = keyStoreService.rotate(properties.getKeyRetentionMinutes());
        dbJwkSource.invalidate();
        auditLogService.record(authentication == null ? "system" : authentication.getName(), "JWK_ROTATE", "JWK",
                created.getKid(), null, request.getRemoteAddr());
        return created;
    }
}
