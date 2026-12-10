package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.ClientRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ClientRoleRepository extends JpaRepository<ClientRole, Long> {

    List<ClientRole> findByClientId(Long clientId);

    boolean existsByClientIdAndRoleId(Long clientId, Long roleId);

    @Modifying
    @Query("delete from ClientRole cr where cr.clientId = :clientId")
    void deleteByClientId(@Param("clientId") Long clientId);

    @Modifying
    @Query("delete from ClientRole cr where cr.roleId = :roleId")
    void deleteByRoleId(@Param("roleId") Long roleId);
}
