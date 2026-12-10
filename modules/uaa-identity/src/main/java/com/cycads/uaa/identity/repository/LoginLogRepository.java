package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.LoginLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface LoginLogRepository extends JpaRepository<LoginLog, Long> {

    @Query("""
            select l from LoginLog l
            where (:username = '' or lower(l.username) like lower(concat('%', :username, '%')))
              and (:success is null or l.success = :success)
              and l.createdAt >= :from
              and l.createdAt <= :to
            order by l.id desc
            """)
    Page<LoginLog> search(@Param("username") String username,
                          @Param("success") Boolean success,
                          @Param("from") LocalDateTime from,
                          @Param("to") LocalDateTime to,
                          Pageable pageable);

    long countBySuccessFalseAndCreatedAtAfter(LocalDateTime after);
}
