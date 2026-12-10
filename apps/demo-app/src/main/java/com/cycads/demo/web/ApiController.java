package com.cycads.demo.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 受保护的 API：验证 Bearer 令牌校验与基于角色的授权。
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    @GetMapping("/whoami")
    public Map<String, Object> whoami(Authentication authentication) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("subject", authentication.getName());
        result.put("authorities", authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).toList());
        if (authentication instanceof JwtAuthenticationToken jwt) {
            result.put("tokenType", "JWT");
            result.put("claims", jwt.getToken().getClaims());
        }
        return result;
    }

    /**
     * 任意已认证主体可访问，用于验证令牌真实有效。
     */
    @GetMapping("/orders")
    public Map<String, Object> orders(Authentication authentication) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("viewer", authentication.getName());
        result.put("items", List.of(
                Map.of("orderNo", "SO-2026-0001", "amount", "1280.00", "status", "已发货"),
                Map.of("orderNo", "SO-2026-0002", "amount", "460.50", "status", "待付款")));
        return result;
    }

    /**
     * 仅 ADMIN 角色可访问，用于验证 claims 到权限的映射是否生效。
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/stats")
    public Map<String, Object> adminStats(Authentication authentication) {
        return Map.of("operator", authentication.getName(),
                "orderCount", 2,
                "message", "该接口要求 ROLE_ADMIN，说明角色已从令牌正确映射");
    }
}
