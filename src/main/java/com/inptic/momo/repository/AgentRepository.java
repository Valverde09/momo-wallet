package com.inptic.momo.repository;

import com.inptic.momo.entity.Agent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AgentRepository extends JpaRepository<Agent, Long> {

    Optional<Agent> findByUtilisateurTelephone(String telephone);

    boolean existsByCodeAgent(String codeAgent);

    @Query("select a from Agent a where :q = '' or lower(a.codeAgent) like lower(concat('%', :q, '%')) "
            + "or lower(a.utilisateur.nom) like lower(concat('%', :q, '%')) "
            + "or lower(a.zone) like lower(concat('%', :q, '%'))")
    Page<Agent> rechercher(@Param("q") String q, Pageable pageable);
}
