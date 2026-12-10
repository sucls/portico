package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.IdentityProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IdentityProviderRepository extends JpaRepository<IdentityProvider, Long> {

    List<IdentityProvider> findByDeletedFalseOrderBySortNoAscIdAsc();

    List<IdentityProvider> findByStatusAndDeletedFalseOrderBySortNoAscIdAsc(String status);

    Optional<IdentityProvider> findByCodeAndDeletedFalse(String code);

    Optional<IdentityProvider> findByIdAndDeletedFalse(Long id);

    boolean existsByCodeAndDeletedFalse(String code);
}
