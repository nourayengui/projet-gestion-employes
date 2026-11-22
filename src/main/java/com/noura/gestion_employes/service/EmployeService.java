package com.noura.gestion_employes.service;

import com.noura.gestion_employes.model.Employe;
import com.noura.gestion_employes.model.StatutEmploye;
import com.noura.gestion_employes.repository.EmployeRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class EmployeService {

    private final EmployeRepository employeRepository;

    @Autowired
    public EmployeService(EmployeRepository employeRepository) {
        this.employeRepository = employeRepository;
    }

    /**
     * Recherche paginee des employes avec filtres optionnels,
     * correspondant aux filtres de l'ecran "Employes en attente".
     * Le parametre "q" permet une recherche libre par nom ou prenom
     * (utilise par la barre de recherche du header).
     */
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

    public Optional<Employe> trouverParId(String matEmp) {
        return employeRepository.findById(matEmp);
    }

    public Employe enregistrer(Employe employe) {
        // ECH est NOT NULL en base de donnees : on evite l'exception SQL
        // en mettant une valeur par defaut si le formulaire ne l'a pas fournie.
        if (employe.getEchelon() == null || employe.getEchelon().isBlank()) {
            employe.setEchelon("0");
        }
        return employeRepository.save(employe);
    }

    /**
     * Genere le prochain matricule disponible, au format "EMP" + 4 chiffres
     * (ex: EMP0001, EMP0002...). Se base sur le plus grand numero existant
     * en base, donc la suppression d'un employe ne "libere" pas son numero :
     * le compteur ne fait qu'augmenter, il ne recule jamais.
     */
    public String genererProchainMatricule() {
        int max = 0;
        for (Employe e : employeRepository.findAll()) {
            String matricule = e.getMatEmp();
            if (matricule != null && matricule.toUpperCase().startsWith("EMP")) {
                try {
                    int numero = Integer.parseInt(matricule.substring(3).trim());
                    if (numero > max) {
                        max = numero;
                    }
                } catch (NumberFormatException ignore) {
                    // matricule qui ne suit pas le format "EMPxxxx" -> on l'ignore
                }
            }
        }
        return String.format("EMP%04d", max + 1);
    }

    public Employe valider(String matEmp) {
        Employe e = employeRepository.findById(matEmp)
                .orElseThrow(() -> new IllegalArgumentException("Employe introuvable: " + matEmp));
        e.setStatut(StatutEmploye.VALIDE);
        return employeRepository.save(e);
    }

    public void supprimer(String matEmp) {
        employeRepository.deleteById(matEmp);
    }

    // ---- Listes pour les filtres (remplace departementRepository / posteRepository) ----

    public List<String> listeServices() {
        return employeRepository.findDistinctMatSer();
    }

    public List<String> listeQualifications() {
        return employeRepository.findDistinctCodQual();
    }

    // ---- Statistiques pour les cartes ----

    public long totalEnAttente() {
        return employeRepository.count();
    }

    public long nouveauxAujourdHui() {
        return employeRepository.findAll().stream()
                .filter(e -> e.getDateEmbauche() != null && e.getDateEmbauche().isEqual(LocalDate.now()))
                .count();
    }

    public long enAttentePlusDe7Jours() {
        return employeRepository.findAll().stream()
                .filter(e -> e.getEnAttenteDepuisJours() > 7)
                .count();
    }

    public long totalCeMois() {
        LocalDate now = LocalDate.now();
        return employeRepository.findAll().stream()
                .filter(e -> e.getDateEmbauche() != null
                        && e.getDateEmbauche().getMonth() == now.getMonth()
                        && e.getDateEmbauche().getYear() == now.getYear())
                .count();
    }

    // ---- Statistiques pour le tableau de bord (graphes) ----

    /**
     * Petite structure simple (labels + valeurs) prete a etre injectee
     * dans un graphique Chart.js cote vue.
     */
    public static class SerieDonnees {
        private final List<String> labels;
        private final List<Long> data;

        public SerieDonnees(List<String> labels, List<Long> data) {
            this.labels = labels;
            this.data = data;
        }

        public List<String> getLabels() { return labels; }
        public List<Long> getData() { return data; }
    }

    public long totalEmployes() {
        return employeRepository.count();
    }

    public long totalDepartements() {
        // Pas d'entite "Departement" dans le projet : on compte les services (MATSER) distincts
        return employeRepository.findDistinctMatSer().size();
    }

    /** Les 5 employes en attente les plus recents (par date d'embauche). */
    public List<Employe> derniersEnAttente() {
        return employeRepository.findTop5ByStatutOrderByDateEmbaucheDesc(StatutEmploye.EN_ATTENTE);
    }

    /** Repartition Hommes / Femmes (champ SEXEMP : "M" / "F"). */
    public SerieDonnees statsSexe() {
        long hommes = employeRepository.countBySexe("M");
        long femmes = employeRepository.countBySexe("F");
        return new SerieDonnees(
                List.of("Hommes", "Femmes"),
                List.of(hommes, femmes)
        );
    }

    /**
     * Repartition par qualification / poste (CODQUAL).
     * Garde les 6 plus nombreuses, regroupe le reste dans "Autres".
     */
    public SerieDonnees statsQualifications() {
        List<Object[]> lignes = employeRepository.countGroupByCodQual();

        List<String> labels = new ArrayList<>();
        List<Long> data = new ArrayList<>();
        long autres = 0;

        for (int i = 0; i < lignes.size(); i++) {
            String qualif = (String) lignes.get(i)[0];
            Long nombre = (Long) lignes.get(i)[1];
            if (i < 6) {
                labels.add(qualif);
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

    /** Repartition par service (MATSER), utilisee pour le panneau "Repartition par service". */
    public SerieDonnees statsServices() {
        List<Object[]> lignes = employeRepository.countGroupByMatSer();
        List<String> labels = new ArrayList<>();
        List<Long> data = new ArrayList<>();
        for (Object[] ligne : lignes) {
            labels.add((String) ligne[0]);
            data.add((Long) ligne[1]);
        }
        return new SerieDonnees(labels, data);
    }

    /**
     * Repartition des employes selon leur nombre d'enfants (regroupes en
     * buckets : 0, 1, 2, 3, 4 et plus), a partir du champ NBRENF.
     */
    public SerieDonnees statsNombreEnfants() {
        List<Object[]> lignes = employeRepository.countGroupByNombreEnfants();

        long[] buckets = new long[5]; // index 4 = "4 et plus"
        for (Object[] ligne : lignes) {
            Integer nombreEnfants = (Integer) ligne[0];
            Long nombreEmployes = (Long) ligne[1];
            if (nombreEnfants == null) continue;
            int index = Math.min(nombreEnfants, 4);
            buckets[index] += nombreEmployes;
        }

        return new SerieDonnees(
                List.of("0 enfant", "1 enfant", "2 enfants", "3 enfants", "4+ enfants"),
                List.of(buckets[0], buckets[1], buckets[2], buckets[3], buckets[4])
        );
    }
}