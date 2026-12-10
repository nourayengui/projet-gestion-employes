package com.noura.gestion_employes.exception;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Gestion centralisée des erreurs : au lieu d'afficher une page d'erreur
 * technique (stack trace), on redirige vers la vue "erreur.html".
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RessourceIntrouvableException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String ressourceIntrouvable(RessourceIntrouvableException ex, Model model) {
        model.addAttribute("titre", "Ressource introuvable");
        model.addAttribute("message", ex.getMessage());
        return "erreur";
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String requeteInvalide(IllegalArgumentException ex, Model model) {
        model.addAttribute("titre", "Requête invalide");
        model.addAttribute("message", ex.getMessage());
        return "erreur";
    }
}
