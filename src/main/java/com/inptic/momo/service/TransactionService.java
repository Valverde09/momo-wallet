package com.inptic.momo.service;

import com.inptic.momo.entity.Agent;
import com.inptic.momo.entity.Compte;
import com.inptic.momo.entity.Transaction;
import com.inptic.momo.entity.TypeCompte;
import com.inptic.momo.entity.TypeTransaction;
import com.inptic.momo.exception.BusinessException;
import com.inptic.momo.exception.CompteBloqueException;
import com.inptic.momo.exception.RessourceIntrouvableException;
import com.inptic.momo.exception.SoldeInsuffisantException;
import com.inptic.momo.repository.AgentRepository;
import com.inptic.momo.repository.CompteRepository;
import com.inptic.momo.repository.TransactionRepository;
import com.inptic.momo.util.Montants;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Cœur du portefeuille : dépôt, retrait, transfert, approvisionnement des agents.
 *
 * R1 : chaque opération est atomique (@Transactional) : tout est enregistré ou rien.
 * R2 : le solde ne peut jamais être négatif (SoldeInsuffisantException).
 * R3 : le plafond journalier ne peut pas être dépassé (PlafondService).
 * E2 : une même clé d'idempotence ne produit qu'une seule transaction.
 */
@Service
@RequiredArgsConstructor
public class TransactionService {

    private static final LocalDateTime DEBUT_DES_TEMPS = LocalDate.of(2000, 1, 1).atStartOfDay();
    private static final LocalDateTime FIN_DES_TEMPS = LocalDate.of(2100, 1, 1).atStartOfDay();

    private final TransactionRepository transactionRepository;
    private final CompteRepository compteRepository;
    private final AgentRepository agentRepository;
    private final FraisService fraisService;
    private final PlafondService plafondService;
    private final AuditService auditService;

    /** Transfert entre deux comptes clients. */
    @Transactional
    public Transaction transferer(String telephoneExpediteur, String numeroBeneficiaire,
                                  BigDecimal montant, String cle) {
        Optional<Transaction> dejaTraitee = transactionRepository.findByCleIdempotence(cle);
        if (dejaTraitee.isPresent()) {
            return dejaTraitee.get();
        }
        BigDecimal somme = normaliser(montant);
        Compte expediteurRef = compteRepository.findByUtilisateurTelephone(telephoneExpediteur)
                .orElseThrow(() -> new RessourceIntrouvableException("Compte expéditeur introuvable."));
        Compte beneficiaireRef = compteRepository.findByNumero(numeroBeneficiaire == null ? "" : numeroBeneficiaire.trim())
                .orElseThrow(() -> new BusinessException("Le compte bénéficiaire " + numeroBeneficiaire + " n'existe pas."));
        if (expediteurRef.getId().equals(beneficiaireRef.getId())) {
            throw new BusinessException("Vous ne pouvez pas vous envoyer de l'argent à vous-même.");
        }
        exigerType(beneficiaireRef, TypeCompte.CLIENT, "Le bénéficiaire d'un transfert doit être un compte client.");

        Map<Long, Compte> verrous = verrouiller(expediteurRef, beneficiaireRef);
        Compte expediteur = verrous.get(expediteurRef.getId());
        Compte beneficiaire = verrous.get(beneficiaireRef.getId());
        verifierNonBloque(expediteur, "Votre compte est bloqué : opération refusée.");
        verifierNonBloque(beneficiaire, "Le compte du bénéficiaire est bloqué : opération refusée.");

        BigDecimal frais = fraisService.calculerFrais(TypeTransaction.TRANSFERT, somme);
        plafondService.verifier(expediteur, TypeTransaction.TRANSFERT, somme);
        debiter(expediteur, somme.add(frais));
        crediter(beneficiaire, somme);

        return enregistrer(TypeTransaction.TRANSFERT, somme, frais, BigDecimal.ZERO,
                expediteur, beneficiaire, null, cle);
    }

