package com.noura.gestion_employes.service;

import com.noura.gestion_employes.exception.RessourceIntrouvableException;
import com.noura.gestion_employes.model.Employe;
import com.noura.gestion_employes.model.Enfant;
import com.noura.gestion_employes.model.Experience;
import com.noura.gestion_employes.model.StatutEmploye;
import com.noura.gestion_employes.repository.EmployeRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Logique métier liée aux employés : recherche, création, modification,
 * validation et suppression des dossiers.
 *
 * <p>Les statistiques (cartes et graphiques) sont dans {@link StatistiqueService}.</p>
 */
@Service
public class EmployeService {

    /** Préfixe des matricules générés automatiquement (ex : EMP0001). */
    private static final String PREFIXE_MATRICULE = "EMP";

    private final EmployeRepository employeRepository;
    private final EnfantService enfantService;
    private final ExperienceService experienceService;

    public EmployeService(EmployeRepository employeRepository,
                          EnfantService enfantService,
                          ExperienceService experienceService) {
        this.employeRepository = employeRepository;
        this.enfantService = enfantService;
        this.experienceService = experienceService;
    }

    // ------------------------------------------------------------------
    // Lecture
    // ------------------------------------------------------------------

    /**
     * Recherche paginée des employés avec filtres optionnels (écran
     * "Employés en attente"). Le paramètre {@code q} permet une recherche
     * libre par nom ou prénom (barre de recherche du header).
     */
    @Transactional(readOnly = true)
    public Page<Employe> rechercher(String matSer, String codQual, LocalDate dateEmbauche,
                                    StatutEmploye statut, String q, Pageable pageable) {
        Specification<Employe> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (matSer != null && !matSer.isBlank()) {
                predicates.add(cb.equal(root.get("matSer"), matSer));
            }
            if (codQual != null && !codQual.isBlank()) {
                predicates.add(cb.equal(root.get("codQual"), codQual));
            }
            if (dateEmbauche != null) {
                predicates.add(cb.equal(root.get("dateEmbauche"), dateEmbauche));
            }
            if (statut != null) {
                predicates.add(cb.equal(root.get("statut"), statut));
            }
            if (q != null && !q.isBlank()) {
                String terme = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("nom")), terme),
                        cb.like(cb.lower(root.get("prenom")), terme)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return employeRepository.findAll(spec, pageable);
    }

    /** Retourne l'employé ou lève une {@link RessourceIntrouvableException}. */
    @Transactional(readOnly = true)
    public Employe trouverParId(String matEmp) {
        return employeRepository.findById(matEmp)
                .orElseThrow(() -> new RessourceIntrouvableException("Employé introuvable : " + matEmp));
    }

    /** Valeurs distinctes des services (MATSER) pour les listes déroulantes. */
    @Transactional(readOnly = true)
    public List<String> listeServices() {
        return employeRepository.findDistinctMatSer();
    }

    /** Valeurs distinctes des qualifications (CODQUAL) pour les listes déroulantes. */
    @Transactional(readOnly = true)
    public List<String> listeQualifications() {
        return employeRepository.findDistinctCodQual();
    }

    // ------------------------------------------------------------------
    // Écriture
    // ------------------------------------------------------------------

    /**
     * Crée un nouvel employé avec ses enfants et ses expériences,
     * dans une seule transaction (tout est enregistré, ou rien).
     * Le matricule est toujours régénéré côté serveur.
     */
    @Transactional
    public Employe creer(Employe employe, List<Enfant> enfants, List<Experience> experiences) {
        if (employe.getDateEmbauche() == null) {
            employe.setDateEmbauche(LocalDate.now());
        }
        if (employe.getStatut() == null) {
            employe.setStatut(StatutEmploye.NOUVEAU);
        }
        employe.setMatEmp(genererProchainMatricule());

        // 1) L'employé d'abord : enfants et expériences référencent son MATEMP
        Employe enregistre = enregistrer(employe);

        // 2) Puis ses enfants et expériences
        enfantService.enregistrerPourEmploye(enregistre.getMatEmp(), enfants);
        experienceService.enregistrerPourEmploye(enregistre.getMatEmp(), experiences);
        return enregistre;
    }

    /** Enregistre (création ou mise à jour) un employé. */
    @Transactional
    public Employe enregistrer(Employe employe) {
        // ECH est NOT NULL en base : valeur par défaut si le formulaire ne l'a pas fournie
        if (employe.getEchelon() == null || employe.getEchelon().isBlank()) {
            employe.setEchelon("0");
        }
        return employeRepository.save(employe);
    }

    /** Passe le dossier de l'employé au statut VALIDE. */
    @Transactional
    public Employe valider(String matEmp) {
        Employe employe = trouverParId(matEmp);
        employe.setStatut(StatutEmploye.VALIDE);
        return employeRepository.save(employe);
    }

    /** Supprime un employé ainsi que ses enfants et expériences. */
    @Transactional
    public void supprimer(String matEmp) {
        enfantService.supprimerPourEmploye(matEmp);
        experienceService.supprimerPourEmploye(matEmp);
        employeRepository.deleteById(matEmp);
    }

    // ------------------------------------------------------------------
    // Matricule
    // ------------------------------------------------------------------

    /**
     * Génère le prochain matricule disponible au format "EMP" + 4 chiffres
     * (EMP0001, EMP0002, ...). Se base sur le plus grand numéro existant :
     * la suppression d'un employé ne "libère" pas son numéro.
     */
    @Transactional(readOnly = true)
    public String genererProchainMatricule() {
        int max = 0;
        for (String matricule : employeRepository.findAllMatricules()) {
            if (matricule != null && matricule.toUpperCase().startsWith(PREFIXE_MATRICULE)) {
                try {
                    max = Math.max(max, Integer.parseInt(matricule.substring(PREFIXE_MATRICULE.length()).trim()));
                } catch (NumberFormatException ignore) {
                    // matricule hors format "EMPxxxx" : ignoré
                }
            }
        }
        return String.format("%s%04d", PREFIXE_MATRICULE, max + 1);
    }
}
