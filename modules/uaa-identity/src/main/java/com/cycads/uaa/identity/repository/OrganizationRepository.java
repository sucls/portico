package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {

    List<Organization> findAllByDeletedFalseOrderBySortNoAscIdAsc();

    Optional<Organization> findByIdAndDeletedFalse(Long id);

    Optional<Organization> findByCodeAndDeletedFalse(String code);

    boolean existsByCodeAndDeletedFalse(String code);

    boolean existsByParentIdAndDeletedFalse(Long parentId);

    List<Organization> findByFullPathStartingWithAndDeletedFalse(String prefix);
}