    /** Dépôt chez un agent : l'agent encaisse les espèces et crédite le compte du client. */
    @Transactional
    public Transaction deposer(String telephoneAgent, String numeroClient, BigDecimal montant, String cle) {
        Optional<Transaction> dejaTraitee = transactionRepository.findByCleIdempotence(cle);
        if (dejaTraitee.isPresent()) {
            return dejaTraitee.get();
        }
        BigDecimal somme = normaliser(montant);
        Agent agent = trouverAgent(telephoneAgent);
        Compte agentRef = compteAgent(telephoneAgent);
        Compte clientRef = compteClient(numeroClient);

        Map<Long, Compte> verrous = verrouiller(agentRef, clientRef);
        Compte compteAgent = verrous.get(agentRef.getId());
        Compte client = verrous.get(clientRef.getId());
        verifierNonBloque(compteAgent, "Votre compte agent est bloqué : opération refusée.");
        verifierNonBloque(client, "Le compte du client est bloqué : opération refusée.");

        BigDecimal frais = fraisService.calculerFrais(TypeTransaction.DEPOT, somme);
        if (frais.compareTo(somme) >= 0) {
            throw new BusinessException("Le montant doit être supérieur aux frais de dépôt ("
                    + Montants.formater(frais) + ").");
        }
        BigDecimal commission = fraisService.calculerCommission(frais, agent.getTauxCommission());
        plafondService.verifier(client, TypeTransaction.DEPOT, somme);
        plafondService.verifier(compteAgent, TypeTransaction.DEPOT, somme);

        debiter(compteAgent, somme);                    // le float de l'agent diminue du montant encaissé
        crediter(client, somme.subtract(frais));        // le client reçoit le montant moins les frais
        crediter(compteAgent, commission);              // l'agent touche sa commission

        return enregistrer(TypeTransaction.DEPOT, somme, frais, commission, compteAgent, client, agent, cle);
    }

    /** Retrait chez un agent : le compte du client est débité, l'agent remet les espèces. */
    @Transactional
    public Transaction retirer(String telephoneAgent, String numeroClient, BigDecimal montant, String cle) {
        Optional<Transaction> dejaTraitee = transactionRepository.findByCleIdempotence(cle);
        if (dejaTraitee.isPresent()) {
            return dejaTraitee.get();
        }
        BigDecimal somme = normaliser(montant);
        Agent agent = trouverAgent(telephoneAgent);
        Compte agentRef = compteAgent(telephoneAgent);
        Compte clientRef = compteClient(numeroClient);

        Map<Long, Compte> verrous = verrouiller(agentRef, clientRef);
        Compte compteAgent = verrous.get(agentRef.getId());
        Compte client = verrous.get(clientRef.getId());
        verifierNonBloque(compteAgent, "Votre compte agent est bloqué : opération refusée.");
        verifierNonBloque(client, "Le compte du client est bloqué : opération refusée.");

        BigDecimal frais = fraisService.calculerFrais(TypeTransaction.RETRAIT, somme);
        BigDecimal commission = fraisService.calculerCommission(frais, agent.getTauxCommission());
        plafondService.verifier(client, TypeTransaction.RETRAIT, somme);
        plafondService.verifier(compteAgent, TypeTransaction.RETRAIT, somme);

        debiter(client, somme.add(frais));              // montant retiré + frais
        crediter(compteAgent, somme.add(commission));   // le float de l'agent récupère les espèces versées + commission

        return enregistrer(TypeTransaction.RETRAIT, somme, frais, commission, client, compteAgent, agent, cle);
    }

    /** L'administrateur approvisionne le float d'un agent depuis le compte système. */
    @Transactional
    public Transaction approvisionnerAgent(String telephoneAdmin, String numeroCompteAgent,
                                           BigDecimal montant, String cle) {
        Optional<Transaction> dejaTraitee = transactionRepository.findByCleIdempotence(cle);
        if (dejaTraitee.isPresent()) {
            return dejaTraitee.get();
        }
        BigDecimal somme = normaliser(montant);
        Compte systemeRef = compteRepository.findByUtilisateurTelephone(telephoneAdmin)
                .filter(c -> c.getType() == TypeCompte.SYSTEME)
                .orElseThrow(() -> new BusinessException("Aucun compte système n'est associé à cet administrateur."));
        Compte agentRef = compteRepository.findByNumero(numeroCompteAgent == null ? "" : numeroCompteAgent.trim())
                .orElseThrow(() -> new BusinessException("Le compte agent " + numeroCompteAgent + " n'existe pas."));
        exigerType(agentRef, TypeCompte.AGENT, "Seul un compte agent peut être approvisionné.");
        Agent agent = agentRepository.findByUtilisateurTelephone(agentRef.getUtilisateur().getTelephone())
                .orElseThrow(() -> new RessourceIntrouvableException("Agent introuvable."));

        Map<Long, Compte> verrous = verrouiller(systemeRef, agentRef);
        Compte systeme = verrous.get(systemeRef.getId());
        Compte compteAgent = verrous.get(agentRef.getId());
        verifierNonBloque(compteAgent, "Le compte de l'agent est bloqué : opération refusée.");

        debiter(systeme, somme);
        crediter(compteAgent, somme);
        return enregistrer(TypeTransaction.APPROVISIONNEMENT, somme, BigDecimal.ZERO, BigDecimal.ZERO,
                systeme, compteAgent, agent, cle);
    }

    // ---------------------------------------------------------------- consultation

