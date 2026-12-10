package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.Role;
import com.cycads.uaa.identity.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {

    List<UserRole> findByUserId(Long userId);

    List<UserRole> findByRoleId(Long roleId);

    boolean existsByUserIdAndRoleId(Long userId, Long roleId);

    @Modifying
    @Query("delete from UserRole ur where ur.userId = :userId")
    void deleteByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("delete from UserRole ur where ur.roleId = :roleId")
    void deleteByRoleId(@Param("roleId") Long roleId);

    @Query("""
            select r from Role r, UserRole ur
            where ur.roleId = r.id and ur.userId = :userId and r.deleted = false
            order by r.id
            """)
    List<Role> findRolesByUserId(@Param("userId") Long userId);
}
