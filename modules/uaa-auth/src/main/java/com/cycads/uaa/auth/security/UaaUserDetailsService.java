package com.cycads.uaa.auth.security;

import com.cycads.uaa.identity.entity.Role;
import com.cycads.uaa.identity.entity.User;
import com.cycads.uaa.identity.entity.UserStatus;
import com.cycads.uaa.identity.service.UserService;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 平台用户详情服务。
 *
 * <p>返回 Spring Security 标准 User，保证会话与授权记录可被框架自带序列化机制处理；
 * 业务属性在签发令牌或调用管理接口时按需回查数据库。</p>
 */
@Service
public class UaaUserDetailsService implements UserDetailsService {

    private final UserService userService;

    public UaaUserDetailsService(UserService userService) {
        this.userService = userService;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userService.loadForAuthentication(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户名或密码错误");
        }
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            // 联邦账号没有本地密码，只能通过绑定的第三方身份登录
            throw new UsernameNotFoundException("该账号未设置密码，请使用第三方身份登录");
        }
        return toUserDetails(user, user.getPassword());
    }

    /**
     * 联邦登录用：跳过密码校验，直接构建与表单登录一致的 principal。
     *
     * <p>调用方已完成上游身份校验，这里只负责把本地账号的角色/权限装进 Authentication。</p>
     */
    public UserDetails loadForFederated(String username) throws UsernameNotFoundException {
        User user = userService.loadForAuthentication(username);
        if (user == null) {
            throw new UsernameNotFoundException("账号不存在");
        }
        return toUserDetails(user, "N/A");
    }

    private UserDetails toUserDetails(User user, String password) {
        List<Role> roles = userService.rolesOf(user.getId());
        List<String> roleCodes = roles.stream().map(Role::getCode).toList();
        List<Long> roleIds = roles.stream().map(Role::getId).toList();
        List<String> permissions = userService.permissionCodesOf(roleIds);

        List<GrantedAuthority> authorities = new ArrayList<>();
        for (String code : roleCodes) {
            authorities.add(new SimpleGrantedAuthority(code.startsWith("ROLE_") ? code : "ROLE_" + code));
        }
        for (String permission : permissions) {
            authorities.add(new SimpleGrantedAuthority(permission));
        }

        return org.springframework.security.core.userdetails.User.withUsername(user.getUsername())
                .password(password)
                .authorities(authorities)
                .accountExpired(user.getStatus() == UserStatus.EXPIRED)
                .accountLocked(user.getStatus() == UserStatus.LOCKED)
                .disabled(user.getStatus() != UserStatus.ACTIVE)
                .build();
    }
}
