package com.cycads.uaa.admin.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.cycads.uaa.identity.command.RoleCommand;
import com.cycads.uaa.identity.entity.Role;
import org.springframework.security.core.Authentication;
import com.cycads.uaa.identity.service.AuditLogService;
import com.cycads.uaa.identity.service.RoleService;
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
 * 角色管理接口。
 */
@Tag(name = "角色与权限", description = "角色维护与权限码分配")
@RestController
@RequestMapping("/admin/api/roles")
public class RoleAdminController {

    private final RoleService roleService;
    private final AuditLogService auditLogService;

    public RoleAdminController(RoleService roleService, AuditLogService auditLogService) {
        this.roleService = roleService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public List<Role> list(@RequestParam(required = false) String keyword,
                           @RequestParam(required = false) Long appId) {
        return roleService.list(keyword, appId);
    }

    @Operation(summary = "创建角色", description = "角色编码全局唯一，创建后可分配权限码")
    @PostMapping
    public Role create(@Valid @RequestBody RoleRequest request,
                       Authentication authentication,
                       HttpServletRequest servletRequest) {
        Role created = roleService.create(request.toCommand());
        audit(authentication, "ROLE_CREATE", created.getId(), created.getCode(), servletRequest);
        return created;
    }

    @PutMapping("/{id}")
    public Role update(@PathVariable Long id, @Valid @RequestBody RoleRequest request,
                       Authentication authentication,
                       HttpServletRequest servletRequest) {
        Role updated = roleService.update(id, request.toCommand());
        audit(authentication, "ROLE_UPDATE", id, updated.getCode(), servletRequest);
        return updated;
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id,
                       Authentication authentication,
                       HttpServletRequest servletRequest) {
        roleService.delete(id);
        audit(authentication, "ROLE_DELETE", id, null, servletRequest);
    }

    @GetMapping("/{id}/permissions")
    public List<Long> permissions(@PathVariable Long id) {
        return roleService.permissionIdsOf(id);
    }

    @Operation(summary = "分配权限", description = "覆盖式写入角色持有的权限码")
    @PutMapping("/{id}/permissions")
    public void assignPermissions(@PathVariable Long id, @RequestBody PermissionAssignRequest request,
                                  Authentication authentication,
                                  HttpServletRequest servletRequest) {
        roleService.assignPermissions(id, request.permissionIds());
        audit(authentication, "ROLE_PERMISSION_ASSIGN", id, String.valueOf(request.permissionIds()), servletRequest);
    }

    private void audit(Authentication authentication, String action, Long id, String detail, HttpServletRequest request) {
        auditLogService.record(authentication == null ? "system" : authentication.getName(), action, "ROLE",
                String.valueOf(id), detail, request.getRemoteAddr());
    }

    public record RoleRequest(
            @NotBlank(message = "角色编码不能为空") String code,
            @NotBlank(message = "角色名称不能为空") String name,
            Long appId,
            String remark) {

        public RoleCommand toCommand() {
            return new RoleCommand(code, name, appId, remark);
        }
    }

    public record PermissionAssignRequest(List<Long> permissionIds) {
    }
}
