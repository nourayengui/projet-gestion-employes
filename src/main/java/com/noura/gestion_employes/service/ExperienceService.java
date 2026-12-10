package com.noura.gestion_employes.service;

import com.noura.gestion_employes.model.Experience;
import com.noura.gestion_employes.repository.ExperienceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Gestion des expériences professionnelles d'un employé (table EXPERIENCE_UNITE).
 */
@Service
public class ExperienceService {

    private final ExperienceRepository experienceRepository;

    public ExperienceService(ExperienceRepository experienceRepository) {
        this.experienceRepository = experienceRepository;
    }

    @Transactional(readOnly = true)
    public List<Experience> listerParEmploye(String matEmp) {
        return experienceRepository.findByMatEmp(matEmp);
    }

    /** Rattache chaque expérience au matricule donné puis les enregistre. */
    @Transactional
    public void enregistrerPourEmploye(String matEmp, List<Experience> experiences) {
        if (experiences == null || experiences.isEmpty()) {
            return;
        }
        experiences.forEach(experience -> experience.setMatEmp(matEmp));
        experienceRepository.saveAll(experiences);
    }

    @Transactional
    public void supprimerPourEmploye(String matEmp) {
        experienceRepository.deleteByMatEmp(matEmp);
    }
}
