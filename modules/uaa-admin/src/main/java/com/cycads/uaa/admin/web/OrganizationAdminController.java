package com.cycads.uaa.admin.web;

import io.swagger.v3.oas.annotations.tags.Tag;

import com.cycads.uaa.identity.command.OrganizationCommand;
import com.cycads.uaa.identity.entity.Organization;
import org.springframework.security.core.Authentication;
import com.cycads.uaa.identity.service.AuditLogService;
import com.cycads.uaa.identity.service.OrganizationService;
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
 * 组织管理接口。
 */
@Tag(name = "组织架构", description = "组织树维护，修改上级会重算子树物化路径")
@RestController
@RequestMapping("/admin/api/organizations")
public class OrganizationAdminController {

    private final OrganizationService organizationService;
    private final AuditLogService auditLogService;

    public OrganizationAdminController(OrganizationService organizationService, AuditLogService auditLogService) {
        this.organizationService = organizationService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public List<Organization> list() {
        return organizationService.list();
    }

    @PostMapping
    public Organization create(@Valid @RequestBody OrganizationRequest request,
                               Authentication authentication,
                               HttpServletRequest servletRequest) {
        Organization created = organizationService.create(request.toCommand());
        auditLogService.record(name(authentication), "ORG_CREATE", "ORG", String.valueOf(created.getId()),
                created.getCode(), servletRequest.getRemoteAddr());
        return created;
    }

    @PutMapping("/{id}")
    public Organization update(@PathVariable Long id, @Valid @RequestBody OrganizationRequest request,
                               Authentication authentication,
                               HttpServletRequest servletRequest) {
        Organization updated = organizationService.update(id, request.toCommand());
        auditLogService.record(name(authentication), "ORG_UPDATE", "ORG", String.valueOf(id),
                updated.getCode(), servletRequest.getRemoteAddr());
        return updated;
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id,
                       Authentication authentication,
                       HttpServletRequest servletRequest) {
        organizationService.delete(id);
        auditLogService.record(name(authentication), "ORG_DELETE", "ORG", String.valueOf(id), null,
                servletRequest.getRemoteAddr());
    }

    private static String name(Authentication authentication) {
        return authentication == null ? "system" : authentication.getName();
    }

    public record OrganizationRequest(
            Long parentId,
            @NotBlank(message = "组织编码不能为空") String code,
            @NotBlank(message = "组织名称不能为空") String name,
            Integer sortNo,
            String status,
            String remark) {

        public OrganizationCommand toCommand() {
            return new OrganizationCommand(parentId, code, name, sortNo, status, remark);
        }
    }
}
