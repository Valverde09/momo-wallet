package com.inptic.momo.service;

import com.inptic.momo.entity.Compte;
import com.inptic.momo.entity.Plafond;
import com.inptic.momo.entity.TypeTransaction;
import com.inptic.momo.exception.BusinessException;
import com.inptic.momo.exception.PlafondDepasseException;
import com.inptic.momo.exception.RessourceIntrouvableException;
import com.inptic.momo.repository.PlafondRepository;
import com.inptic.momo.repository.TransactionRepository;
import com.inptic.momo.util.Montants;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** F6 : plafonds journaliers par type de compte. Règle R3 : le plafond ne peut pas être dépassé. */
@Service
@RequiredArgsConstructor
public class PlafondService {

    private final PlafondRepository plafondRepository;
    private final TransactionRepository transactionRepository;
    private final AuditService auditService;

    /** Lève PlafondDepasseException si le cumul du jour + le montant dépasse le plafond du type de compte. */
    public void verifier(Compte compte, TypeTransaction type, BigDecimal montant) {
        Optional<Plafond> plafond = plafondRepository.findByTypeCompteAndTypeTransaction(compte.getType(), type);
        if (plafond.isEmpty()) {
            return;
        }
        BigDecimal cumul = cumulDuJour(compte, type);
        BigDecimal limite = plafond.get().getMontantJournalier();
        if (cumul.add(montant).compareTo(limite) > 0) {
            throw new PlafondDepasseException("Plafond journalier dépassé pour « " + type.getLibelle().toLowerCase()
                    + " » : plafond " + Montants.formater(limite) + ", déjà utilisé aujourd'hui "
                    + Montants.formater(cumul) + ".");
        }
    }

    /** Montant encore utilisable aujourd'hui, ou vide si aucun plafond n'est défini. */
    public Optional<BigDecimal> plafondRestant(Compte compte, TypeTransaction type) {
        return plafondRepository.findByTypeCompteAndTypeTransaction(compte.getType(), type)
                .map(p -> p.getMontantJournalier().subtract(cumulDuJour(compte, type)).max(BigDecimal.ZERO));
    }

    private BigDecimal cumulDuJour(Compte compte, TypeTransaction type) {
        LocalDate jour = LocalDate.now();
        BigDecimal cumul = transactionRepository.cumulMontant(compte.getId(), type,
                jour.atStartOfDay(), jour.plusDays(1).atStartOfDay());
        return cumul == null ? BigDecimal.ZERO : cumul;
    }

    public List<Plafond> lister() {
        return plafondRepository.findAllByOrderByTypeCompteAscTypeTransactionAsc();
    }

    public Plafond trouver(Long id) {
        return plafondRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Plafond introuvable."));
    }

    @Transactional
    public Plafond enregistrer(Plafond plafond) {
        Optional<Plafond> existant = plafondRepository
                .findByTypeCompteAndTypeTransaction(plafond.getTypeCompte(), plafond.getTypeTransaction());
        if (existant.isPresent() && !Objects.equals(existant.get().getId(), plafond.getId())) {
            throw new BusinessException("Un plafond existe déjà pour ce type de compte et cette opération : modifiez-le.");
        }
        Plafond saved = plafondRepository.save(plafond);
        auditService.enregistrer("PLAFOND_ENREGISTRE", plafond.getTypeCompte() + " / " + plafond.getTypeTransaction()
                + " : " + plafond.getMontantJournalier());
        return saved;
    }

    @Transactional
    public void supprimer(Long id) {
        Plafond plafond = trouver(id);
        plafondRepository.delete(plafond);
        auditService.enregistrer("PLAFOND_SUPPRIME", plafond.getTypeCompte() + " / " + plafond.getTypeTransaction());
    }
}
