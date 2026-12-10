package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.ClientUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ClientUserRepository extends JpaRepository<ClientUser, Long> {

    List<ClientUser> findByClientId(Long clientId);

    boolean existsByClientIdAndUserId(Long clientId, Long userId);

    @Modifying
    @Query("delete from ClientUser cu where cu.clientId = :clientId")
    void deleteByClientId(@Param("clientId") Long clientId);
}
