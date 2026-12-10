package com.cycads.uaa.auth.web;

import com.cycads.uaa.identity.entity.User;
import com.cycads.uaa.identity.service.LoginLogService;
import com.cycads.uaa.identity.service.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 登录成功：刷新登录痕迹、写审计日志、优先跳转显式指定的 redirect。
 */
@Component
public class UaaLoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final UserService userService;
    private final LoginLogService loginLogService;

    public UaaLoginSuccessHandler(UserService userService, LoginLogService loginLogService) {
        this.userService = userService;
        this.loginLogService = loginLogService;
        setDefaultTargetUrl("/admin/");
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        String ip = ClientIpResolver.resolve(request);
        String username = authentication.getName();
        User user = userService.findByUsername(username).orElse(null);

        if (user != null) {
            userService.markLoginSuccess(user.getId(), ip);
        }
        loginLogService.record(user == null ? null : user.getId(), username,
                request.getParameter("client_id"), true, null, ip, request.getHeader("User-Agent"));

        String redirect = request.getParameter("redirect");
        if (isSafeRedirect(redirect)) {
            clearAuthenticationAttributes(request);
            getRedirectStrategy().sendRedirect(request, response, redirect);
            return;
        }
        super.onAuthenticationSuccess(request, response, authentication);
    }

    private boolean isSafeRedirect(String target) {
        return target != null && target.startsWith("/") && !target.startsWith("//") && !target.contains("\\");
    }
}
