package com.cycads.uaa.auth.security;

import com.cycads.uaa.auth.config.UaaProperties;
import com.cycads.uaa.identity.service.LoginLogService;
import org.springframework.stereotype.Component;

/**
 * 验证码触发策略。
 *
 * <p>AFTER_FAILURES 模式下，在统计窗口内失败次数达到阈值后，平台级启用验证码，
 * 属于"攻击期间自动加固"策略，无需运维介入。</p>
 */
@Component
public class CaptchaPolicy {

    private static final int WINDOW_MINUTES = 10;

    private final UaaProperties properties;
    private final LoginLogService loginLogService;

    public CaptchaPolicy(UaaProperties properties, LoginLogService loginLogService) {
        this.properties = properties;
        this.loginLogService = loginLogService;
    }

    public boolean shouldRequire() {
        String mode = properties.getCaptcha().getMode();
        if (mode == null) {
            return false;
        }
        return switch (mode.toUpperCase()) {
            case "ALWAYS" -> true;
            case "AFTER_FAILURES" -> loginLogService.countRecentFailures(WINDOW_MINUTES)
                    >= properties.getCaptcha().getFailureThreshold();
            default -> false;
        };
    }
}
