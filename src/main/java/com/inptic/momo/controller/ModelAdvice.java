package com.inptic.momo.controller;

import com.inptic.momo.repository.UtilisateurRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.security.Principal;
import java.util.Arrays;
import java.util.stream.Collectors;

/** Met le nom complet de l'utilisateur connecté à disposition de toutes les vues (barre de navigation). */
@ControllerAdvice
@RequiredArgsConstructor
public class ModelAdvice {

    private final UtilisateurRepository utilisateurRepository;

    @ModelAttribute("nomUtilisateur")
    public String nomUtilisateur(Principal principal) {
        if (principal == null) {
            return null;
        }
        return utilisateurRepository.findByTelephone(principal.getName())
                .map(u -> u.getNomComplet()).orElse(principal.getName());
    }

    /** Début de lien de pagination : l'URL courante avec ses filtres, sans le paramètre page. */
    @ModelAttribute("queryBase")
    public String queryBase(HttpServletRequest request) {
        String requete = request.getQueryString();
        String filtres = requete == null ? "" : Arrays.stream(requete.split("&"))
                .filter(p -> !p.startsWith("page=") && !p.isEmpty())
                .collect(Collectors.joining("&"));
        return request.getRequestURI() + "?" + (filtres.isEmpty() ? "" : filtres + "&");
    }
}
