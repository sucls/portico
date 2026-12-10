package com.cycads.uaa.admin.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.cycads.uaa.admin.dto.UserRequest;
import com.cycads.uaa.common.api.PageResult;
import com.cycads.uaa.identity.entity.Role;
import com.cycads.uaa.identity.entity.User;
import org.springframework.security.core.Authentication;
import com.cycads.uaa.identity.service.AuditLogService;
import com.cycads.uaa.identity.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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
 * 用户管理接口。
 */
@Tag(name = "用户管理", description = "统一账号的创建、状态、角色与密码策略")
@RestController
@RequestMapping("/admin/api/users")
public class UserAdminController {

    private final UserService userService;
    private final AuditLogService auditLogService;

    public UserAdminController(UserService userService, AuditLogService auditLogService) {
        this.userService = userService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public PageResult<User> list(@RequestParam(required = false) String keyword,
                                 @RequestParam(required = false) String status,
                                 @RequestParam(required = false) Long orgId,
                                 @RequestParam(defaultValue = "1") int page,
                                 @RequestParam(defaultValue = "20") int size) {
        return userService.search(keyword, status, orgId, page, size);
    }

    @GetMapping("/{id}")
    public UserDetail detail(@PathVariable Long id) {
        User user = userService.get(id);
        return new UserDetail(user, userService.rolesOf(id));
    }

    @Operation(summary = "创建用户", description = "初始密码以 BCrypt 存储，可标记为首次登录必须修改")
    @PostMapping
    public User create(@Valid @RequestBody UserRequest request,
                       Authentication authentication,
                       HttpServletRequest servletRequest) {
        User created = userService.create(request.toCommand());
        audit(authentication, "USER_CREATE", String.valueOf(created.getId()), created.getUsername(), servletRequest);
        return created;
    }

    @Operation(summary = "更新用户", description = "修改姓名、联系方式与备注；密码留空表示不变更")
    @PutMapping("/{id}")
    public User update(@PathVariable Long id, @Valid @RequestBody UserRequest request,
                       Authentication authentication,
                       HttpServletRequest servletRequest) {
        User updated = userService.update(id, request.toCommand());
        audit(authentication, "USER_UPDATE", String.valueOf(id), updated.getUsername(), servletRequest);
        return updated;
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id,
                       Authentication authentication,
                       HttpServletRequest servletRequest) {
        User user = userService.get(id);
        userService.delete(id);
        audit(authentication, "USER_DELETE", String.valueOf(id), user.getUsername(), servletRequest);
    }

    @Operation(summary = "重置密码", description = "管理员代设新密码，可使该用户下次登录强制修改")
    @PostMapping("/{id}/reset-password")
    public void resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request,
                              Authentication authentication,
                              HttpServletRequest servletRequest) {
        userService.resetPassword(id, request.password(), request.mustChange());
        audit(authentication, "USER_RESET_PASSWORD", String.valueOf(id), null, servletRequest);
    }

    @PutMapping("/{id}/status")
    public void updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request,
                             Authentication authentication,
                             HttpServletRequest servletRequest) {
        userService.updateStatus(id, request.status());
        audit(authentication, "USER_STATUS", String.valueOf(id), request.status(), servletRequest);
    }

    @Operation(summary = "解锁账号", description = "清除失败计数与锁定状态，恢复可登录")
    @PostMapping("/{id}/unlock")
    public void unlock(@PathVariable Long id,
                       Authentication authentication,
                       HttpServletRequest servletRequest) {
        userService.unlock(id);
        audit(authentication, "USER_UNLOCK", String.valueOf(id), null, servletRequest);
    }

    @Operation(summary = "分配角色", description = "覆盖式写入，传空数组表示清空该用户全部角色")
    @PutMapping("/{id}/roles")
    public void assignRoles(@PathVariable Long id, @Valid @RequestBody RoleAssignRequest request,
                            Authentication authentication,
                            HttpServletRequest servletRequest) {
        userService.assignRoles(id, request.roleIds());
        audit(authentication, "USER_ROLE_ASSIGN", String.valueOf(id), String.valueOf(request.roleIds()), servletRequest);
    }

    private void audit(Authentication authentication, String action, String targetId, String detail,
                       HttpServletRequest request) {
        auditLogService.record(authentication == null ? "system" : authentication.getName(), action, "USER",
                targetId, detail, request.getRemoteAddr());
    }

    public record UserDetail(User user, List<Role> roles) {
    }

    public record ResetPasswordRequest(@NotBlank(message = "密码不能为空") String password, boolean mustChange) {
    }

    public record StatusRequest(@NotBlank(message = "状态不能为空") String status) {
    }

    public record RoleAssignRequest(@NotEmpty(message = "至少选择一个角色") List<Long> roleIds) {
    }
}
