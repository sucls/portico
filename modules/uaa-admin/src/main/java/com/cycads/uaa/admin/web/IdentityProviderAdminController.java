package com.cycads.uaa.admin.web;

import com.cycads.uaa.admin.dto.IdentityProviderRequest;
import com.cycads.uaa.identity.entity.IdentityProvider;
import com.cycads.uaa.identity.entity.UserIdentity;
import com.cycads.uaa.identity.service.AuditLogService;
import com.cycads.uaa.identity.service.FederatedIdentityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 第三方身份源管理与账号绑定关系维护。
 */
@Tag(name = "身份源", description = "管理 Google / GitHub / 微信等第三方登录入口与用户的绑定关系")
@RestController
@RequestMapping("/admin/api")
public class IdentityProviderAdminController {

    private final FederatedIdentityService federatedIdentityService;
    private final AuditLogService auditLogService;

    public IdentityProviderAdminController(FederatedIdentityService federatedIdentityService,
                                           AuditLogService auditLogService) {
        this.federatedIdentityService = federatedIdentityService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/idps")
    public List<IdentityProvider> list() {
        return federatedIdentityService.allProviders();
    }

    @Operation(summary = "新增身份源", description = "回调地址应填 {对外地址}/federated/callback/{标识}，并同步登记到上游")
    @PostMapping("/idps")
    public IdentityProvider create(@Valid @RequestBody IdentityProviderRequest request,
                                   Authentication authentication, HttpServletRequest servletRequest) {
        IdentityProvider created = federatedIdentityService.create(request.toCommand());
        audit(authentication, "IDP_CREATE", created.getId(), created.getCode(), servletRequest);
        return created;
    }

    @Operation(summary = "修改身份源", description = "clientSecret 留空表示不修改")
    @PutMapping("/idps/{id}")
    public IdentityProvider update(@PathVariable Long id, @Valid @RequestBody IdentityProviderRequest request,
                                   Authentication authentication, HttpServletRequest servletRequest) {
        IdentityProvider updated = federatedIdentityService.update(id, request.toCommand());
        audit(authentication, "IDP_UPDATE", id, updated.getCode(), servletRequest);
        return updated;
    }

    @PutMapping("/idps/{id}/status")
    public IdentityProvider updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body,
                                         Authentication authentication, HttpServletRequest servletRequest) {
        IdentityProvider updated = federatedIdentityService.updateStatus(id, body.get("status"));
        audit(authentication, "IDP_STATUS", id, updated.getCode() + " → " + updated.getStatus(), servletRequest);
        return updated;
    }

    @Operation(summary = "删除身份源", description = "存在绑定关系时拒绝删除，改为停用更安全")
    @DeleteMapping("/idps/{id}")
    public void delete(@PathVariable Long id, Authentication authentication, HttpServletRequest servletRequest) {
        federatedIdentityService.delete(id);
        audit(authentication, "IDP_DELETE", id, null, servletRequest);
    }

    /** 用户已绑定的第三方身份（个人中心与管理台共用）。 */
    @GetMapping("/users/{userId}/identities")
    public List<UserIdentity> identities(@PathVariable Long userId) {
        return federatedIdentityService.identitiesOf(userId);
    }

    @DeleteMapping("/users/{userId}/identities/{identityId}")
    public void unbind(@PathVariable Long userId, @PathVariable Long identityId,
                       Authentication authentication, HttpServletRequest servletRequest) {
        federatedIdentityService.unbind(userId, identityId);
        audit(authentication, "IDENTITY_UNBIND", userId, String.valueOf(identityId), servletRequest);
    }

    private void audit(Authentication authentication, String action, Long targetId, String detail,
                       HttpServletRequest request) {
        auditLogService.record(authentication == null ? "system" : authentication.getName(), action,
                "IDENTITY_PROVIDER", targetId == null ? null : String.valueOf(targetId), detail,
                request.getRemoteAddr());
    }
}
