package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {

    List<RolePermission> findByRoleId(Long roleId);

    @Modifying
    @Query("delete from RolePermission rp where rp.roleId = :roleId")
    void deleteByRoleId(@Param("roleId") Long roleId);

    @Modifying
    @Query("delete from RolePermission rp where rp.permissionId = :permissionId")
    void deleteByPermissionId(@Param("permissionId") Long permissionId);

    @Query("""
            select p.code from Permission p, RolePermission rp
            where rp.permissionId = p.id and rp.roleId in :roleIds and p.deleted = false
            """)
    List<String> findPermissionCodesByRoleIds(@Param("roleIds") List<Long> roleIds);
}
