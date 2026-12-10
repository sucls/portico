package com.cycads.uaa.server.bootstrap;

import com.cycads.uaa.auth.config.UaaProperties;
import com.cycads.uaa.identity.entity.Role;
import com.cycads.uaa.identity.entity.Scope;
import com.cycads.uaa.identity.entity.User;
import com.cycads.uaa.identity.repository.RoleRepository;
import com.cycads.uaa.identity.repository.ScopeRepository;
import com.cycads.uaa.identity.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 初始化数据：内置 Scope、内置角色、管理员账号。
 *
 * <p>幂等：已存在则跳过。通过 {@code uaa.bootstrap.enabled=false} 可关闭。</p>
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private static final Map<String, String[]> BUILTIN_SCOPES = Map.of(
            "openid", new String[]{"身份标识", "使用 OpenID Connect 登录，获取您的唯一标识"},
            "profile", new String[]{"基本资料", "获取您的姓名、昵称与头像"},
            "email", new String[]{"邮箱地址", "获取您的邮箱地址"},
            "phone", new String[]{"手机号", "获取您的手机号码"},
            "roles", new String[]{"角色信息", "在令牌中携带您的角色列表"},
            "perms", new String[]{"权限清单", "在令牌中携带您的权限码列表"},
            "offline_access", new String[]{"离线访问", "允许在您不在线时刷新访问令牌"}
    );

    private final UaaProperties properties;
    private final ScopeRepository scopeRepository;
    private final RoleRepository roleRepository;
    private final UserService userService;

    public DataInitializer(UaaProperties properties,
                           ScopeRepository scopeRepository,
                           RoleRepository roleRepository,
                           UserService userService) {
        this.properties = properties;
        this.scopeRepository = scopeRepository;
        this.roleRepository = roleRepository;
        this.userService = userService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.getBootstrap().isEnabled()) {
            log.info("已关闭初始化数据");
            return;
        }
        seedScopes();
        Role adminRole = seedRole("ADMIN", "平台管理员", "拥有平台全部管理权限");
        seedRole("USER", "普通用户", "默认角色，仅具备登录权限");
        seedAdminUser(adminRole);
    }

    private void seedScopes() {
        for (Map.Entry<String, String[]> entry : BUILTIN_SCOPES.entrySet()) {
            String code = entry.getKey();
            if (scopeRepository.findByCodeAndDeletedFalse(code).isPresent()) {
                continue;
            }
            Scope scope = new Scope();
            scope.setCode(code);
            scope.setName(entry.getValue()[0]);
            scope.setDescription(entry.getValue()[1]);
            scope.setBuiltin(true);
            scopeRepository.save(scope);
            log.info("初始化 Scope：{}", code);
        }
    }

    private Role seedRole(String code, String name, String remark) {
        return roleRepository.findByAppIdIsNullAndCodeAndDeletedFalse(code).orElseGet(() -> {
            Role role = new Role();
            role.setCode(code);
            role.setName(name);
            role.setRemark(remark);
            role.setBuiltin(true);
            Role saved = roleRepository.save(role);
            log.info("初始化角色：{}", code);
            return saved;
        });
    }

    private void seedAdminUser(Role adminRole) {
        String username = properties.getBootstrap().getAdminUsername();
        User existing = userService.findByUsername(username).orElse(null);
        if (existing != null) {
            return;
        }
        String password = properties.getBootstrap().getAdminPassword();
        User admin = userService.create(new com.cycads.uaa.identity.command.UserCommand(
                username, password, "平台管理员", "admin", null, null, null, null,
                "系统初始化账号，请首次登录后立即修改密码",
                List.of(adminRole.getId())));
        userService.resetPassword(admin.getId(), password, true);
        log.warn("已创建初始管理员 {}，初始密码来自配置项 uaa.bootstrap.admin-password，请立即修改", username);
    }
}
