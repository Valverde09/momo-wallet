package com.inptic.momo.service;

import com.inptic.momo.entity.BaremeFrais;
import com.inptic.momo.entity.TypeTransaction;
import com.inptic.momo.exception.BusinessException;
import com.inptic.momo.repository.BaremeFraisRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FraisServiceTest {

    @Mock private BaremeFraisRepository baremeRepository;
    @Mock private AuditService auditService;
    @InjectMocks private FraisService fraisService;

    private BaremeFrais tranche(Long id, TypeTransaction type, String min, String max, String frais) {
        BaremeFrais b = new BaremeFrais();
        b.setId(id);
        b.setTypeTransaction(type);
        b.setMontantMin(new BigDecimal(min));
        b.setMontantMax(new BigDecimal(max));
        b.setFrais(new BigDecimal(frais));
        return b;
    }

    @Test
    void calculerFrais_retourneLesFraisDeLaTrancheCorrespondante() {
        when(baremeRepository.trouverTranche(TypeTransaction.RETRAIT, new BigDecimal("10000")))
                .thenReturn(List.of(tranche(1L, TypeTransaction.RETRAIT, "5001", "25000", "300")));

        BigDecimal frais = fraisService.calculerFrais(TypeTransaction.RETRAIT, new BigDecimal("10000"));

        assertEquals(0, new BigDecimal("300").compareTo(frais));
    }

    @Test
    void calculerFrais_sansTranche_refuseLOperation() {
        when(baremeRepository.trouverTranche(any(), any())).thenReturn(List.of());

        assertThrows(BusinessException.class,
                () -> fraisService.calculerFrais(TypeTransaction.TRANSFERT, new BigDecimal("999999999")));
    }

    @Test
    void calculerCommission_appliqueLePourcentageAuxFrais() {
        BigDecimal commission = fraisService.calculerCommission(new BigDecimal("300"), new BigDecimal("40"));

        assertEquals(0, new BigDecimal("120.00").compareTo(commission));
    }

    @Test
    void enregistrer_trancheChevauchante_estRefusee() {
        when(baremeRepository.findAllByOrderByTypeTransactionAscMontantMinAsc())
                .thenReturn(List.of(tranche(1L, TypeTransaction.DEPOT, "0", "5000", "0")));
        BaremeFrais nouvelle = tranche(null, TypeTransaction.DEPOT, "4000", "8000", "50");

        assertThrows(BusinessException.class, () -> fraisService.enregistrer(nouvelle));
        verify(baremeRepository, never()).save(any());
    }

    @Test
    void enregistrer_minSuperieurAuMax_estRefuse() {
        BaremeFrais incoherente = tranche(null, TypeTransaction.DEPOT, "9000", "1000", "50");

        assertThrows(BusinessException.class, () -> fraisService.enregistrer(incoherente));
    }
}
