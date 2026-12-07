package com.inptic.momo.controller;

import com.inptic.momo.dto.AgentDto;
import com.inptic.momo.dto.AgentVue;
import com.inptic.momo.dto.OperationDto;
import com.inptic.momo.entity.Agent;
import com.inptic.momo.entity.BaremeFrais;
import com.inptic.momo.entity.Compte;
import com.inptic.momo.entity.Plafond;
import com.inptic.momo.entity.Transaction;
import com.inptic.momo.entity.TypeCompte;
import com.inptic.momo.entity.TypeTransaction;
import com.inptic.momo.exception.BusinessException;
import com.inptic.momo.service.AuditService;
import com.inptic.momo.service.CompteService;
import com.inptic.momo.service.DashboardService;
import com.inptic.momo.service.FraisService;
import com.inptic.momo.service.PlafondService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private static final Map<String, String> TRIS_COMPTES =
            Map.of("numero", "numero", "solde", "solde", "date", "dateCreation", "nom", "utilisateur.nom");
    private static final Map<String, String> TRIS_TRANSACTIONS =
            Map.of("date", "dateTransaction", "montant", "montant", "frais", "frais");

    private final DashboardService dashboardService;
    private final CompteService compteService;
    private final UtilisateurService utilisateurService;
    private final TransactionService transactionService;
    private final FraisService fraisService;
    private final PlafondService plafondService;
    private final AuditService auditService;

    // ------------------------------------------------------------ tableau de bord

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("stats", dashboardService.statsAdmin());
        model.addAttribute("derniers", transactionService.rechercher("", null,
                PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "dateTransaction"))).getContent());
        return "admin/dashboard";
    }

    // ------------------------------------------------------------ comptes (F1, F7)

    @GetMapping("/comptes")
    public String comptes(Model model,
                          @RequestParam(defaultValue = "") String q,
                          @RequestParam(required = false) TypeCompte type,
                          @RequestParam(defaultValue = "0") int page,
                          @RequestParam(defaultValue = "date") String tri,
                          @RequestParam(defaultValue = "desc") String ordre) {
        Page<Compte> resultats = compteService.rechercher(q, type,
                Pagination.creer(page, 10, tri, ordre, TRIS_COMPTES, "dateCreation"));
        model.addAttribute("page", resultats);
        model.addAttribute("q", q);
        model.addAttribute("type", type);
        model.addAttribute("tri", tri);
        model.addAttribute("ordre", ordre);
        model.addAttribute("types", List.of(TypeCompte.CLIENT, TypeCompte.AGENT));
        return "admin/comptes";
    }

    @PostMapping("/comptes/{id}/blocage")
    public String changerBlocage(@PathVariable Long id, @RequestParam boolean bloque, RedirectAttributes ra) {
        Compte compte = compteService.changerBlocage(id, bloque);
        ra.addFlashAttribute("succes", "Le compte " + compte.getNumero() + (bloque ? " est bloqué." : " est débloqué."));
        return "redirect:/admin/comptes";
    }

    // ------------------------------------------------------------ agents (F1, F8)

    @GetMapping("/agents")
    public String agents(Model model, @RequestParam(defaultValue = "") String q,
                         @RequestParam(defaultValue = "0") int page) {
        Page<AgentVue> resultats = utilisateurService
                .rechercherAgents(q, PageRequest.of(Math.max(page, 0), 10, Sort.by("codeAgent")))
                .map(a -> new AgentVue(a, compteService.trouverParTelephone(a.getUtilisateur().getTelephone())));
        model.addAttribute("page", resultats);
        model.addAttribute("q", q);
        return "admin/agents";
    }

    @GetMapping("/agents/nouveau")
    public String nouvelAgent(Model model) {
        model.addAttribute("agent", new AgentDto());
        model.addAttribute("modification", false);
        return "admin/agent-form";
    }

    @PostMapping("/agents")
    public String creerAgent(@Valid @ModelAttribute("agent") AgentDto dto, BindingResult resultat,
                             Model model, RedirectAttributes ra) {
        model.addAttribute("modification", false);
        if (resultat.hasErrors()) {
            return "admin/agent-form";
        }
        try {
            Agent agent = utilisateurService.creerAgent(dto);
            ra.addFlashAttribute("succes", "Agent " + agent.getCodeAgent() + " créé.");
            return "redirect:/admin/agents";
        } catch (BusinessException e) {
            model.addAttribute("erreur", e.getMessage());
            return "admin/agent-form";
        }
    }

    @GetMapping("/agents/{id}/modifier")
    public String modifierAgent(@PathVariable Long id, Model model) {
        Agent agent = utilisateurService.trouverAgent(id);
        AgentDto dto = new AgentDto();
        dto.setId(agent.getId());
        dto.setNom(agent.getUtilisateur().getNom());
        dto.setPrenom(agent.getUtilisateur().getPrenom());
        dto.setTelephone(agent.getUtilisateur().getTelephone());
        dto.setEmail(agent.getUtilisateur().getEmail());
        dto.setZone(agent.getZone());
        dto.setTauxCommission(agent.getTauxCommission());
        model.addAttribute("agent", dto);
        model.addAttribute("modification", true);
        return "admin/agent-form";
    }

    @PostMapping("/agents/{id}")
    public String enregistrerAgent(@PathVariable Long id, @Valid @ModelAttribute("agent") AgentDto dto,
                                   BindingResult resultat, Model model, RedirectAttributes ra) {
        model.addAttribute("modification", true);
        dto.setId(id);
        if (resultat.hasErrors()) {
            return "admin/agent-form";
        }
        try {
            Agent agent = utilisateurService.modifierAgent(id, dto);
            ra.addFlashAttribute("succes", "Agent " + agent.getCodeAgent() + " mis à jour.");
            return "redirect:/admin/agents";
        } catch (BusinessException e) {
            model.addAttribute("erreur", e.getMessage());
            return "admin/agent-form";
        }
    }

    @PostMapping("/agents/{id}/activation")
    public String basculerAgent(@PathVariable Long id, RedirectAttributes ra) {
        Agent agent = utilisateurService.basculerActivationAgent(id);
        ra.addFlashAttribute("succes", "L'agent " + agent.getCodeAgent()
                + (agent.getUtilisateur().isActif() ? " peut de nouveau se connecter." : " ne peut plus se connecter."));
        return "redirect:/admin/agents";
    }

    // ------------------------------------------------------------ approvisionnement du float

    @GetMapping("/approvisionnement")
    public String formulaireApprovisionnement(@RequestParam(required = false) String compte,
                                              Principal principal, Model model) {
        OperationDto dto = new OperationDto();
        dto.setNumeroCompte(compte);
        model.addAttribute("operation", dto);
        model.addAttribute("systeme", compteService.trouverParTelephone(principal.getName()));
        return "admin/approvisionnement";
    }

    @PostMapping("/approvisionnement")
    public String approvisionner(@Valid @ModelAttribute("operation") OperationDto dto, BindingResult resultat,
                                 Principal principal, Model model, RedirectAttributes ra) {
        if (!resultat.hasErrors()) {
            try {
                Transaction t = transactionService.approvisionnerAgent(principal.getName(), dto.getNumeroCompte(),
                        dto.getMontant(), dto.getCle());
                ra.addFlashAttribute("succes", "Float de " + Montants.formater(t.getMontant()) + " crédité sur le compte "
                        + t.getCompteDestination().getNumero() + ". Référence : " + t.getReference() + ".");
                return "redirect:/admin/agents";
            } catch (BusinessException e) {
                model.addAttribute("erreur", e.getMessage());
            }
        }
        model.addAttribute("systeme", compteService.trouverParTelephone(principal.getName()));
        return "admin/approvisionnement";
    }

    // ------------------------------------------------------------ barème de frais (F5)

    @GetMapping("/baremes")
    public String baremes(@RequestParam(required = false) Long modifier, Model model) {
        model.addAttribute("bareme", modifier != null ? fraisService.trouver(modifier) : new BaremeFrais());
        return pageBaremes(model);
    }

    @PostMapping("/baremes")
    public String enregistrerBareme(@Valid @ModelAttribute("bareme") BaremeFrais bareme, BindingResult resultat,
                                    Model model, RedirectAttributes ra) {
        if (!resultat.hasErrors()) {
            try {
                fraisService.enregistrer(bareme);
                ra.addFlashAttribute("succes", "Tranche du barème enregistrée.");
                return "redirect:/admin/baremes";
            } catch (BusinessException e) {
                model.addAttribute("erreur", e.getMessage());
            }
        }
        return pageBaremes(model);
    }

    @PostMapping("/baremes/{id}/supprimer")
    public String supprimerBareme(@PathVariable Long id, RedirectAttributes ra) {
        fraisService.supprimer(id);
        ra.addFlashAttribute("succes", "Tranche supprimée.");
        return "redirect:/admin/baremes";
    }

    private String pageBaremes(Model model) {
        model.addAttribute("tranches", fraisService.lister());
        model.addAttribute("types", TypeTransaction.operationsClient());
        return "admin/baremes";
    }

    // ------------------------------------------------------------ plafonds (F6)

    @GetMapping("/plafonds")
    public String plafonds(@RequestParam(required = false) Long modifier, Model model) {
        model.addAttribute("plafond", modifier != null ? plafondService.trouver(modifier) : new Plafond());
        return pagePlafonds(model);
    }

    @PostMapping("/plafonds")
    public String enregistrerPlafond(@Valid @ModelAttribute("plafond") Plafond plafond, BindingResult resultat,
                                     Model model, RedirectAttributes ra) {
        if (!resultat.hasErrors()) {
            try {
                plafondService.enregistrer(plafond);
                ra.addFlashAttribute("succes", "Plafond enregistré.");
                return "redirect:/admin/plafonds";
            } catch (BusinessException e) {
                model.addAttribute("erreur", e.getMessage());
            }
        }
        return pagePlafonds(model);
    }

    @PostMapping("/plafonds/{id}/supprimer")
    public String supprimerPlafond(@PathVariable Long id, RedirectAttributes ra) {
        plafondService.supprimer(id);
        ra.addFlashAttribute("succes", "Plafond supprimé.");
        return "redirect:/admin/plafonds";
    }

    private String pagePlafonds(Model model) {
        model.addAttribute("plafonds", plafondService.lister());
        model.addAttribute("typesCompte", List.of(TypeCompte.CLIENT, TypeCompte.AGENT));
        model.addAttribute("types", TypeTransaction.operationsClient());
        return "admin/plafonds";
    }

    // ------------------------------------------------------------ transactions et journal (F4, S8)

    @GetMapping("/transactions")
    public String transactions(Model model,
                               @RequestParam(defaultValue = "") String q,
                               @RequestParam(required = false) TypeTransaction type,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "date") String tri,
                               @RequestParam(defaultValue = "desc") String ordre) {
        model.addAttribute("page", transactionService.rechercher(q, type,
                Pagination.creer(page, 10, tri, ordre, TRIS_TRANSACTIONS, "dateTransaction")));
        model.addAttribute("q", q);
        model.addAttribute("type", type);
        model.addAttribute("tri", tri);
        model.addAttribute("ordre", ordre);
        model.addAttribute("types", TypeTransaction.values());
        return "admin/transactions";
    }

    @GetMapping("/journal")
    public String journal(Model model, @RequestParam(defaultValue = "0") int page) {
        model.addAttribute("page", auditService.lister(PageRequest.of(Math.max(page, 0), 15)));
        return "admin/journal";
    }
}
