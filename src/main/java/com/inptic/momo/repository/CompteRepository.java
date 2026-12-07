package com.inptic.momo.repository;

import com.inptic.momo.entity.Compte;
import com.inptic.momo.entity.TypeCompte;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CompteRepository extends JpaRepository<Compte, Long> {

    Optional<Compte> findByNumero(String numero);

    Optional<Compte> findByUtilisateurId(Long utilisateurId);

    Optional<Compte> findByUtilisateurTelephone(String telephone);

    long countByBloqueTrue();

    long countByType(TypeCompte type);

    /**
     * Verrouille les comptes (SELECT ... FOR UPDATE) dans l'ordre croissant des identifiants :
     * évite les pertes de mise à jour et les interblocages lors des opérations concurrentes.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Compte c where c.id in :ids order by c.id")
    List<Compte> verrouiller(@Param("ids") Collection<Long> ids);

    @Query("select c from Compte c where (:type is null or c.type = :type) and (:q = '' "
            + "or lower(c.numero) like lower(concat('%', :q, '%')) "
            + "or lower(c.utilisateur.nom) like lower(concat('%', :q, '%')) "
            + "or lower(c.utilisateur.prenom) like lower(concat('%', :q, '%')) "
            + "or c.utilisateur.telephone like concat('%', :q, '%'))")
    Page<Compte> rechercher(@Param("q") String q, @Param("type") TypeCompte type, Pageable pageable);
}
