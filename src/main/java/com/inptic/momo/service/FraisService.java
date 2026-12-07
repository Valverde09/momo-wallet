package com.inptic.momo.service;

import com.inptic.momo.entity.BaremeFrais;
import com.inptic.momo.entity.TypeTransaction;
import com.inptic.momo.exception.BusinessException;
import com.inptic.momo.exception.RessourceIntrouvableException;
import com.inptic.momo.repository.BaremeFraisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/** F5 : barème de frais par tranche de montant ; F8 : commission des agents. */
@Service
@RequiredArgsConstructor
public class FraisService {

    private final BaremeFraisRepository baremeRepository;
    private final AuditService auditService;

    public BigDecimal calculerFrais(TypeTransaction type, BigDecimal montant) {
        List<BaremeFrais> tranches = baremeRepository.trouverTranche(type, montant);
        if (tranches.isEmpty()) {
            throw new BusinessException("Aucune tranche du barème de frais ne couvre ce montant pour l'opération « "
                    + type.getLibelle().toLowerCase() + " ». Contactez l'administrateur.");
        }
        return tranches.get(0).getFrais();
    }

    /** Commission de l'agent = part (en %) des frais perçus. */
    public BigDecimal calculerCommission(BigDecimal frais, BigDecimal tauxCommission) {
        return frais.multiply(tauxCommission).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    public List<BaremeFrais> lister() {
        return baremeRepository.findAllByOrderByTypeTransactionAscMontantMinAsc();
    }

    public BaremeFrais trouver(Long id) {
        return baremeRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Tranche de barème introuvable."));
    }

    @Transactional
    public BaremeFrais enregistrer(BaremeFrais tranche) {
        if (tranche.getMontantMin().compareTo(tranche.getMontantMax()) > 0) {
            throw new BusinessException("Le montant minimum doit être inférieur ou égal au montant maximum.");
        }
        for (BaremeFrais existante : lister()) {
            boolean memeType = existante.getTypeTransaction() == tranche.getTypeTransaction();
            boolean autre = !Objects.equals(existante.getId(), tranche.getId());
            boolean chevauche = tranche.getMontantMin().compareTo(existante.getMontantMax()) <= 0
                    && tranche.getMontantMax().compareTo(existante.getMontantMin()) >= 0;
            if (memeType && autre && chevauche) {
                throw new BusinessException("Cette tranche chevauche une tranche existante ("
                        + existante.getMontantMin().toPlainString() + " à "
                        + existante.getMontantMax().toPlainString() + ") pour le même type d'opération.");
            }
        }
        BaremeFrais saved = baremeRepository.save(tranche);
        auditService.enregistrer("BAREME_ENREGISTRE", tranche.getTypeTransaction() + " [" + tranche.getMontantMin()
                + " - " + tranche.getMontantMax() + "] frais " + tranche.getFrais());
        return saved;
    }

    @Transactional
    public void supprimer(Long id) {
        BaremeFrais tranche = trouver(id);
        baremeRepository.delete(tranche);
        auditService.enregistrer("BAREME_SUPPRIME", tranche.getTypeTransaction() + " [" + tranche.getMontantMin()
                + " - " + tranche.getMontantMax() + "]");
    }
}
