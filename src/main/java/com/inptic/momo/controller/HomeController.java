package com.inptic.momo.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    /** Redirige chaque utilisateur vers son tableau de bord selon son rôle. */
    @GetMapping("/")
    public String accueil(Authentication auth) {
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean agent = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_AGENT"));
        if (admin) {
            return "redirect:/admin/dashboard";
        }
        return agent ? "redirect:/agent/dashboard" : "redirect:/client/dashboard";
    }
}
