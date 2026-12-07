package com.inptic.momo.controller;

import com.inptic.momo.exception.BusinessException;
import com.inptic.momo.exception.RessourceIntrouvableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** S5 : gestion centralisée des erreurs avec pages personnalisées en français. */
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ModelAndView regleDeGestion(BusinessException ex) {
        return vue("error/erreur", HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler({RessourceIntrouvableException.class, NoResourceFoundException.class})
    public ModelAndView introuvable(Exception ex) {
        return vue("error/404", HttpStatus.NOT_FOUND, "La page ou la ressource demandée est introuvable.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ModelAndView parametreInvalide(MethodArgumentTypeMismatchException ex) {
        return vue("error/erreur", HttpStatus.BAD_REQUEST, "Un paramètre de la requête est invalide.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ModelAndView integrite(DataIntegrityViolationException ex) {
        log.warn("Violation d'intégrité : {}", ex.getMostSpecificCause().getMessage());
        return vue("error/erreur", HttpStatus.CONFLICT,
                "Cette opération a déjà été enregistrée ou une valeur unique existe déjà (téléphone, numéro, plafond...).");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public void accesRefuse(AccessDeniedException ex) {
        throw ex; // laissé à Spring Security (page 403)
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView inattendue(Exception ex) {
        log.error("Erreur inattendue", ex);
        return vue("error/500", HttpStatus.INTERNAL_SERVER_ERROR,
                "Une erreur inattendue s'est produite. Réessayez, puis contactez l'administrateur si elle persiste.");
    }

    private ModelAndView vue(String nom, HttpStatus statut, String message) {
        ModelAndView mv = new ModelAndView(nom);
        mv.setStatus(statut);
        mv.addObject("message", message);
        return mv;
    }
}
