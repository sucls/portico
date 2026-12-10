package com.cycads.uaa.identity.service;

import com.cycads.uaa.common.api.PageResult;
import com.cycads.uaa.identity.entity.LoginLog;
import com.cycads.uaa.identity.repository.LoginLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 登录日志服务。写入使用独立事务，避免认证失败时回滚审计记录。
 */
@Service
public class LoginLogService {

    /**
     * 时间范围哨兵：查询条件未指定时使用全区间，避免 PostgreSQL 无法推断空参数类型。
     */
    private static final LocalDateTime MIN_TIME = LocalDateTime.of(1970, 1, 1, 0, 0);
    private static final LocalDateTime MAX_TIME = LocalDateTime.of(9999, 12, 31, 23, 59, 59);

    private final LoginLogRepository loginLogRepository;

    public LoginLogService(LoginLogRepository loginLogRepository) {
        this.loginLogRepository = loginLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long userId, String username, String clientId, boolean success,
                       String failureReason, String ip, String userAgent) {
        record(userId, username, clientId, success, failureReason, ip, userAgent, "pwd");
    }

    /**
     * 记录登录日志并标注认证来源。
     *
     * @param authProvider {@code pwd} 表示本地密码，其余为身份源 code（google / github …）
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long userId, String username, String clientId, boolean success,
                       String failureReason, String ip, String userAgent, String authProvider) {
        LoginLog log = new LoginLog();
        log.setUserId(userId);
        log.setUsername(username);
        log.setClientId(clientId);
        log.setSuccess(success);
        log.setFailureReason(failureReason);
        log.setIp(ip);
        log.setUserAgent(truncate(userAgent, 512));
        log.setAuthProvider(authProvider == null ? "pwd" : authProvider);
        log.setCreatedAt(LocalDateTime.now());
        loginLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public PageResult<LoginLog> search(String username, Boolean success, LocalDateTime from, LocalDateTime to,
                                       int page, int size) {
        int currentPage = Math.max(page, 1);
        int pageSize = Math.min(Math.max(size, 1), 200);
        Pageable pageable = PageRequest.of(currentPage - 1, pageSize);
        Page<LoginLog> result = loginLogRepository.search(
                username == null ? "" : username.trim(), success,
                from == null ? MIN_TIME : from,
                to == null ? MAX_TIME : to,
                pageable);
        return PageResult.of(result.getContent(), result.getTotalElements(), currentPage, pageSize);
    }

    @Transactional(readOnly = true)
    public long countRecentFailures(int minutes) {
        return loginLogRepository.countBySuccessFalseAndCreatedAtAfter(LocalDateTime.now().minusMinutes(minutes));
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() > max ? value.substring(0, max) : value;
    }
}
