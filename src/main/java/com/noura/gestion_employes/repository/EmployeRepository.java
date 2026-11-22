package com.noura.gestion_employes.repository;

import com.noura.gestion_employes.model.Employe;
import com.noura.gestion_employes.model.StatutEmploye;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EmployeRepository extends JpaRepository<Employe, String>, JpaSpecificationExecutor<Employe> {

    List<Employe> findByStatut(StatutEmploye statut);

    long countByStatut(StatutEmploye statut);

    // Valeurs distinctes pour peupler les listes deroulantes de filtres
    @Query("SELECT DISTINCT e.matSer FROM Employe e WHERE e.matSer IS NOT NULL ORDER BY e.matSer")
    List<String> findDistinctMatSer();

    @Query("SELECT DISTINCT e.codQual FROM Employe e WHERE e.codQual IS NOT NULL ORDER BY e.codQual")
    List<String> findDistinctCodQual();

    // ---------- Statistiques pour le tableau de bord ----------

    // Repartition Hommes / Femmes
    long countBySexe(String sexe);

    // Les 5 derniers employes en attente (les plus recents en date d'embauche)
    List<Employe> findTop5ByStatutOrderByDateEmbaucheDesc(StatutEmploye statut);

    // Repartition par qualification / poste (CODQUAL), du plus nombreux au moins nombreux
    @Query("SELECT e.codQual, COUNT(e) FROM Employe e WHERE e.codQual IS NOT NULL GROUP BY e.codQual ORDER BY COUNT(e) DESC")
    List<Object[]> countGroupByCodQual();

    // Repartition par service (MATSER), du plus nombreux au moins nombreux
    @Query("SELECT e.matSer, COUNT(e) FROM Employe e WHERE e.matSer IS NOT NULL GROUP BY e.matSer ORDER BY COUNT(e) DESC")
    List<Object[]> countGroupByMatSer();

    // Repartition des employes selon leur nombre d'enfants (NBRENF)
    @Query("SELECT e.nombreEnfants, COUNT(e) FROM Employe e GROUP BY e.nombreEnfants")
    List<Object[]> countGroupByNombreEnfants();
}