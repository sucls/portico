package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.User;
import com.cycads.uaa.identity.entity.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsernameAndDeletedFalse(String username);

    Optional<User> findByIdAndDeletedFalse(Long id);

    boolean existsByUsernameAndDeletedFalse(String username);

    boolean existsByOrgIdAndDeletedFalse(Long orgId);

    long countByDeletedFalse();

    @Query("""
            select u from User u
            where u.deleted = false
              and (:keyword = '' or lower(u.username) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(u.realName, '')) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(u.nickname, '')) like lower(concat('%', :keyword, '%')))
              and (:status is null or u.status = :status)
              and (:orgId is null or u.orgId = :orgId)
            """)
    Page<User> search(@Param("keyword") String keyword,
                      @Param("status") UserStatus status,
                      @Param("orgId") Long orgId,
                      Pageable pageable);
}
