
package com.maintenance.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.maintenance.model.Utilisateur;

public interface UtilisateurRepository
        extends JpaRepository<Utilisateur, Long> {

    boolean existsByEmail(String email);
}
