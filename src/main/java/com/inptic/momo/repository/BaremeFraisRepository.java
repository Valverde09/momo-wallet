package com.inptic.momo.repository;

import com.inptic.momo.entity.BaremeFrais;
import com.inptic.momo.entity.TypeTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface BaremeFraisRepository extends JpaRepository<BaremeFrais, Long> {

    @Query("select b from BaremeFrais b where b.typeTransaction = :type "
            + "and :montant >= b.montantMin and :montant <= b.montantMax order by b.montantMin")
    List<BaremeFrais> trouverTranche(@Param("type") TypeTransaction type, @Param("montant") BigDecimal montant);

    List<BaremeFrais> findAllByOrderByTypeTransactionAscMontantMinAsc();
}
