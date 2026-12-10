package com.cycads.uaa.admin.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.cycads.uaa.admin.dto.ClientRequest;
import com.cycads.uaa.identity.entity.Client;
import com.cycads.uaa.identity.service.ClientService;
import com.cycads.uaa.identity.service.AuditLogService;
import org.springframework.security.core.Authentication;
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
import java.util.Map;

/**
 * 应用（客户端）管理接口。
 */
@Tag(name = "应用管理", description = "注册客户端、维护回调地址、密钥与访问策略")
@RestController
@RequestMapping("/admin/api/clients")
public class ClientAdminController {

    private final ClientService clientService;
    private final AuditLogService auditLogService;

    public ClientAdminController(ClientService clientService, AuditLogService auditLogService) {
        this.clientService = clientService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public List<Client> list(@RequestParam(required = false) String keyword) {
        return clientService.list(keyword);
    }

    @GetMapping("/{id}")
    public ClientDetail detail(@PathVariable Long id) {
        Client client = clientService.get(id);
        return new ClientDetail(client, clientService.accessRoleIdsOf(client), clientService.accessUserIdsOf(client));
    }

    @Operation(summary = "注册应用", description = "创建客户端并返回仅展示一次的 clientSecret；公开客户端不返回密钥")
    @PostMapping
    public ClientCreated create(@Valid @RequestBody ClientRequest request,
                                Authentication authentication,
                                HttpServletRequest servletRequest) {
        ClientService.ClientSecret result = clientService.create(request.toCommand());
        audit(authentication, "CLIENT_CREATE", String.valueOf(result.client().getId()),
                result.client().getClientId(), servletRequest);
        return new ClientCreated(result.client(), result.plainSecret());
    }

    /**
     * 创建结果：clientSecret 仅在创建时返回一次，公开客户端为 null。
     */
    public record ClientCreated(Client client, String clientSecret) {
    }

    @Operation(summary = "更新应用", description = "修改名称、回调地址、scope、令牌有效期与访问策略，立即生效")
    @PutMapping("/{id}")
    public Client update(@PathVariable Long id, @Valid @RequestBody ClientRequest request,
                         Authentication authentication,
                         HttpServletRequest servletRequest) {
        Client updated = clientService.update(id, request.toCommand());
        audit(authentication, "CLIENT_UPDATE", String.valueOf(id), updated.getClientId(), servletRequest);
        return updated;
    }

    @Operation(summary = "删除应用", description = "逻辑删除，同时清理其角色与用户授权关系")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id,
                       Authentication authentication,
                       HttpServletRequest servletRequest) {
        Client client = clientService.get(id);
        clientService.delete(id);
        audit(authentication, "CLIENT_DELETE", String.valueOf(id), client.getClientId(), servletRequest);
    }

    @Operation(summary = "重置密钥", description = "生成新密钥并以 BCrypt 存储，旧密钥立即失效")
    @PostMapping("/{id}/secret")
    public Map<String, String> rotateSecret(@PathVariable Long id,
                                            Authentication authentication,
                                            HttpServletRequest servletRequest) {
        String secret = clientService.rotateSecret(id);
        audit(authentication, "CLIENT_SECRET_ROTATE", String.valueOf(id), null, servletRequest);
        return Map.of("clientSecret", secret);
    }

    @Operation(summary = "启用或停用应用", description = "停用后该应用无法再发起授权与换取令牌")
    @PutMapping("/{id}/status")
    public void updateStatus(@PathVariable Long id, @RequestBody StatusRequest request,
                             Authentication authentication,
                             HttpServletRequest servletRequest) {
        clientService.updateStatus(id, request.status());
        audit(authentication, "CLIENT_STATUS", String.valueOf(id), request.status(), servletRequest);
    }

    private void audit(Authentication authentication, String action, String targetId, String detail,
                       HttpServletRequest request) {
        auditLogService.record(authentication == null ? "system" : authentication.getName(), action, "CLIENT",
                targetId, detail, request.getRemoteAddr());
    }

    public record ClientDetail(Client client, List<Long> accessRoleIds, List<Long> accessUserIds) {
    }

    public record StatusRequest(@NotBlank String status) {
    }
}
