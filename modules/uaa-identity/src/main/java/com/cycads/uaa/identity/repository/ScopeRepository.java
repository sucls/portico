package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.Scope;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ScopeRepository extends JpaRepository<Scope, Long> {

    List<Scope> findAllByDeletedFalseOrderByCodeAsc();

    Optional<Scope> findByCodeAndDeletedFalse(String code);

    boolean existsByCodeAndDeletedFalse(String code);
}
