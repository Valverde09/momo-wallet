package com.inptic.momo.service;

import com.inptic.momo.entity.Agent;
import com.inptic.momo.entity.Compte;
import com.inptic.momo.entity.Transaction;
import com.inptic.momo.entity.TypeCompte;
import com.inptic.momo.entity.TypeTransaction;
import com.inptic.momo.entity.Utilisateur;
import com.inptic.momo.exception.BusinessException;
import com.inptic.momo.exception.CompteBloqueException;
import com.inptic.momo.exception.PlafondDepasseException;
import com.inptic.momo.exception.SoldeInsuffisantException;
import com.inptic.momo.repository.AgentRepository;
import com.inptic.momo.repository.CompteRepository;
import com.inptic.momo.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransactionServiceTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private CompteRepository compteRepository;
    @Mock private AgentRepository agentRepository;
    @Mock private FraisService fraisService;
    @Mock private PlafondService plafondService;
    @Mock private AuditService auditService;
    @InjectMocks private TransactionService transactionService;

    private Compte expediteur;
    private Compte beneficiaire;

    @BeforeEach
    void preparer() {
        expediteur = compte(1L, "GA0000000001", TypeCompte.CLIENT, "10000", "066000001");
        beneficiaire = compte(2L, "GA0000000002", TypeCompte.CLIENT, "0", "066000002");
        when(transactionRepository.findByCleIdempotence(any())).thenReturn(Optional.empty());
        when(compteRepository.findByUtilisateurTelephone("066000001")).thenReturn(Optional.of(expediteur));
        when(compteRepository.findByNumero("GA0000000002")).thenReturn(Optional.of(beneficiaire));
        when(compteRepository.verrouiller(any())).thenReturn(List.of(expediteur, beneficiaire));
        when(fraisService.calculerFrais(eq(TypeTransaction.TRANSFERT), any())).thenReturn(new BigDecimal("150"));
    }

    private Compte compte(Long id, String numero, TypeCompte type, String solde, String telephone) {
        Utilisateur u = new Utilisateur();
        u.setTelephone(telephone);
        Compte c = new Compte();
        c.setId(id);
        c.setNumero(numero);
        c.setType(type);
        c.setSolde(new BigDecimal(solde));
        c.setUtilisateur(u);
        return c;
    }

    private void assertSolde(String attendu, Compte compte) {
        assertEquals(0, new BigDecimal(attendu).compareTo(compte.getSolde()),
                "Solde attendu " + attendu + " mais obtenu " + compte.getSolde());
    }

    @Test
    void transferer_debiteMontantPlusFraisEtCrediteLeBeneficiaire() {
        Transaction t = transactionService.transferer("066000001", "GA0000000002", new BigDecimal("5000"), "cle-1");

        assertSolde("4850", expediteur);   // 10 000 - 5 000 - 150 de frais
        assertSolde("5000", beneficiaire);
        assertEquals(TypeTransaction.TRANSFERT, t.getType());
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void transferer_soldeInsuffisant_R2_neModifieAucunCompte() {
        assertThrows(SoldeInsuffisantException.class,
                () -> transactionService.transferer("066000001", "GA0000000002", new BigDecimal("9900"), "cle-2"));

        assertSolde("10000", expediteur);
        assertSolde("0", beneficiaire);
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void transferer_plafondDepasse_R3_estRefuse() {
        doThrow(new PlafondDepasseException("plafond"))
                .when(plafondService).verifier(any(), eq(TypeTransaction.TRANSFERT), any());

        assertThrows(PlafondDepasseException.class,
                () -> transactionService.transferer("066000001", "GA0000000002", new BigDecimal("5000"), "cle-3"));

        assertSolde("10000", expediteur);
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void transferer_compteBeneficiaireBloque_estRefuse() {
        beneficiaire.setBloque(true);

        assertThrows(CompteBloqueException.class,
                () -> transactionService.transferer("066000001", "GA0000000002", new BigDecimal("1000"), "cle-4"));

        assertSolde("10000", expediteur);
    }

    @Test
    void transferer_memeCleDejaTraitee_neRejoueJamaisLOperation() {
        Transaction existante = new Transaction();
        when(transactionRepository.findByCleIdempotence("cle-5")).thenReturn(Optional.of(existante));

        Transaction resultat = transactionService.transferer("066000001", "GA0000000002", new BigDecimal("5000"), "cle-5");

        assertSame(existante, resultat);
        assertSolde("10000", expediteur);
        verifyNoInteractions(compteRepository);
    }

    @Test
    void transferer_montantNegatifOuNul_estRefuse() {
        assertThrows(BusinessException.class,
                () -> transactionService.transferer("066000001", "GA0000000002", BigDecimal.ZERO, "cle-6"));
        assertThrows(BusinessException.class,
                () -> transactionService.transferer("066000001", "GA0000000002", new BigDecimal("-5"), "cle-7"));
    }

    @Test
    void transferer_versSoiMeme_estRefuse() {
        when(compteRepository.findByNumero("GA0000000001")).thenReturn(Optional.of(expediteur));

        assertThrows(BusinessException.class,
                () -> transactionService.transferer("066000001", "GA0000000001", new BigDecimal("100"), "cle-8"));
    }

    @Test
    void deposer_debiteLeFloatDeLAgent_creditLeClientNetDeFraisEtVerseLaCommission() {
        Compte floatAgent = compte(3L, "GA0000000003", TypeCompte.AGENT, "100000", "077000001");
        Agent agent = new Agent();
        agent.setTauxCommission(new BigDecimal("40"));
        when(agentRepository.findByUtilisateurTelephone("077000001")).thenReturn(Optional.of(agent));
        when(compteRepository.findByUtilisateurTelephone("077000001")).thenReturn(Optional.of(floatAgent));
        when(compteRepository.verrouiller(any())).thenReturn(List.of(floatAgent, beneficiaire));
        when(fraisService.calculerFrais(eq(TypeTransaction.DEPOT), any())).thenReturn(new BigDecimal("100"));
        when(fraisService.calculerCommission(any(), any())).thenReturn(new BigDecimal("40.00"));

        transactionService.deposer("077000001", "GA0000000002", new BigDecimal("10000"), "cle-9");

        assertSolde("90040", floatAgent);    // 100 000 - 10 000 + 40 de commission
        assertSolde("9900", beneficiaire);   // 10 000 - 100 de frais
    }

    @Test
    void retirer_debiteLeClientDuMontantEtDesFrais_etCrediteLAgent() {
        Compte floatAgent = compte(3L, "GA0000000003", TypeCompte.AGENT, "0", "077000001");
        Agent agent = new Agent();
        agent.setTauxCommission(new BigDecimal("40"));
        Compte client = compte(2L, "GA0000000002", TypeCompte.CLIENT, "20000", "066000002");
        when(agentRepository.findByUtilisateurTelephone("077000001")).thenReturn(Optional.of(agent));
        when(compteRepository.findByUtilisateurTelephone("077000001")).thenReturn(Optional.of(floatAgent));
        when(compteRepository.findByNumero("GA0000000002")).thenReturn(Optional.of(client));
        when(compteRepository.verrouiller(any())).thenReturn(List.of(client, floatAgent));
        when(fraisService.calculerFrais(eq(TypeTransaction.RETRAIT), any())).thenReturn(new BigDecimal("300"));
        when(fraisService.calculerCommission(any(), any())).thenReturn(new BigDecimal("120.00"));

        transactionService.retirer("077000001", "GA0000000002", new BigDecimal("5000"), "cle-10");

        assertSolde("14700", client);        // 20 000 - 5 000 - 300
        assertSolde("5120", floatAgent);     // 5 000 + 120 de commission
    }
}
