package com.noura.gestion_employes.mapper;

import com.noura.gestion_employes.model.Enfant;
import com.noura.gestion_employes.model.Experience;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Convertit les "listes parallèles" envoyées par le formulaire d'ajout
 * d'un employé (une entrée par ligne du tableau HTML) en objets métier
 * {@link Enfant} et {@link Experience}.
 *
 * <p>Cette logique était auparavant écrite directement dans le contrôleur ;
 * elle est isolée ici pour garder le contrôleur court et lisible.</p>
 */
public final class FormulaireEmployeMapper {

    private FormulaireEmployeMapper() {
        // classe utilitaire : pas d'instance
    }

    /**
     * Construit la liste des enfants à partir des champs du formulaire.
     * Les lignes dont le nom est vide sont ignorées.
     */
    public static List<Enfant> versEnfants(List<String> noms,
                                           List<String> datesNaissance,
                                           List<String> niveauxScolaires,
                                           List<String> rangs,
                                           List<String> emplois,
                                           List<String> enducaps,
                                           List<String> prisesEnCharge,
                                           List<String> nonBoursiers) {
        List<Enfant> enfants = new ArrayList<>();
        if (noms == null) {
            return enfants;
        }
        for (int i = 0; i < noms.size(); i++) {
            String nom = noms.get(i);
            if (estVide(nom)) {
                continue;
            }
            Enfant enfant = new Enfant();
            enfant.setNomEnf(nom.trim());
            enfant.setDatNais(versDate(valeur(datesNaissance, i)));
            enfant.setNivScol(valeur(niveauxScolaires, i));
            enfant.setRang(versEntier(valeur(rangs, i)));
            enfant.setEmploi(valeur(emplois, i));
            // Colonnes BIT NOT NULL en base : false par défaut
            enfant.setEnducap(versBooleen(valeur(enducaps, i)));
            enfant.setPriseCharge(versBooleen(valeur(prisesEnCharge, i)));
            enfant.setNonBoursier(versBooleen(valeur(nonBoursiers, i)));
            enfants.add(enfant);
        }
        return enfants;
    }

    /**
     * Construit la liste des expériences à partir des champs du formulaire.
     * Les lignes dont le poste est vide sont ignorées.
     */
    public static List<Experience> versExperiences(List<String> postes,
                                                   List<String> lieux,
                                                   List<String> datesDebut,
                                                   List<String> datesFin) {
        List<Experience> experiences = new ArrayList<>();
        if (postes == null) {
            return experiences;
        }
        for (int i = 0; i < postes.size(); i++) {
            String poste = postes.get(i);
            if (estVide(poste)) {
                continue;
            }
            Experience experience = new Experience();
            experience.setPoste(poste.trim());
            experience.setLieu(valeur(lieux, i));
            experience.setDateDebut(versDate(valeur(datesDebut, i)));
            experience.setDateFin(versDate(valeur(datesFin, i)));
            experiences.add(experience);
        }
        return experiences;
    }

    // ------------------------------------------------------------------
    // Méthodes utilitaires privées
    // ------------------------------------------------------------------

    private static String valeur(List<String> liste, int index) {
        return (liste != null && index < liste.size()) ? liste.get(index) : null;
    }

    private static boolean estVide(String s) {
        return s == null || s.isBlank();
    }

    private static LocalDate versDate(String s) {
        return estVide(s) ? null : LocalDate.parse(s.trim());
    }

    private static Integer versEntier(String s) {
        return estVide(s) ? null : Integer.valueOf(s.trim());
    }

    private static Boolean versBooleen(String s) {
        return "true".equalsIgnoreCase(s);
    }
}
