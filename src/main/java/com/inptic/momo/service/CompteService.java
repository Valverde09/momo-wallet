package com.inptic.momo.service;

import com.inptic.momo.entity.Compte;
import com.inptic.momo.entity.TypeCompte;
import com.inptic.momo.entity.Utilisateur;
import com.inptic.momo.exception.RessourceIntrouvableException;
import com.inptic.momo.repository.CompteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;

/** F1 : création des comptes ; F7 : blocage et déblocage. */
@Service
@RequiredArgsConstructor
public class CompteService {

    private static final SecureRandom ALEA = new SecureRandom();

    private final CompteRepository compteRepository;
    private final AuditService auditService;

    @Transactional
    public Compte creerCompte(Utilisateur utilisateur, TypeCompte type) {
        Compte compte = new Compte();
        compte.setNumero(genererNumero());
        compte.setType(type);
        compte.setSolde(BigDecimal.ZERO);
        compte.setUtilisateur(utilisateur);
        Compte saved = compteRepository.save(compte);
        auditService.enregistrer("COMPTE_CREE", "Compte " + saved.getNumero() + " (" + type + ") pour "
                + utilisateur.getTelephone());
        return saved;
    }

    public Compte trouver(Long id) {
        return compteRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Compte introuvable."));
    }

    public Compte trouverParTelephone(String telephone) {
        return compteRepository.findByUtilisateurTelephone(telephone)
                .orElseThrow(() -> new RessourceIntrouvableException("Aucun compte n'est associé à ce profil."));
    }

    public Page<Compte> rechercher(String q, TypeCompte type, Pageable pageable) {
        return compteRepository.rechercher(q == null ? "" : q.trim(), type, pageable);
    }

    @Transactional
    public Compte changerBlocage(Long id, boolean bloque) {
        Compte compte = trouver(id);
        compte.setBloque(bloque);
        auditService.enregistrer(bloque ? "COMPTE_BLOQUE" : "COMPTE_DEBLOQUE", "Compte " + compte.getNumero());
        return compte;
    }

    private String genererNumero() {
        String numero;
        do {
            numero = "GA" + String.format("%010d", Math.floorMod(ALEA.nextLong(), 10_000_000_000L));
        } while (compteRepository.findByNumero(numero).isPresent());
        return numero;
    }
}
