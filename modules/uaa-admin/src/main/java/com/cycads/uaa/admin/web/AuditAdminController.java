package com.cycads.uaa.admin.web;

import io.swagger.v3.oas.annotations.tags.Tag;

import com.cycads.uaa.common.api.PageResult;
import com.cycads.uaa.identity.entity.AuditLog;
import com.cycads.uaa.identity.entity.LoginLog;
import com.cycads.uaa.identity.service.AuditLogService;
import com.cycads.uaa.identity.service.ClientService;
import com.cycads.uaa.identity.service.LoginLogService;
import com.cycads.uaa.identity.service.RoleService;
import com.cycads.uaa.identity.service.UserService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * 审计与概览接口。
 */
@Tag(name = "审计与日志", description = "登录日志、管理操作日志与平台概览")
@RestController
@RequestMapping("/admin/api")
public class AuditAdminController {

    private final LoginLogService loginLogService;
    private final AuditLogService auditLogService;
    private final UserService userService;
    private final ClientService clientService;
    private final RoleService roleService;

    public AuditAdminController(LoginLogService loginLogService,
                                AuditLogService auditLogService,
                                UserService userService,
                                ClientService clientService,
                                RoleService roleService) {
        this.loginLogService = loginLogService;
        this.auditLogService = auditLogService;
        this.userService = userService;
        this.clientService = clientService;
        this.roleService = roleService;
    }

    @GetMapping("/login-logs")
    public PageResult<LoginLog> loginLogs(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Boolean success,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return loginLogService.search(username, success, from, to, page, size);
    }

    @GetMapping("/audit-logs")
    public PageResult<AuditLog> auditLogs(
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return auditLogService.search(actor, action, from, to, page, size);
    }

    @GetMapping("/overview")
    public Overview overview() {
        return new Overview(userService.count(), clientService.count(), roleService.list(null, null).size(),
                loginLogService.countRecentFailures(24 * 60));
    }

    public record Overview(long users, long clients, long roles, long failures24h) {
    }
}
