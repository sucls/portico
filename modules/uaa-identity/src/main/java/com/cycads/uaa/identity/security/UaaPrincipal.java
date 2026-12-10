package com.cycads.uaa.identity.security;

import com.cycads.uaa.identity.entity.User;
import com.cycads.uaa.identity.entity.UserStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 平台登录主体。角色码映射为 {@code ROLE_*} 权限，权限码原样保留。
 */
public class UaaPrincipal implements UserDetails {

    private final Long userId;
    private final String username;
    private final String password;
    private final String displayName;
    private final Long orgId;
    private final String orgPath;
    private final UserStatus status;
    private final boolean mustChangePassword;
    private final List<String> roles;
    private final List<String> permissions;

    public UaaPrincipal(Long userId, String username, String password, String displayName,
                        Long orgId, String orgPath, UserStatus status, boolean mustChangePassword,
                        List<String> roles, List<String> permissions) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.displayName = displayName;
        this.orgId = orgId;
        this.orgPath = orgPath;
        this.status = status;
        this.mustChangePassword = mustChangePassword;
        this.roles = roles == null ? List.of() : List.copyOf(roles);
        this.permissions = permissions == null ? List.of() : List.copyOf(permissions);
    }

    public static UaaPrincipal of(User user, String orgPath, List<String> roles, List<String> permissions) {
        String displayName = user.getRealName() != null && !user.getRealName().isBlank()
                ? user.getRealName()
                : (user.getNickname() != null ? user.getNickname() : user.getUsername());
        return new UaaPrincipal(user.getId(), user.getUsername(), user.getPassword(), displayName,
                user.getOrgId(), orgPath, user.getStatus(), user.isMustChangePassword(), roles, permissions);
    }

    public Long getUserId() {
        return userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Long getOrgId() {
        return orgId;
    }

    public String getOrgPath() {
        return orgPath;
    }

    public UserStatus getStatus() {
        return status;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public List<String> getRoles() {
        return roles;
    }

    public List<String> getPermissions() {
        return permissions;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> authorities = new ArrayList<>();
        for (String role : roles) {
            authorities.add(new SimpleGrantedAuthority(role.startsWith("ROLE_") ? role : "ROLE_" + role));
        }
        for (String permission : permissions) {
            authorities.add(new SimpleGrantedAuthority(permission));
        }
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return status != UserStatus.EXPIRED;
    }

    @Override
    public boolean isAccountNonLocked() {
        return status != UserStatus.LOCKED;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return status == UserStatus.ACTIVE;
    }
}