    /** F4 : historique d'un compte avec filtre de type et de période, paginé. */
    @Transactional(readOnly = true)
    public Page<Transaction> historique(Long compteId, TypeTransaction type, LocalDate debut, LocalDate fin,
                                        Pageable pageable) {
        return transactionRepository.historique(compteId, type, debutPeriode(debut), finPeriode(fin), pageable);
    }

    /** F4 : relevé chronologique d'un compte sur une période. */
    @Transactional(readOnly = true)
    public List<Transaction> releve(Long compteId, LocalDate debut, LocalDate fin) {
        return transactionRepository.releve(compteId, debutPeriode(debut), finPeriode(fin),
                Sort.by(Sort.Direction.ASC, "dateTransaction"));
    }

    @Transactional(readOnly = true)
    public Page<Transaction> historiqueAgent(Long agentId, Pageable pageable) {
        return transactionRepository.findByAgentId(agentId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Transaction> rechercher(String q, TypeTransaction type, Pageable pageable) {
        return transactionRepository.rechercher(q == null ? "" : q.trim(), type, pageable);
    }

    // ---------------------------------------------------------------- outils internes

    private Agent trouverAgent(String telephone) {
        return agentRepository.findByUtilisateurTelephone(telephone)
                .orElseThrow(() -> new RessourceIntrouvableException("Profil agent introuvable."));
    }

    private Compte compteAgent(String telephone) {
        return compteRepository.findByUtilisateurTelephone(telephone)
                .orElseThrow(() -> new RessourceIntrouvableException("Compte agent introuvable."));
    }

    private Compte compteClient(String numero) {
        Compte compte = compteRepository.findByNumero(numero == null ? "" : numero.trim())
                .orElseThrow(() -> new BusinessException("Le compte client " + numero + " n'existe pas."));
        exigerType(compte, TypeCompte.CLIENT, "Cette opération concerne uniquement un compte client.");
        return compte;
    }

    private void exigerType(Compte compte, TypeCompte attendu, String message) {
        if (compte.getType() != attendu) {
            throw new BusinessException(message);
        }
    }

    private void verifierNonBloque(Compte compte, String message) {
        if (compte.isBloque()) {
            throw new CompteBloqueException(message);
        }
    }

    private BigDecimal normaliser(BigDecimal montant) {
        if (montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Le montant doit être strictement positif.");
        }
        return montant.setScale(2, RoundingMode.HALF_UP);
    }

    /** Verrouille les comptes concernés, toujours dans l'ordre croissant des identifiants. */
    private Map<Long, Compte> verrouiller(Compte... comptes) {
        TreeSet<Long> ids = new TreeSet<>();
        for (Compte c : comptes) {
            ids.add(c.getId());
        }
        Map<Long, Compte> verrous = new HashMap<>();
        for (Compte c : compteRepository.verrouiller(ids)) {
            verrous.put(c.getId(), c);
        }
        return verrous;
    }

    /** R2 : refuse tout débit qui rendrait le solde négatif. */
    private void debiter(Compte compte, BigDecimal total) {
        if (compte.getSolde().compareTo(total) < 0) {
            throw new SoldeInsuffisantException("Solde insuffisant : solde disponible "
                    + Montants.formater(compte.getSolde()) + ", montant nécessaire " + Montants.formater(total) + ".");
        }
        compte.setSolde(compte.getSolde().subtract(total));
    }

    private void crediter(Compte compte, BigDecimal montant) {
        compte.setSolde(compte.getSolde().add(montant));
    }

    private Transaction enregistrer(TypeTransaction type, BigDecimal montant, BigDecimal frais,
                                    BigDecimal commission, Compte source, Compte destination,
                                    Agent agent, String cle) {
        Transaction t = new Transaction();
        t.setReference("TX-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        t.setCleIdempotence(cle);
        t.setType(type);
        t.setMontant(montant);
        t.setFrais(frais);
        t.setCommissionAgent(commission);
        t.setCompteSource(source);
        t.setCompteDestination(destination);
        t.setAgent(agent);
        t.setDateTransaction(LocalDateTime.now());
        transactionRepository.save(t);
        auditService.enregistrer("TRANSACTION_" + type.name(), t.getReference() + " : " + Montants.formater(montant)
                + " de " + source.getNumero() + " vers " + destination.getNumero()
                + " (frais " + Montants.formater(frais) + ")");
        return t;
    }

    private LocalDateTime debutPeriode(LocalDate debut) {
        return debut == null ? DEBUT_DES_TEMPS : debut.atStartOfDay();
    }

    private LocalDateTime finPeriode(LocalDate fin) {
        return fin == null ? FIN_DES_TEMPS : fin.plusDays(1).atStartOfDay();
    }
}
