package com.inptic.momo.controller;

import com.inptic.momo.dto.InscriptionDto;
import com.inptic.momo.exception.BusinessException;
import com.inptic.momo.service.UtilisateurService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UtilisateurService utilisateurService;

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/inscription")
    public String formulaire(Model model) {
        model.addAttribute("inscription", new InscriptionDto());
        return "inscription";
    }

    @PostMapping("/inscription")
    public String inscrire(@Valid @ModelAttribute("inscription") InscriptionDto dto, BindingResult resultat,
                           Model model, RedirectAttributes ra) {
        if (resultat.hasErrors()) {
            return "inscription";
        }
        try {
            utilisateurService.inscrireClient(dto);
        } catch (BusinessException e) {
            model.addAttribute("erreur", e.getMessage());
            return "inscription";
        }
        ra.addFlashAttribute("succes", "Compte créé. Connectez-vous avec votre numéro de téléphone.");
        return "redirect:/login";
    }
}
