package com.inptic.momo.repository;

import com.inptic.momo.entity.Plafond;
import com.inptic.momo.entity.TypeCompte;
import com.inptic.momo.entity.TypeTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlafondRepository extends JpaRepository<Plafond, Long> {

    Optional<Plafond> findByTypeCompteAndTypeTransaction(TypeCompte typeCompte, TypeTransaction typeTransaction);

    List<Plafond> findAllByOrderByTypeCompteAscTypeTransactionAsc();
}
