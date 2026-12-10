package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.JwkKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface JwkKeyRepository extends JpaRepository<JwkKey, Long> {

    List<JwkKey> findAllByStatusOrderByIdDesc(JwkKey.JwkStatus status);

    List<JwkKey> findAllByStatusInOrderByIdDesc(List<JwkKey.JwkStatus> statuses);

    Optional<JwkKey> findByKid(String kid);

    /** 可用于签发与验签的密钥：ACTIVE 或 RETIRED 但尚未过期 */
    @Query("""
            select k from JwkKey k
            where k.status in :statuses
              and (k.expireAt is null or k.expireAt > :now)
            order by k.createTime desc
            """)
    List<JwkKey> findUsable(@Param("statuses") List<JwkKey.JwkStatus> statuses,
                            @Param("now") LocalDateTime now);
}
