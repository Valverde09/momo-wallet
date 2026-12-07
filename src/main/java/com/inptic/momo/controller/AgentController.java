package com.inptic.momo.controller;

import com.inptic.momo.dto.OperationDto;
import com.inptic.momo.entity.Agent;
import com.inptic.momo.entity.Transaction;
import com.inptic.momo.exception.BusinessException;
import com.inptic.momo.service.DashboardService;
import com.inptic.momo.service.TransactionService;
import com.inptic.momo.service.UtilisateurService;
import com.inptic.momo.util.Montants;
import com.inptic.momo.util.Pagination;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.Map;

@Controller
@RequestMapping("/agent")
@RequiredArgsConstructor
public class AgentController {

    private static final Map<String, String> TRIS =
            Map.of("date", "dateTransaction", "montant", "montant", "commission", "commissionAgent");

    private final DashboardService dashboardService;
    private final TransactionService transactionService;
    private final UtilisateurService utilisateurService;

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {
        Agent agent = utilisateurService.trouverAgentParTelephone(principal.getName());
        model.addAttribute("stats", dashboardService.statsAgent(principal.getName()));
        model.addAttribute("derniers", transactionService.historiqueAgent(agent.getId(),
                PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "dateTransaction"))).getContent());
        return "agent/dashboard";
    }

    @GetMapping("/depot")
    public String formulaireDepot(Model model) {
        return formulaire("depot", model);
    }

    @GetMapping("/retrait")
    public String formulaireRetrait(Model model) {
        return formulaire("retrait", model);
    }

    @PostMapping("/depot")
    public String deposer(@Valid @ModelAttribute("operation") OperationDto dto, BindingResult resultat,
                          Principal principal, Model model, RedirectAttributes ra) {
        if (!resultat.hasErrors()) {
            try {
                Transaction t = transactionService.deposer(principal.getName(), dto.getNumeroCompte(),
                        dto.getMontant(), dto.getCle());
                ra.addFlashAttribute("succes", "Dépôt de " + Montants.formater(t.getMontant()) + " sur le compte "
                        + t.getCompteDestination().getNumero() + " effectué. Commission : "
                        + Montants.formater(t.getCommissionAgent()) + ". Référence : " + t.getReference() + ".");
                return "redirect:/agent/historique";
            } catch (BusinessException e) {
                model.addAttribute("erreur", e.getMessage());
            }
        }
        return formulaireAvecDonnees("depot", model);
    }

    @PostMapping("/retrait")
    public String retirer(@Valid @ModelAttribute("operation") OperationDto dto, BindingResult resultat,
                          Principal principal, Model model, RedirectAttributes ra) {
        if (!resultat.hasErrors()) {
            try {
                Transaction t = transactionService.retirer(principal.getName(), dto.getNumeroCompte(),
                        dto.getMontant(), dto.getCle());
                ra.addFlashAttribute("succes", "Retrait de " + Montants.formater(t.getMontant()) + " sur le compte "
                        + t.getCompteSource().getNumero() + " effectué : remettre les espèces au client. Commission : "
                        + Montants.formater(t.getCommissionAgent()) + ". Référence : " + t.getReference() + ".");
                return "redirect:/agent/historique";
            } catch (BusinessException e) {
                model.addAttribute("erreur", e.getMessage());
            }
        }
        return formulaireAvecDonnees("retrait", model);
    }

    @GetMapping("/historique")
    public String historique(Principal principal, Model model,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "date") String tri,
                             @RequestParam(defaultValue = "desc") String ordre) {
        Agent agent = utilisateurService.trouverAgentParTelephone(principal.getName());
        Page<Transaction> resultats = transactionService.historiqueAgent(agent.getId(),
                Pagination.creer(page, 10, tri, ordre, TRIS, "dateTransaction"));
        model.addAttribute("page", resultats);
        model.addAttribute("tri", tri);
        model.addAttribute("ordre", ordre);
        return "agent/historique";
    }

    private String formulaire(String mode, Model model) {
        model.addAttribute("operation", new OperationDto());
        return formulaireAvecDonnees(mode, model);
    }

    private String formulaireAvecDonnees(String mode, Model model) {
        model.addAttribute("mode", mode);
        model.addAttribute("titre", "depot".equals(mode) ? "Dépôt d'espèces" : "Retrait d'espèces");
        return "agent/operation";
    }
}
