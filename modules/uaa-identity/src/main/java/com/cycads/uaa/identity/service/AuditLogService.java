package com.cycads.uaa.identity.service;

import com.cycads.uaa.common.api.PageResult;
import com.cycads.uaa.identity.entity.AuditLog;
import com.cycads.uaa.identity.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 管理操作审计服务。
 */
@Service
public class AuditLogService {

    /**
     * 时间范围哨兵：查询条件未指定时使用全区间，避免 PostgreSQL 无法推断空参数类型。
     */
    private static final LocalDateTime MIN_TIME = LocalDateTime.of(1970, 1, 1, 0, 0);
    private static final LocalDateTime MAX_TIME = LocalDateTime.of(9999, 12, 31, 23, 59, 59);

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String actor, String action, String targetType, String targetId, String detail, String ip) {
        AuditLog log = new AuditLog();
        log.setActor(actor == null ? "anonymous" : actor);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetail(detail);
        log.setIp(ip);
        log.setCreatedAt(LocalDateTime.now());
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public PageResult<AuditLog> search(String actor, String action, LocalDateTime from, LocalDateTime to,
                                       int page, int size) {
        int currentPage = Math.max(page, 1);
        int pageSize = Math.min(Math.max(size, 1), 200);
        Pageable pageable = PageRequest.of(currentPage - 1, pageSize);
        Page<AuditLog> result = auditLogRepository.search(
                actor == null ? "" : actor.trim(),
                action == null ? "" : action.trim(),
                from == null ? MIN_TIME : from,
                to == null ? MAX_TIME : to,
                pageable);
        return PageResult.of(result.getContent(), result.getTotalElements(), currentPage, pageSize);
    }
}
