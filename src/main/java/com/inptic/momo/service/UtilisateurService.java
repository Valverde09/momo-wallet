package com.inptic.momo.service;

import com.inptic.momo.dto.AgentDto;
import com.inptic.momo.dto.InscriptionDto;
import com.inptic.momo.entity.Agent;
import com.inptic.momo.entity.Role;
import com.inptic.momo.entity.TypeCompte;
import com.inptic.momo.entity.Utilisateur;
import com.inptic.momo.exception.BusinessException;
import com.inptic.momo.exception.RessourceIntrouvableException;
import com.inptic.momo.repository.AgentRepository;
import com.inptic.momo.repository.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** F1 : création de comptes client et agent (mots de passe chiffrés avec BCrypt). */
@Service
@RequiredArgsConstructor
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;
    private final AgentRepository agentRepository;
    private final CompteService compteService;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Transactional
    public Utilisateur inscrireClient(InscriptionDto dto) {
        if (!dto.getMotDePasse().equals(dto.getConfirmation())) {
            throw new BusinessException("Les deux mots de passe ne correspondent pas.");
        }
        Utilisateur utilisateur = nouvelUtilisateur(dto.getNom(), dto.getPrenom(), dto.getTelephone(),
                dto.getEmail(), dto.getMotDePasse(), Role.CLIENT);
        compteService.creerCompte(utilisateur, TypeCompte.CLIENT);
        auditService.enregistrer("CLIENT_INSCRIT", "Client " + utilisateur.getTelephone());
        return utilisateur;
    }

    @Transactional
    public Agent creerAgent(AgentDto dto) {
        if (dto.getMotDePasse() == null || dto.getMotDePasse().isBlank()) {
            throw new BusinessException("Le mot de passe est obligatoire pour créer un agent.");
        }
        Utilisateur utilisateur = nouvelUtilisateur(dto.getNom(), dto.getPrenom(), dto.getTelephone(),
                dto.getEmail(), dto.getMotDePasse(), Role.AGENT);
        Agent agent = new Agent();
        agent.setCodeAgent(genererCodeAgent());
        agent.setZone(dto.getZone());
        agent.setTauxCommission(dto.getTauxCommission());
        agent.setUtilisateur(utilisateur);
        agentRepository.save(agent);
        compteService.creerCompte(utilisateur, TypeCompte.AGENT);
        auditService.enregistrer("AGENT_CREE", agent.getCodeAgent() + " - " + utilisateur.getTelephone());
        return agent;
    }

    @Transactional
    public Agent modifierAgent(Long id, AgentDto dto) {
        Agent agent = trouverAgent(id);
        Utilisateur utilisateur = agent.getUtilisateur();
        String telephone = normaliserTelephone(dto.getTelephone());
        if (!telephone.equals(utilisateur.getTelephone()) && utilisateurRepository.existsByTelephone(telephone)) {
            throw new BusinessException("Ce numéro de téléphone est déjà utilisé.");
        }
        utilisateur.setNom(dto.getNom().trim());
        utilisateur.setPrenom(dto.getPrenom().trim());
        utilisateur.setTelephone(telephone);
        utilisateur.setEmail(dto.getEmail());
        if (dto.getMotDePasse() != null && !dto.getMotDePasse().isBlank()) {
            utilisateur.setMotDePasse(passwordEncoder.encode(dto.getMotDePasse()));
        }
        agent.setZone(dto.getZone());
        agent.setTauxCommission(dto.getTauxCommission());
        auditService.enregistrer("AGENT_MODIFIE", agent.getCodeAgent());
        return agent;
    }

    /** Active ou désactive la connexion d'un agent (un agent ne se supprime pas : ses opérations restent tracées). */
    @Transactional
    public Agent basculerActivationAgent(Long id) {
        Agent agent = trouverAgent(id);
        Utilisateur utilisateur = agent.getUtilisateur();
        utilisateur.setActif(!utilisateur.isActif());
        auditService.enregistrer(utilisateur.isActif() ? "AGENT_ACTIVE" : "AGENT_DESACTIVE", agent.getCodeAgent());
        return agent;
    }

    public Agent trouverAgentParTelephone(String telephone) {
        return agentRepository.findByUtilisateurTelephone(telephone)
                .orElseThrow(() -> new RessourceIntrouvableException("Profil agent introuvable."));
    }

    public Agent trouverAgent(Long id) {
        return agentRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Agent introuvable."));
    }

    public Page<Agent> rechercherAgents(String q, Pageable pageable) {
        return agentRepository.rechercher(q == null ? "" : q.trim(), pageable);
    }

    private Utilisateur nouvelUtilisateur(String nom, String prenom, String telephone, String email,
                                          String motDePasse, Role role) {
        String tel = normaliserTelephone(telephone);
        if (utilisateurRepository.existsByTelephone(tel)) {
            throw new BusinessException("Ce numéro de téléphone est déjà utilisé.");
        }
        Utilisateur u = new Utilisateur();
        u.setNom(nom.trim());
        u.setPrenom(prenom.trim());
        u.setTelephone(tel);
        u.setEmail(email == null || email.isBlank() ? null : email.trim());
        u.setMotDePasse(passwordEncoder.encode(motDePasse));
        u.setRole(role);
        return utilisateurRepository.save(u);
    }

    private String normaliserTelephone(String telephone) {
        return telephone.replaceAll("\\s", "");
    }

    private String genererCodeAgent() {
        long n = agentRepository.count() + 1;
        String code = String.format("AG%04d", n);
        while (agentRepository.existsByCodeAgent(code)) {
            code = String.format("AG%04d", ++n);
        }
        return code;
    }
}
