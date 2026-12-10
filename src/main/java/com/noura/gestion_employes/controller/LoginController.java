package com.noura.gestion_employes.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Affiche la page de connexion. Le traitement du formulaire (POST /login)
 * est assuré par Spring Security (voir {@code SecurityConfig}).
 */
@Controller
public class LoginController {

    @GetMapping("/login")
    public String afficherLogin() {
        return "login";
    }
}
