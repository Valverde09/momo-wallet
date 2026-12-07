package com.inptic.momo.config;

import com.inptic.momo.dto.AgentDto;
import com.inptic.momo.dto.InscriptionDto;
import com.inptic.momo.entity.BaremeFrais;
import com.inptic.momo.entity.Compte;
import com.inptic.momo.entity.Plafond;
import com.inptic.momo.entity.Role;
import com.inptic.momo.entity.TypeCompte;
import com.inptic.momo.entity.TypeTransaction;
import com.inptic.momo.entity.Utilisateur;
import com.inptic.momo.repository.BaremeFraisRepository;
import com.inptic.momo.repository.CompteRepository;
import com.inptic.momo.repository.PlafondRepository;
import com.inptic.momo.repository.UtilisateurRepository;
import com.inptic.momo.service.CompteService;
import com.inptic.momo.service.TransactionService;
import com.inptic.momo.service.UtilisateurService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Jeu de données de démonstration, créé au premier démarrage si la base est vide
 * (désactivable avec momo.demo-data=false). Les mots de passe sont chiffrés avec BCrypt.
 *
 * Comptes de test (mot de passe : valeur de momo.demo-password) :
 *  ADMIN 060000001 - AGENT 077000001 - CLIENTS 066000001 et 066000002
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UtilisateurRepository utilisateurRepository;
    private final CompteRepository compteRepository;
    private final BaremeFraisRepository baremeRepository;
    private final PlafondRepository plafondRepository;
    private final UtilisateurService utilisateurService;
    private final CompteService compteService;
    private final TransactionService transactionService;
    private final PasswordEncoder passwordEncoder;

    @Value("${momo.demo-data:true}")
    private boolean demoActive;

    @Value("${momo.demo-password:Passer123!}")
    private String motDePasseDemo;

    @Override
    public void run(String... args) {
        if (!demoActive || utilisateurRepository.count() > 0) {
            return;
        }
        log.info("Création du jeu de données de démonstration...");
        creerBaremeEtPlafonds();

        Utilisateur admin = new Utilisateur();
        admin.setNom("Administrateur");
        admin.setPrenom("Système");
        admin.setTelephone("060000001");
        admin.setMotDePasse(passwordEncoder.encode(motDePasseDemo));
        admin.setRole(Role.ADMIN);
        utilisateurRepository.save(admin);
        Compte tresorerie = compteService.creerCompte(admin, TypeCompte.SYSTEME);
        tresorerie.setSolde(new BigDecimal("1000000000"));
        compteRepository.save(tresorerie);

        AgentDto agent = new AgentDto();
        agent.setNom("Mba");
        agent.setPrenom("Pascal");
        agent.setTelephone("077000001");
        agent.setZone("Libreville - Owendo");
        agent.setMotDePasse(motDePasseDemo);
        utilisateurService.creerAgent(agent);

        creerClient("Obame", "Marie", "066000001");
        creerClient("Nzamba", "Jean", "066000002");

        // Soldes de départ obtenus par de vraies opérations (traçables dans l'historique)
        Compte compteAgent = compteService.trouverParTelephone("077000001");
        transactionService.approvisionnerAgent("060000001", compteAgent.getNumero(),
                new BigDecimal("2000000"), "demo-appro-agent");
        transactionService.deposer("077000001", compteService.trouverParTelephone("066000001").getNumero(),
                new BigDecimal("150000"), "demo-depot-marie");
        transactionService.deposer("077000001", compteService.trouverParTelephone("066000002").getNumero(),
                new BigDecimal("40000"), "demo-depot-jean");
        log.info("Démonstration prête : ADMIN 060000001, AGENT 077000001, CLIENTS 066000001 / 066000002.");
    }

    private void creerClient(String nom, String prenom, String telephone) {
        InscriptionDto dto = new InscriptionDto();
        dto.setNom(nom);
        dto.setPrenom(prenom);
        dto.setTelephone(telephone);
        dto.setMotDePasse(motDePasseDemo);
        dto.setConfirmation(motDePasseDemo);
        utilisateurService.inscrireClient(dto);
    }

    private void creerBaremeEtPlafonds() {
        if (baremeRepository.count() == 0) {
            tranche(TypeTransaction.DEPOT, "0", "10000000", "0");
            tranche(TypeTransaction.RETRAIT, "0", "5000", "100");
            tranche(TypeTransaction.RETRAIT, "5001", "25000", "300");
            tranche(TypeTransaction.RETRAIT, "25001", "100000", "700");
            tranche(TypeTransaction.RETRAIT, "100001", "10000000", "1500");
            tranche(TypeTransaction.TRANSFERT, "0", "5000", "50");
            tranche(TypeTransaction.TRANSFERT, "5001", "25000", "150");
            tranche(TypeTransaction.TRANSFERT, "25001", "100000", "400");
            tranche(TypeTransaction.TRANSFERT, "100001", "10000000", "900");
        }
        if (plafondRepository.count() == 0) {
            plafond(TypeCompte.CLIENT, TypeTransaction.DEPOT, "1000000");
            plafond(TypeCompte.CLIENT, TypeTransaction.RETRAIT, "300000");
            plafond(TypeCompte.CLIENT, TypeTransaction.TRANSFERT, "500000");
            plafond(TypeCompte.AGENT, TypeTransaction.DEPOT, "3000000");
            plafond(TypeCompte.AGENT, TypeTransaction.RETRAIT, "3000000");
        }
    }

    private void tranche(TypeTransaction type, String min, String max, String frais) {
        BaremeFrais b = new BaremeFrais();
        b.setTypeTransaction(type);
        b.setMontantMin(new BigDecimal(min));
        b.setMontantMax(new BigDecimal(max));
        b.setFrais(new BigDecimal(frais));
        baremeRepository.save(b);
    }

    private void plafond(TypeCompte compte, TypeTransaction type, String montant) {
        Plafond p = new Plafond();
        p.setTypeCompte(compte);
        p.setTypeTransaction(type);
        p.setMontantJournalier(new BigDecimal(montant));
        plafondRepository.save(p);
    }
}
