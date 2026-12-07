package com.inptic.momo.service;

import com.inptic.momo.dto.StatsAdmin;
import com.inptic.momo.dto.StatsAgent;
import com.inptic.momo.dto.StatsClient;
import com.inptic.momo.entity.Agent;
import com.inptic.momo.entity.Compte;
import com.inptic.momo.entity.TypeCompte;
import com.inptic.momo.entity.TypeTransaction;
import com.inptic.momo.exception.RessourceIntrouvableException;
import com.inptic.momo.repository.AgentRepository;
import com.inptic.momo.repository.CompteRepository;
import com.inptic.momo.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** S7 : tableaux de bord de synthèse (au moins trois indicateurs par rôle). */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final CompteRepository compteRepository;
    private final TransactionRepository transactionRepository;
    private final AgentRepository agentRepository;
    private final PlafondService plafondService;

    public StatsAdmin statsAdmin() {
        LocalDate aujourdhui = LocalDate.now();
        long transactionsDuJour = transactionRepository.countByDateTransactionBetween(
                aujourdhui.atStartOfDay(), aujourdhui.plusDays(1).atStartOfDay());
        return new StatsAdmin(
                compteRepository.countByType(TypeCompte.CLIENT),
                compteRepository.countByType(TypeCompte.AGENT),
                compteRepository.countByBloqueTrue(),
                transactionRepository.volumeTotal(),
                transactionRepository.fraisTotal(),
                transactionsDuJour);
    }

    public StatsAgent statsAgent(String telephone) {
        Agent agent = agentRepository.findByUtilisateurTelephone(telephone)
                .orElseThrow(() -> new RessourceIntrouvableException("Profil agent introuvable."));
        Compte compte = compteRepository.findByUtilisateurTelephone(telephone)
                .orElseThrow(() -> new RessourceIntrouvableException("Compte agent introuvable."));
        LocalDate aujourdhui = LocalDate.now();
        LocalDateTime debutJour = aujourdhui.atStartOfDay();
        LocalDateTime debutMois = aujourdhui.withDayOfMonth(1).atStartOfDay();
        LocalDateTime debutMoisSuivant = aujourdhui.withDayOfMonth(1).plusMonths(1).atStartOfDay();
        return new StatsAgent(
                agent.getCodeAgent(),
                compte.getNumero(),
                compte.getSolde(),
                transactionRepository.commissionsAgent(agent.getId(), debutJour, debutJour.plusDays(1)),
                transactionRepository.commissionsAgent(agent.getId(), debutMois, debutMoisSuivant),
                transactionRepository.countByAgentId(agent.getId()));
    }

    public StatsClient statsClient(String telephone) {
        Compte compte = compteRepository.findByUtilisateurTelephone(telephone)
                .orElseThrow(() -> new RessourceIntrouvableException("Compte introuvable."));
        LocalDateTime debutJour = LocalDate.now().atStartOfDay();
        BigDecimal transfertsDuJour = transactionRepository.transfertsEmis(
                compte.getId(), debutJour, debutJour.plusDays(1));
        BigDecimal restant = plafondService.plafondRestant(compte, TypeTransaction.TRANSFERT).orElse(null);
        return new StatsClient(compte.getNumero(), compte.getSolde(), compte.isBloque(), transfertsDuJour, restant);
    }
}
