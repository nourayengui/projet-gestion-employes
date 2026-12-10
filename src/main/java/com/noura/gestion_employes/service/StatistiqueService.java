package com.noura.gestion_employes.service;

import com.noura.gestion_employes.dto.SerieDonnees;
import com.noura.gestion_employes.model.Employe;
import com.noura.gestion_employes.model.StatutEmploye;
import com.noura.gestion_employes.repository.EmployeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Calcul des indicateurs affichés dans l'application :
 * cartes statistiques et graphiques du tableau de bord.
 */
@Service
@Transactional(readOnly = true)
public class StatistiqueService {

    /** Nombre de qualifications affichées avant regroupement dans "Autres". */
    private static final int NB_QUALIFICATIONS_AFFICHEES = 6;

    /** Au-delà de ce nombre d'enfants, on regroupe dans "4+ enfants". */
    private static final int MAX_ENFANTS_DETAILLES = 4;

    private final EmployeRepository employeRepository;

    public StatistiqueService(EmployeRepository employeRepository) {
        this.employeRepository = employeRepository;
    }

    // ------------------------------------------------------------------
    // Cartes statistiques
    // ------------------------------------------------------------------

    public long totalEmployes() {
        return employeRepository.count();
    }

    /** Nombre de dossiers affichés dans l'écran "Employés en attente". */
    public long totalEnAttente() {
        return employeRepository.count();
    }

    /** Pas d'entité "Département" : on compte les services (MATSER) distincts. */
    public long totalDepartements() {
        return employeRepository.findDistinctMatSer().size();
    }

    public long nouveauxAujourdHui() {
        return employeRepository.countByDateEmbauche(LocalDate.now());
    }

    public long totalCeMois() {
        LocalDate debutMois = LocalDate.now().withDayOfMonth(1);
        LocalDate finMois = debutMois.plusMonths(1).minusDays(1);
        return employeRepository.countByDateEmbaucheBetween(debutMois, finMois);
    }

    public long enAttentePlusDe7Jours() {
        return employeRepository.countByDateEmbaucheBefore(LocalDate.now().minusDays(7));
    }

    /** Les 5 employés en attente les plus récents (par date d'embauche). */
    public List<Employe> derniersEnAttente() {
        return employeRepository.findTop5ByStatutOrderByDateEmbaucheDesc(StatutEmploye.EN_ATTENTE);
    }

    // ------------------------------------------------------------------
    // Graphiques du tableau de bord
    // ------------------------------------------------------------------

    /** Répartition Hommes / Femmes (champ SEXEMP : "M" / "F"). */
    public SerieDonnees statsSexe() {
        return new SerieDonnees(
                List.of("Hommes", "Femmes"),
                List.of(employeRepository.countBySexe("M"), employeRepository.countBySexe("F"))
        );
    }

    /** Répartition par qualification (CODQUAL) : les 6 plus nombreuses, le reste dans "Autres". */
    public SerieDonnees statsQualifications() {
        List<Object[]> lignes = employeRepository.countGroupByCodQual();
        List<String> labels = new ArrayList<>();
        List<Long> data = new ArrayList<>();
        long autres = 0;

        for (int i = 0; i < lignes.size(); i++) {
            String qualification = (String) lignes.get(i)[0];
            Long nombre = (Long) lignes.get(i)[1];
            if (i < NB_QUALIFICATIONS_AFFICHEES) {
                labels.add(qualification);
                data.add(nombre);
            } else {
                autres += nombre;
            }
        }
        if (autres > 0) {
            labels.add("Autres");
            data.add(autres);
        }
        return new SerieDonnees(labels, data);
    }

    /** Répartition par service (MATSER). */
    public SerieDonnees statsServices() {
        List<String> labels = new ArrayList<>();
        List<Long> data = new ArrayList<>();
        for (Object[] ligne : employeRepository.countGroupByMatSer()) {
            labels.add((String) ligne[0]);
            data.add((Long) ligne[1]);
        }
        return new SerieDonnees(labels, data);
    }

    /** Répartition selon le nombre d'enfants (NBRENF) : 0, 1, 2, 3, 4 et plus. */
    public SerieDonnees statsNombreEnfants() {
        long[] tranches = new long[MAX_ENFANTS_DETAILLES + 1];
        for (Object[] ligne : employeRepository.countGroupByNombreEnfants()) {
            Integer nombreEnfants = (Integer) ligne[0];
            Long nombreEmployes = (Long) ligne[1];
            if (nombreEnfants == null) {
                continue;
            }
            tranches[Math.min(nombreEnfants, MAX_ENFANTS_DETAILLES)] += nombreEmployes;
        }
        return new SerieDonnees(
                List.of("0 enfant", "1 enfant", "2 enfants", "3 enfants", "4+ enfants"),
                List.of(tranches[0], tranches[1], tranches[2], tranches[3], tranches[4])
        );
    }
}
