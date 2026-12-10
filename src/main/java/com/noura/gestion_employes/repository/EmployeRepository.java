package com.noura.gestion_employes.repository;

import com.noura.gestion_employes.model.Employe;
import com.noura.gestion_employes.model.StatutEmploye;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

/**
 * Accès aux données de la table EMPLOYER_UNITE.
 * Hérite de JpaSpecificationExecutor pour la recherche multicritère.
 */
public interface EmployeRepository extends JpaRepository<Employe, String>, JpaSpecificationExecutor<Employe> {

    // ---------- Recherche ----------

    List<Employe> findByStatut(StatutEmploye statut);

    long countByStatut(StatutEmploye statut);

    /** Tous les matricules (sert à générer le prochain matricule). */
    @Query("SELECT e.matEmp FROM Employe e")
    List<String> findAllMatricules();

    /** Valeurs distinctes pour peupler les listes déroulantes de filtres. */
    @Query("SELECT DISTINCT e.matSer FROM Employe e WHERE e.matSer IS NOT NULL ORDER BY e.matSer")
    List<String> findDistinctMatSer();

    @Query("SELECT DISTINCT e.codQual FROM Employe e WHERE e.codQual IS NOT NULL ORDER BY e.codQual")
    List<String> findDistinctCodQual();

    // ---------- Compteurs (cartes statistiques) ----------

    long countByDateEmbauche(LocalDate date);

    long countByDateEmbaucheBetween(LocalDate debut, LocalDate fin);

    long countByDateEmbaucheBefore(LocalDate date);

    long countBySexe(String sexe);

    /** Les 5 derniers employés d'un statut donné (les plus récents en date d'embauche). */
    List<Employe> findTop5ByStatutOrderByDateEmbaucheDesc(StatutEmploye statut);

    // ---------- Regroupements (graphiques du tableau de bord) ----------

    @Query("SELECT e.codQual, COUNT(e) FROM Employe e WHERE e.codQual IS NOT NULL GROUP BY e.codQual ORDER BY COUNT(e) DESC")
    List<Object[]> countGroupByCodQual();

    @Query("SELECT e.matSer, COUNT(e) FROM Employe e WHERE e.matSer IS NOT NULL GROUP BY e.matSer ORDER BY COUNT(e) DESC")
    List<Object[]> countGroupByMatSer();

    @Query("SELECT e.nombreEnfants, COUNT(e) FROM Employe e GROUP BY e.nombreEnfants")
    List<Object[]> countGroupByNombreEnfants();
}
