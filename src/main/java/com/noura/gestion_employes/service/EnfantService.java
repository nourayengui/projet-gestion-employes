package com.noura.gestion_employes.service;

import com.noura.gestion_employes.model.Enfant;
import com.noura.gestion_employes.repository.EnfantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Gestion des enfants rattachés à un employé (table ENFANT_UNITE).
 */
@Service
public class EnfantService {

    private final EnfantRepository enfantRepository;

    public EnfantService(EnfantRepository enfantRepository) {
        this.enfantRepository = enfantRepository;
    }

    @Transactional(readOnly = true)
    public List<Enfant> listerParEmploye(String matEmp) {
        return enfantRepository.findByMatEmp(matEmp);
    }

    /** Rattache chaque enfant au matricule donné puis les enregistre. */
    @Transactional
    public void enregistrerPourEmploye(String matEmp, List<Enfant> enfants) {
        if (enfants == null || enfants.isEmpty()) {
            return;
        }
        enfants.forEach(enfant -> enfant.setMatEmp(matEmp));
        enfantRepository.saveAll(enfants);
    }

    @Transactional
    public void supprimerPourEmploye(String matEmp) {
        enfantRepository.deleteByMatEmp(matEmp);
    }
}
