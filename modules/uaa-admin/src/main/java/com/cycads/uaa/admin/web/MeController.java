package com.cycads.uaa.admin.web;

import io.swagger.v3.oas.annotations.tags.Tag;

import com.cycads.uaa.identity.entity.Role;
import com.cycads.uaa.identity.entity.User;
import com.cycads.uaa.identity.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 当前登录管理员信息。
 */
@Tag(name = "当前用户", description = "登录管理员的身份、角色与权限")
@RestController
@RequestMapping("/admin/api/me")
public class MeController {

    private final UserService userService;

    public MeController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public MeView me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        User user = userService.findByUsername(authentication.getName()).orElse(null);
        if (user == null) {
            return null;
        }
        List<Role> roles = userService.rolesOf(user.getId());
        List<String> roleCodes = roles.stream().map(Role::getCode).toList();
        List<Long> roleIds = roles.stream().map(Role::getId).toList();
        List<String> permissions = userService.permissionCodesOf(roleIds);
        String displayName = user.getRealName() != null && !user.getRealName().isBlank()
                ? user.getRealName()
                : (user.getNickname() != null ? user.getNickname() : user.getUsername());

        return new MeView(user.getId(), user.getUsername(), displayName, user.getOrgId(),
                userService.orgPathOf(user.getOrgId()), roleCodes, permissions, user.isMustChangePassword());
    }

    public record MeView(Long userId, String username, String displayName, Long orgId, String orgPath,
                         List<String> roles, List<String> permissions, boolean mustChangePassword) {
    }
}
