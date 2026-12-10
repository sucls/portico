package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PermissionRepository extends JpaRepository<Permission, Long> {

    List<Permission> findAllByDeletedFalseOrderByIdAsc();

    Optional<Permission> findByIdAndDeletedFalse(Long id);

    boolean existsByAppIdIsNullAndCodeAndDeletedFalse(String code);

    boolean existsByAppIdAndCodeAndDeletedFalse(Long appId, String code);

    @Query("""
            select p from Permission p
            where p.deleted = false
              and (:keyword = '' or lower(p.code) like lower(concat('%', :keyword, '%'))
                   or lower(p.name) like lower(concat('%', :keyword, '%')))
              and (:appId is null or p.appId = :appId)
            order by p.id
            """)
    List<Permission> search(@Param("keyword") String keyword, @Param("appId") Long appId);
}
