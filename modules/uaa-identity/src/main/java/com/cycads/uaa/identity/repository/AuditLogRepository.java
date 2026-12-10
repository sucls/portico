package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("""
            select a from AuditLog a
            where (:actor = '' or lower(a.actor) like lower(concat('%', :actor, '%')))
              and (:action = '' or a.action = :action)
              and a.createdAt >= :from
              and a.createdAt <= :to
            order by a.id desc
            """)
    Page<AuditLog> search(@Param("actor") String actor,
                          @Param("action") String action,
                          @Param("from") LocalDateTime from,
                          @Param("to") LocalDateTime to,
                          Pageable pageable);
}
