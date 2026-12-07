package com.inptic.momo.controller;

import com.inptic.momo.dto.OperationDto;
import com.inptic.momo.dto.StatsClient;
import com.inptic.momo.entity.Compte;
import com.inptic.momo.entity.Transaction;
import com.inptic.momo.entity.TypeTransaction;
import com.inptic.momo.exception.BusinessException;
import com.inptic.momo.service.CompteService;
import com.inptic.momo.service.DashboardService;
import com.inptic.momo.service.TransactionService;
import com.inptic.momo.util.Montants;
import com.inptic.momo.util.Pagination;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/client")
@RequiredArgsConstructor
public class ClientController {

    private static final Map<String, String> TRIS = Map.of("date", "dateTransaction", "montant", "montant");

    private final DashboardService dashboardService;
    private final TransactionService transactionService;
    private final CompteService compteService;

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {
        StatsClient stats = dashboardService.statsClient(principal.getName());
        Compte compte = compteService.trouverParTelephone(principal.getName());
        Page<Transaction> derniers = transactionService.historique(compte.getId(), null, null, null,
                PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "dateTransaction")));
        model.addAttribute("stats", stats);
        model.addAttribute("derniers", derniers.getContent());
        model.addAttribute("compteId", compte.getId());
        return "client/dashboard";
    }

    @GetMapping("/transfert")
    public String formulaireTransfert(Principal principal, Model model) {
        model.addAttribute("operation", new OperationDto());
        model.addAttribute("stats", dashboardService.statsClient(principal.getName()));
        return "client/transfert";
    }

    @PostMapping("/transfert")
    public String transferer(@Valid @ModelAttribute("operation") OperationDto dto, BindingResult resultat,
                             Principal principal, Model model, RedirectAttributes ra) {
        if (!resultat.hasErrors()) {
            try {
                Transaction t = transactionService.transferer(principal.getName(), dto.getNumeroCompte(),
                        dto.getMontant(), dto.getCle());
                ra.addFlashAttribute("succes", "Transfert de " + Montants.formater(t.getMontant()) + " vers "
                        + t.getCompteDestination().getNumero() + " effectué (frais " + Montants.formater(t.getFrais())
                        + "). Référence : " + t.getReference() + ".");
                return "redirect:/client/historique";
            } catch (BusinessException e) {
                model.addAttribute("erreur", e.getMessage());
            }
        }
        model.addAttribute("stats", dashboardService.statsClient(principal.getName()));
        return "client/transfert";
    }

    @GetMapping("/historique")
    public String historique(Principal principal, Model model,
                             @RequestParam(required = false) TypeTransaction type,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "date") String tri,
                             @RequestParam(defaultValue = "desc") String ordre) {
        Compte compte = compteService.trouverParTelephone(principal.getName());
        Page<Transaction> resultats = transactionService.historique(compte.getId(), type, debut, fin,
                Pagination.creer(page, 10, tri, ordre, TRIS, "dateTransaction"));
        model.addAttribute("page", resultats);
        model.addAttribute("compteId", compte.getId());
        model.addAttribute("types", TypeTransaction.operationsClient());
        model.addAttribute("type", type);
        model.addAttribute("debut", debut);
        model.addAttribute("fin", fin);
        model.addAttribute("tri", tri);
        model.addAttribute("ordre", ordre);
        return "client/historique";
    }

    /** Relevé imprimable des transactions sur une période (par défaut : le mois en cours). */
    @GetMapping("/releve")
    public String releve(Principal principal, Model model,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        LocalDate dateDebut = debut != null ? debut : LocalDate.now().withDayOfMonth(1);
        LocalDate dateFin = fin != null ? fin : LocalDate.now();
        Compte compte = compteService.trouverParTelephone(principal.getName());
        List<Transaction> lignes = transactionService.releve(compte.getId(), dateDebut, dateFin);
        BigDecimal entrees = BigDecimal.ZERO;
        BigDecimal sorties = BigDecimal.ZERO;
        for (Transaction t : lignes) {
            BigDecimal impact = t.impactSur(compte.getId());
            if (impact.signum() >= 0) {
                entrees = entrees.add(impact);
            } else {
                sorties = sorties.add(impact.negate());
            }
        }
        model.addAttribute("compte", compte);
        model.addAttribute("lignes", lignes);
        model.addAttribute("debut", dateDebut);
        model.addAttribute("fin", dateFin);
        model.addAttribute("entrees", entrees);
        model.addAttribute("sorties", sorties);
        return "client/releve";
    }
}
