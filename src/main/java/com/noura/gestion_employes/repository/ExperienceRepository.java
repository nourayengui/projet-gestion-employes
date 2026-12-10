package com.noura.gestion_employes.repository;

import com.noura.gestion_employes.model.Experience;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Accès aux données de la table EXPERIENCE_UNITE.
 */
public interface ExperienceRepository extends JpaRepository<Experience, Long> {

    List<Experience> findByMatEmp(String matEmp);

    void deleteByMatEmp(String matEmp);
}
