package com.cycads.uaa.identity.repository;

import com.cycads.uaa.identity.entity.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findByClientIdAndDeletedFalse(String clientId);

    Optional<Client> findByIdAndDeletedFalse(Long id);

    boolean existsByClientIdAndDeletedFalse(String clientId);

    List<Client> findAllByDeletedFalseOrderByIdDesc();

    long countByDeletedFalse();

    long countByDeletedFalseAndStatus(com.cycads.uaa.identity.entity.ClientStatus status);

    @Query("""
            select c from Client c
            where c.deleted = false
              and (:keyword = '' or lower(c.clientId) like lower(concat('%', :keyword, '%'))
                   or lower(c.clientName) like lower(concat('%', :keyword, '%')))
            order by c.id desc
            """)
    List<Client> search(@Param("keyword") String keyword);
}
