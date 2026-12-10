package com.cycads.uaa.auth.security;

import com.cycads.uaa.auth.web.ClientIpResolver;
import com.cycads.uaa.identity.entity.Client;
import com.cycads.uaa.identity.entity.User;
import com.cycads.uaa.identity.service.ClientService;
import com.cycads.uaa.identity.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 授权端点访问控制：校验客户端状态、应用级访问策略与 IP 白名单。
 */
public class ClientAccessFilter extends OncePerRequestFilter {

    private final ClientService clientService;
    private final UserService userService;

    public ClientAccessFilter(ClientService clientService, UserService userService) {
        this.clientService = clientService;
        this.userService = userService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!"/oauth2/authorize".equals(request.getServletPath())) {
            chain.doFilter(request, response);
            return;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            chain.doFilter(request, response);
            return;
        }
        User user = userService.findByUsername(authentication.getName()).orElse(null);
        if (user == null) {
            chain.doFilter(request, response);
            return;
        }

        String clientId = request.getParameter("client_id");
        Client client = clientService.findByClientIdOrNull(clientId);
        if (client == null) {
            deny(request, response, clientId, "unknown_client");
            return;
        }
        if (!clientService.canAccess(client, user.getId())) {
            deny(request, response, clientId, "no_access");
            return;
        }
        if (!ipAllowed(client, ClientIpResolver.resolve(request))) {
            deny(request, response, clientId, "ip_denied");
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean ipAllowed(Client client, String ip) {
        String whitelist = client.getIpWhitelist();
        if (whitelist == null || whitelist.isBlank()) {
            return true;
        }
        for (String allowed : whitelist.split(",")) {
            if (allowed.trim().equals(ip)) {
                return true;
            }
        }
        return false;
    }

    private void deny(HttpServletRequest request, HttpServletResponse response, String clientId, String reason)
            throws IOException {
        StringBuilder target = new StringBuilder(request.getContextPath()).append("/access-denied?reason=").append(reason);
        if (clientId != null) {
            target.append("&client_id=").append(URLEncoder.encode(clientId, StandardCharsets.UTF_8));
        }
        response.sendRedirect(target.toString());
    }
}
