package com.inptic.momo.service;

import com.inptic.momo.entity.Compte;
import com.inptic.momo.entity.Plafond;
import com.inptic.momo.entity.TypeCompte;
import com.inptic.momo.entity.TypeTransaction;
import com.inptic.momo.exception.PlafondDepasseException;
import com.inptic.momo.repository.PlafondRepository;
import com.inptic.momo.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PlafondServiceTest {

    @Mock private PlafondRepository plafondRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private AuditService auditService;
    @InjectMocks private PlafondService plafondService;

    private Compte compteClient() {
        Compte c = new Compte();
        c.setId(1L);
        c.setType(TypeCompte.CLIENT);
        return c;
    }

    private void plafondDe(String montant) {
        Plafond p = new Plafond();
        p.setMontantJournalier(new BigDecimal(montant));
        when(plafondRepository.findByTypeCompteAndTypeTransaction(TypeCompte.CLIENT, TypeTransaction.TRANSFERT))
                .thenReturn(Optional.of(p));
    }

    @Test
    void verifier_cumulPlusMontantSousLePlafond_estAccepte() {
        plafondDe("500000");
        when(transactionRepository.cumulMontant(eq(1L), eq(TypeTransaction.TRANSFERT), any(), any()))
                .thenReturn(new BigDecimal("100000"));

        assertDoesNotThrow(() -> plafondService.verifier(compteClient(), TypeTransaction.TRANSFERT, new BigDecimal("400000")));
    }

    @Test
    void verifier_plafondJournalierDepasse_leveUneException() {
        plafondDe("500000");
        when(transactionRepository.cumulMontant(eq(1L), eq(TypeTransaction.TRANSFERT), any(), any()))
                .thenReturn(new BigDecimal("450000"));

        assertThrows(PlafondDepasseException.class,
                () -> plafondService.verifier(compteClient(), TypeTransaction.TRANSFERT, new BigDecimal("100000")));
    }

    @Test
    void verifier_sansPlafondDefini_neControlePasLeCumul() {
        when(plafondRepository.findByTypeCompteAndTypeTransaction(any(), any())).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> plafondService.verifier(compteClient(), TypeTransaction.DEPOT, new BigDecimal("1")));
        verifyNoInteractions(transactionRepository);
    }
}
