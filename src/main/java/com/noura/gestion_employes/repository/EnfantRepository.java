package com.noura.gestion_employes.repository;

import com.noura.gestion_employes.model.Enfant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Accès aux données de la table ENFANT_UNITE (clé composite MATEMP + NOMENF).
 */
public interface EnfantRepository extends JpaRepository<Enfant, Enfant.EnfantId> {

    List<Enfant> findByMatEmp(String matEmp);

    void deleteByMatEmp(String matEmp);
}
