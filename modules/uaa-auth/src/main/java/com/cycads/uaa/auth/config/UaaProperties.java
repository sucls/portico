package com.cycads.uaa.auth.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * 平台级配置，对应 {@code uaa.*}。
 *
 * <p>这些参数决定认证中心对外的身份、登录页外观与安全策略，多数在启动时读取，
 * 修改后需重启生效。{@code issuer} 与 {@code jwkSecret} 属于不可随意变更项：
 * 前者进入每个令牌的 {@code iss}，后者用于解密库中私钥，改动会导致存量令牌失效。</p>
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "uaa")
public class UaaProperties {

    /**
     * 对外访问的基础地址，同时作为 JWT 的 {@code iss} 与 OIDC issuer。
     *
     * <p>必须是最终用户浏览器可达的地址；一旦变更，已签发令牌的 issuer 校验会全部失败。</p>
     */
    private String issuer = "http://localhost:9000";

    /** 登录页与控制台标题，仅影响展示。 */
    private String title = "统一认证中心";

    /** 品牌图标地址；为空时使用内置的字母标识。 */
    private String logoUrl;

    /** 主色调，用于登录页按钮、链接与选中态。 */
    private String themeColor = "#2563eb";

    /**
     * 签名私钥的加密口令。
     *
     * <p>私钥以 AES-GCM 加密后入库，解密依赖该口令。为空时使用内置的开发口令，
     * 仅适合本地环境；生产必须通过环境变量注入且长期固定，否则历史私钥无法解密。</p>
     */
    private String jwkSecret;

    /** 旧签名密钥的保留时长（分钟），需覆盖最长令牌有效期，避免轮换后旧令牌无法验签。 */
    private int keyRetentionMinutes = 10080;

    /** 连续登录失败达到该次数后锁定账号。 */
    private int maxLoginAttempts = 5;

    /** 账号自动解锁等待时长（分钟）。 */
    private int lockMinutes = 15;

    /** 是否启用前端 RSA 加密传输密码；启用后浏览器用公钥加密，服务端解密后再比对。 */
    private boolean encryptPassword = false;

    /** 登录页底部文案。 */
    private String footerText = "统一身份认证平台";

    /** 管理控制台入口路径，登录成功后的默认落点之一。 */
    private String consolePath = "/admin/";

    /** 验证码策略。 */
    private Captcha captcha = new Captcha();

    /** 首次启动时的初始化数据。 */
    private Bootstrap bootstrap = new Bootstrap();

    /**
     * 验证码配置。
     */
    @Getter
    @Setter
    public static class Captcha {

        /** 触发模式：OFF 始终不启用，ALWAYS 每次登录都要求，AFTER_FAILURES 连续失败后才出现。 */
        private String mode = "AFTER_FAILURES";

        /** AFTER_FAILURES 模式下的失败阈值，达到后开始要求验证码。 */
        private int failureThreshold = 3;

        /** 验证码字符数。 */
        private int length = 4;

        /** 验证码有效期（秒），过期需重新获取。 */
        private int expireSeconds = 120;
    }

    /**
     * 初始化数据配置。
     *
     * <p>仅在数据库中不存在该管理员时创建，重复启动不会覆盖已有密码。</p>
     */
    @Getter
    @Setter
    public static class Bootstrap {

        /** 初始管理员用户名。 */
        private String adminUsername = "admin";

        /** 初始管理员密码，首次启动后应尽快修改。 */
        private String adminPassword = "Admin@12345";

        /** 是否在启动时写入演示数据（管理员、角色、Scope 字典）。关闭后需手工初始化。 */
        private boolean enabled = true;

        /** 初始化写入的授权范围字典，接入方注册应用时从中选择。 */
        private List<String> scopes = List.of("openid", "profile", "email", "phone", "roles", "perms", "offline_access");
    }
}
