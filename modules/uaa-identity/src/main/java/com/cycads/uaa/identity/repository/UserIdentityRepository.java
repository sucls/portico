package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.UserIdentity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserIdentityRepository extends JpaRepository<UserIdentity, Long> {

    Optional<UserIdentity> findByIdpCodeAndExternalId(String idpCode, String externalId);

    List<UserIdentity> findByUserIdOrderByIdAsc(Long userId);

    Optional<UserIdentity> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndIdpCode(Long userId, String idpCode);

    long countByUserId(Long userId);

    long countByIdpCode(String idpCode);
}
