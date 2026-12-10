package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    List<Role> findAllByDeletedFalseOrderByIdAsc();

    Optional<Role> findByIdAndDeletedFalse(Long id);

    Optional<Role> findByAppIdIsNullAndCodeAndDeletedFalse(String code);

    Optional<Role> findByAppIdAndCodeAndDeletedFalse(Long appId, String code);

    boolean existsByAppIdIsNullAndCodeAndDeletedFalse(String code);

    boolean existsByAppIdAndCodeAndDeletedFalse(Long appId, String code);

    @Query("""
            select r from Role r
            where r.deleted = false
              and (:keyword = '' or lower(r.code) like lower(concat('%', :keyword, '%'))
                   or lower(r.name) like lower(concat('%', :keyword, '%')))
              and (:appId is null or r.appId = :appId)
            order by r.id
            """)
    List<Role> search(@Param("keyword") String keyword, @Param("appId") Long appId);
}
