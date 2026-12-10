package com.cycads.uaa.admin.web;

import io.swagger.v3.oas.annotations.tags.Tag;

import com.cycads.uaa.identity.command.PermissionCommand;
import com.cycads.uaa.identity.entity.Permission;
import org.springframework.security.core.Authentication;
import com.cycads.uaa.identity.service.AuditLogService;
import com.cycads.uaa.identity.service.PermissionService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 权限码管理接口。
 */
@Tag(name = "权限码", description = "权限码字典查询")
@RestController
@RequestMapping("/admin/api/permissions")
public class PermissionAdminController {

    private final PermissionService permissionService;
    private final AuditLogService auditLogService;

    public PermissionAdminController(PermissionService permissionService, AuditLogService auditLogService) {
        this.permissionService = permissionService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public List<Permission> list(@RequestParam(required = false) String keyword,
                                 @RequestParam(required = false) Long appId) {
        return permissionService.list(keyword, appId);
    }

    @PostMapping
    public Permission create(@Valid @RequestBody PermissionRequest request,
                             Authentication authentication,
                             HttpServletRequest servletRequest) {
        Permission created = permissionService.create(request.toCommand());
        audit(authentication, "PERMISSION_CREATE", created.getId(), created.getCode(), servletRequest);
        return created;
    }

    @PutMapping("/{id}")
    public Permission update(@PathVariable Long id, @Valid @RequestBody PermissionRequest request,
                             Authentication authentication,
                             HttpServletRequest servletRequest) {
        Permission updated = permissionService.update(id, request.toCommand());
        audit(authentication, "PERMISSION_UPDATE", id, updated.getCode(), servletRequest);
        return updated;
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id,
                       Authentication authentication,
                       HttpServletRequest servletRequest) {
        permissionService.delete(id);
        audit(authentication, "PERMISSION_DELETE", id, null, servletRequest);
    }

    private void audit(Authentication authentication, String action, Long id, String detail, HttpServletRequest request) {
        auditLogService.record(authentication == null ? "system" : authentication.getName(), action, "PERMISSION",
                String.valueOf(id), detail, request.getRemoteAddr());
    }

    public record PermissionRequest(
            @NotBlank(message = "权限编码不能为空") String code,
            @NotBlank(message = "权限名称不能为空") String name,
            Long appId,
            String type,
            String remark) {

        public PermissionCommand toCommand() {
            return new PermissionCommand(code, name, appId, type, remark);
        }
    }
}
