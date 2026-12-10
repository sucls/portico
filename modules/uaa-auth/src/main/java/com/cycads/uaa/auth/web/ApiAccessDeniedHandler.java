package com.cycads.uaa.auth.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;

/**
 * 管理 API 的 403 响应。
 */
public class ApiAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.valueOf("application/json;charset=UTF-8").toString());
        response.getWriter().write("{\"code\":40300,\"message\":\"无权访问该资源\",\"data\":null,\"timestamp\":"
                + System.currentTimeMillis() + "}");
    }
}
