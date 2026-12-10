package com.noura.gestion_employes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée de l'application "Gestion des employés".
 *
 * <p>Lance le serveur Spring Boot (Tomcat embarqué) sur le port défini
 * dans {@code application.properties} (8080 par défaut).</p>
 *
 * @author Noura Yengui
 */
@SpringBootApplication
public class GestionEmployesApplication {

    public static void main(String[] args) {
        SpringApplication.run(GestionEmployesApplication.class, args);
        System.out.println("=========================================");
        System.out.println(" Gestion des employés démarrée : http://localhost:8080/");
        System.out.println("=========================================");
    }
}
