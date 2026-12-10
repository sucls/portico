package com.cycads.uaa.auth.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 登录请求验证码校验。位于 Spring Security 过滤器链之前，校验失败直接回登录页。
 */
public class CaptchaValidationFilter extends OncePerRequestFilter {

    private final CaptchaService captchaService;
    private final CaptchaPolicy captchaPolicy;

    public CaptchaValidationFilter(CaptchaService captchaService, CaptchaPolicy captchaPolicy) {
        this.captchaService = captchaService;
        this.captchaPolicy = captchaPolicy;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!isLoginPost(request)) {
            chain.doFilter(request, response);
            return;
        }
        if (!captchaPolicy.shouldRequire()) {
            chain.doFilter(request, response);
            return;
        }
        String input = request.getParameter("captcha");
        if (!captchaService.validate(request.getSession(false), input)) {
            response.sendRedirect(request.getContextPath() + "/login?error=captcha");
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean isLoginPost(HttpServletRequest request) {
        return "POST".equalsIgnoreCase(request.getMethod())
                && "/login".equals(request.getServletPath());
    }
}
