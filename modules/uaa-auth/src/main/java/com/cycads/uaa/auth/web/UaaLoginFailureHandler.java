package com.cycads.uaa.auth.web;

import com.cycads.uaa.auth.config.UaaProperties;
import com.cycads.uaa.identity.entity.User;
import com.cycads.uaa.identity.service.LoginLogService;
import com.cycads.uaa.identity.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 登录失败：累计失败次数、按阈值锁定账号并记录审计日志。
 */
@Component
public class UaaLoginFailureHandler implements AuthenticationFailureHandler {

    private final UserService userService;
    private final LoginLogService loginLogService;
    private final UaaProperties properties;

    public UaaLoginFailureHandler(UserService userService, LoginLogService loginLogService, UaaProperties properties) {
        this.userService = userService;
        this.loginLogService = loginLogService;
        this.properties = properties;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String username = request.getParameter("username");
        String ip = ClientIpResolver.resolve(request);
        User user = userService.findByUsername(username).orElse(null);

        boolean locked = false;
        if (user != null && exception instanceof org.springframework.security.authentication.BadCredentialsException) {
            locked = userService.registerLoginFailure(user.getId(),
                    properties.getMaxLoginAttempts(), properties.getLockMinutes());
        }
        if (user != null && user.getStatus() == com.cycads.uaa.identity.entity.UserStatus.LOCKED) {
            locked = true;
        }

        loginLogService.record(user == null ? null : user.getId(), username, request.getParameter("client_id"),
                false, exception.getMessage(), ip, request.getHeader("User-Agent"));

        String reason = locked ? "locked" : "bad";
        StringBuilder target = new StringBuilder(request.getContextPath())
                .append("/login?error=").append(reason);
        if (username != null && !username.isBlank()) {
            target.append("&username=").append(URLEncoder.encode(username, StandardCharsets.UTF_8));
        }
        response.sendRedirect(target.toString());
    }
}
