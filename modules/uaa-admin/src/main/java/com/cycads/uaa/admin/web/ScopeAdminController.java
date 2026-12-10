package com.cycads.uaa.admin.web;

import io.swagger.v3.oas.annotations.tags.Tag;

import com.cycads.uaa.identity.entity.Scope;
import org.springframework.security.core.Authentication;
import com.cycads.uaa.identity.service.AuditLogService;
import com.cycads.uaa.identity.service.ScopeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 授权范围目录管理接口。
 */
@Tag(name = "授权范围", description = "OAuth2 scope 字典查询")
@RestController
@RequestMapping("/admin/api/scopes")
public class ScopeAdminController {

    private final ScopeService scopeService;
    private final AuditLogService auditLogService;

    public ScopeAdminController(ScopeService scopeService, AuditLogService auditLogService) {
        this.scopeService = scopeService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public List<Scope> list() {
        return scopeService.list();
    }

    @PostMapping
    public Scope create(@Valid @RequestBody ScopeRequest request,
                        Authentication authentication,
                        HttpServletRequest servletRequest) {
        Scope created = scopeService.create(request.code(), request.name(), request.description());
        auditLogService.record(name(authentication), "SCOPE_CREATE", "SCOPE", String.valueOf(created.getId()),
                created.getCode(), servletRequest.getRemoteAddr());
        return created;
    }

    @PutMapping("/{id}")
    public Scope update(@PathVariable Long id, @Valid @RequestBody ScopeRequest request,
                        Authentication authentication,
                        HttpServletRequest servletRequest) {
        Scope updated = scopeService.update(id, request.name(), request.description());
        auditLogService.record(name(authentication), "SCOPE_UPDATE", "SCOPE", String.valueOf(id),
                updated.getCode(), servletRequest.getRemoteAddr());
        return updated;
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id,
                       Authentication authentication,
                       HttpServletRequest servletRequest) {
        scopeService.delete(id);
        auditLogService.record(name(authentication), "SCOPE_DELETE", "SCOPE", String.valueOf(id), null,
                servletRequest.getRemoteAddr());
    }

    private static String name(Authentication authentication) {
        return authentication == null ? "system" : authentication.getName();
    }

    public record ScopeRequest(
            @NotBlank(message = "Scope 编码不能为空") String code,
            @NotBlank(message = "Scope 名称不能为空") String name,
            String description) {
    }
}
