package com.inptic.momo.repository;

import com.inptic.momo.entity.Transaction;
import com.inptic.momo.entity.TypeTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByCleIdempotence(String cleIdempotence);

    Optional<Transaction> findByReference(String reference);

    long countByDateTransactionBetween(LocalDateTime debut, LocalDateTime fin);

    Page<Transaction> findByAgentId(Long agentId, Pageable pageable);

    long countByAgentId(Long agentId);

    /**
     * Cumul du jour pour un compte et un type de transaction (contrôle du plafond journalier).
     * Pour un transfert, seuls les transferts émis par le compte comptent.
     */
    @Query("select coalesce(sum(t.montant), 0) from Transaction t where t.type = :type "
            + "and t.dateTransaction >= :debut and t.dateTransaction < :fin and ("
            + "(t.type = com.inptic.momo.entity.TypeTransaction.TRANSFERT and t.compteSource.id = :cid) or "
            + "(t.type <> com.inptic.momo.entity.TypeTransaction.TRANSFERT "
            + "and (t.compteSource.id = :cid or t.compteDestination.id = :cid)))")
    BigDecimal cumulMontant(@Param("cid") Long compteId, @Param("type") TypeTransaction type,
                            @Param("debut") LocalDateTime debut, @Param("fin") LocalDateTime fin);

    @Query("select t from Transaction t where (t.compteSource.id = :cid or t.compteDestination.id = :cid) "
            + "and (:type is null or t.type = :type) "
            + "and t.dateTransaction >= :debut and t.dateTransaction < :fin")
    Page<Transaction> historique(@Param("cid") Long compteId, @Param("type") TypeTransaction type,
                                 @Param("debut") LocalDateTime debut, @Param("fin") LocalDateTime fin,
                                 Pageable pageable);

    @Query("select t from Transaction t where (t.compteSource.id = :cid or t.compteDestination.id = :cid) "
            + "and t.dateTransaction >= :debut and t.dateTransaction < :fin")
    List<Transaction> releve(@Param("cid") Long compteId, @Param("debut") LocalDateTime debut,
                             @Param("fin") LocalDateTime fin, Sort sort);

    @Query("select t from Transaction t where (:type is null or t.type = :type) and (:q = '' "
            + "or t.reference like concat('%', :q, '%') "
            + "or t.compteSource.numero like concat('%', :q, '%') "
            + "or t.compteDestination.numero like concat('%', :q, '%'))")
    Page<Transaction> rechercher(@Param("q") String q, @Param("type") TypeTransaction type, Pageable pageable);

    @Query("select coalesce(sum(t.montant), 0) from Transaction t")
    BigDecimal volumeTotal();

    @Query("select coalesce(sum(t.frais), 0) from Transaction t")
    BigDecimal fraisTotal();

    @Query("select coalesce(sum(t.commissionAgent), 0) from Transaction t where t.agent.id = :aid "
            + "and t.dateTransaction >= :debut and t.dateTransaction < :fin")
    BigDecimal commissionsAgent(@Param("aid") Long agentId, @Param("debut") LocalDateTime debut,
                                @Param("fin") LocalDateTime fin);

    @Query("select coalesce(sum(t.montant), 0) from Transaction t where t.compteSource.id = :cid "
            + "and t.type = com.inptic.momo.entity.TypeTransaction.TRANSFERT "
            + "and t.dateTransaction >= :debut and t.dateTransaction < :fin")
    BigDecimal transfertsEmis(@Param("cid") Long compteId, @Param("debut") LocalDateTime debut,
                              @Param("fin") LocalDateTime fin);
}
