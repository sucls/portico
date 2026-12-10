package com.cycads.uaa.auth.web.admin;

import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.security.core.Authentication;
import com.cycads.uaa.identity.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 在线会话管理：按用户名查询并强制下线。
 */
@Tag(name = "在线会话", description = "按用户名检索 Redis 会话并强制下线")
@RestController
@RequestMapping("/admin/api/sessions")
public class SessionAdminController {

    private final FindByIndexNameSessionRepository<? extends Session> sessionRepository;
    private final AuditLogService auditLogService;

    public SessionAdminController(FindByIndexNameSessionRepository<? extends Session> sessionRepository,
                                  AuditLogService auditLogService) {
        this.sessionRepository = sessionRepository;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public List<SessionView> list(@RequestParam String username) {
        Map<String, ? extends Session> sessions = sessionRepository.findByPrincipalName(username);
        List<SessionView> views = new ArrayList<>();
        for (Session session : sessions.values()) {
            views.add(new SessionView(session.getId(),
                    session.getAttribute("SPRING_SECURITY_CONTEXT") != null ? "已认证" : "匿名",
                    session.getCreationTime(),
                    session.getLastAccessedTime(),
                    session.getMaxInactiveInterval().getSeconds()));
        }
        return views;
    }

    @DeleteMapping("/{sessionId}")
    public void invalidate(@PathVariable String sessionId,
                           Authentication authentication,
                           HttpServletRequest request) {
        sessionRepository.deleteById(sessionId);
        auditLogService.record(authentication == null ? "system" : authentication.getName(), "SESSION_KILL",
                "SESSION", sessionId, null, request.getRemoteAddr());
    }

    public record SessionView(String sessionId, String state, Instant creationTime,
                              Instant lastAccessedTime, long maxInactiveSeconds) {
    }
}
