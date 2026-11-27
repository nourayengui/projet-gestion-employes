
package com.maintenance.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.maintenance.model.Utilisateur;
import com.maintenance.repository.UtilisateurRepository;

@Service
public class UtilisateurService {

    private final UtilisateurRepository repository;

    public UtilisateurService(UtilisateurRepository repository) {
        this.repository = repository;
    }

    // Afficher tous les utilisateurs
    public List<Utilisateur> getAll() {
        return repository.findAll();
    }

    // Rechercher un utilisateur par ID
    public Utilisateur getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
    }

    // Ajouter un utilisateur
    public Utilisateur ajouter(Utilisateur user) {
        return repository.save(user);
    }

    // Modifier un utilisateur
    public Utilisateur modifier(Long id, Utilisateur user) {
        getById(id);
        user.setId(id);
        return repository.save(user);
    }

    // Supprimer un utilisateur
    public void supprimer(Long id) {
        Utilisateur user = getById(id);
        repository.delete(user);
    }
}
