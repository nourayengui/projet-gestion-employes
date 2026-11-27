
package com.maintenance.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.maintenance.model.Utilisateur;
import com.maintenance.service.UtilisateurService;

@RestController
@RequestMapping("/api/utilisateurs")
public class UtilisateurController {

    private final UtilisateurService service;

    public UtilisateurController(UtilisateurService service) {
        this.service = service;
    }

    // GET : afficher tous
    @GetMapping
    public List<Utilisateur> afficher() {
        return service.getAll();
    }

    // GET : afficher par ID
    @GetMapping("/{id}")
    public Utilisateur afficherParId(@PathVariable Long id) {
        return service.getById(id);
    }

    // POST : ajouter
    @PostMapping
    public Utilisateur ajouter(@RequestBody Utilisateur user) {
        return service.ajouter(user);
    }

    // PUT : modifier
    @PutMapping("/{id}")
    public Utilisateur modifier(
            @PathVariable Long id,
            @RequestBody Utilisateur user) {
        return service.modifier(id, user);
    }

    // DELETE : supprimer
    @DeleteMapping("/{id}")
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }
}
