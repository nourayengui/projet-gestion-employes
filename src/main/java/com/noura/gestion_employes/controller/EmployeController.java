package com.noura.gestion_employes.controller;

import com.noura.gestion_employes.mapper.FormulaireEmployeMapper;
import com.noura.gestion_employes.model.Employe;
import com.noura.gestion_employes.model.Enfant;
import com.noura.gestion_employes.model.Experience;
import com.noura.gestion_employes.model.StatutEmploye;
import com.noura.gestion_employes.service.EmployeService;
import com.noura.gestion_employes.service.EnfantService;
import com.noura.gestion_employes.service.ExperienceService;
import com.noura.gestion_employes.service.StatistiqueService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Écrans de gestion des employés : liste filtrée, ajout, détails,
 * modification, validation et suppression.
 *
 * <p>Le contrôleur ne fait que recevoir les requêtes et préparer les vues ;
 * toute la logique métier est déléguée aux services.</p>
 */
@Controller
@RequestMapping("/employes-en-attente")
public class EmployeController {

    private static final String VUE_LISTE = "employes-attente";
    private static final String VUE_AJOUT = "employe-ajouter";
    private static final String VUE_DETAILS = "employe-details";

    private final EmployeService employeService;
    private final EnfantService enfantService;
    private final ExperienceService experienceService;
    private final StatistiqueService statistiqueService;

    public EmployeController(EmployeService employeService,
                             EnfantService enfantService,
                             ExperienceService experienceService,
                             StatistiqueService statistiqueService) {
        this.employeService = employeService;
        this.enfantService = enfantService;
        this.experienceService = experienceService;
        this.statistiqueService = statistiqueService;
    }

    // ------------------------------------------------------------------
    // Liste
    // ------------------------------------------------------------------

    /** Écran "Employés en attente" : liste + filtres + pagination + recherche par nom/prénom. */
    @GetMapping
    public String liste(
            @RequestParam(required = false) String matSer,
            @RequestParam(required = false) String codQual,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateEmbauche,
            @RequestParam(required = false) StatutEmploye statut,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int taille,
            Model model) {

        Pageable pageable = PageRequest.of(page, taille, Sort.by(Sort.Direction.DESC, "dateEmbauche"));
        Page<Employe> resultat = employeService.rechercher(matSer, codQual, dateEmbauche, statut, q, pageable);

        model.addAttribute("page", resultat);
        model.addAttribute("employes", resultat.getContent());
        model.addAttribute("statuts", StatutEmploye.values());
        ajouterListesDeroulantes(model);

        // Cartes statistiques
        model.addAttribute("totalEnAttente", statistiqueService.totalEnAttente());
        model.addAttribute("nouveauxAujourdHui", statistiqueService.nouveauxAujourdHui());
        model.addAttribute("enAttentePlusDe7Jours", statistiqueService.enAttentePlusDe7Jours());
        model.addAttribute("totalCeMois", statistiqueService.totalCeMois());

        // Valeurs des filtres (pour les ré-afficher dans le formulaire)
        model.addAttribute("filtreMatSer", matSer);
        model.addAttribute("filtreCodQual", codQual);
        model.addAttribute("filtreDate", dateEmbauche);
        model.addAttribute("filtreStatut", statut);
        model.addAttribute("filtreQ", q);

        return VUE_LISTE;
    }

    // ------------------------------------------------------------------
    // Ajout
    // ------------------------------------------------------------------

    /** Écran "Ajouter un employé". */
    @GetMapping("/ajouter")
    public String formulaireAjout(Model model) {
        Employe nouvelEmploye = new Employe();
        nouvelEmploye.setDateEmbauche(LocalDate.now());
        nouvelEmploye.setStatut(StatutEmploye.NOUVEAU);
        // Matricule proposé à titre indicatif : il est régénéré à l'enregistrement
        nouvelEmploye.setMatEmp(employeService.genererProchainMatricule());

        model.addAttribute("employe", nouvelEmploye);
        ajouterListesDeroulantes(model);
        return VUE_AJOUT;
    }

    /**
     * Enregistre le nouvel employé avec ses enfants et ses expériences.
     * Les enfants et expériences arrivent sous forme de listes parallèles
     * (une valeur par ligne du tableau HTML du formulaire).
     */
    @PostMapping("/ajouter")
    public String ajouter(
            @ModelAttribute Employe employeForm,
            Model model,
            // Enfants
            @RequestParam(required = false) List<String> enfantNom,
            @RequestParam(required = false) List<String> enfantDatNais,
            @RequestParam(required = false) List<String> enfantNivScol,
            @RequestParam(required = false) List<String> enfantRang,
            @RequestParam(required = false) List<String> enfantEmploi,
            @RequestParam(required = false) List<String> enfantEnducap,
            @RequestParam(required = false) List<String> enfantPriseCharge,
            @RequestParam(required = false) List<String> enfantNonBoursier,
            // Expériences
            @RequestParam(required = false) List<String> expPoste,
            @RequestParam(required = false) List<String> expLieu,
            @RequestParam(required = false) List<String> expDatDeb,
            @RequestParam(required = false) List<String> expDatFin) {

        // Validation serveur des champs obligatoires (filet de sécurité si le JS est désactivé)
        if (champsObligatoiresManquants(employeForm)) {
            if (employeForm.getMatEmp() == null || employeForm.getMatEmp().isBlank()) {
                employeForm.setMatEmp(employeService.genererProchainMatricule());
            }
            model.addAttribute("employe", employeForm);
            ajouterListesDeroulantes(model);
            model.addAttribute("erreurFormulaire",
                    "Merci de remplir les champs obligatoires : Nom, Prénom et Téléphone portable.");
            return VUE_AJOUT;
        }

        List<Enfant> enfants = FormulaireEmployeMapper.versEnfants(
                enfantNom, enfantDatNais, enfantNivScol, enfantRang, enfantEmploi,
                enfantEnducap, enfantPriseCharge, enfantNonBoursier);
        List<Experience> experiences = FormulaireEmployeMapper.versExperiences(
                expPoste, expLieu, expDatDeb, expDatFin);

        employeService.creer(employeForm, enfants, experiences);
        return "redirect:/employes-en-attente";
    }

    // ------------------------------------------------------------------
    // Détails / modification / actions
    // ------------------------------------------------------------------

    /** Écran "Détails de l'employé". */
    @GetMapping("/{matEmp}")
    public String details(@PathVariable String matEmp, Model model) {
        model.addAttribute("employe", employeService.trouverParId(matEmp));
        model.addAttribute("enfants", enfantService.listerParEmploye(matEmp));
        model.addAttribute("experiences", experienceService.listerParEmploye(matEmp));
        ajouterListesDeroulantes(model);
        return VUE_DETAILS;
    }

    /** Enregistre les modifications de l'employé. */
    @PostMapping("/{matEmp}")
    public String modifier(@PathVariable String matEmp, @ModelAttribute Employe employeForm) {
        employeForm.setMatEmp(matEmp);
        employeService.enregistrer(employeForm);
        return "redirect:/employes-en-attente/" + matEmp;
    }

    /** Valide le dossier de l'employé. */
    @PostMapping("/{matEmp}/valider")
    public String valider(@PathVariable String matEmp) {
        employeService.valider(matEmp);
        return "redirect:/employes-en-attente?valide=1";
    }

    /** Supprime l'employé (et ses enfants / expériences). */
    @PostMapping("/{matEmp}/supprimer")
    public String supprimer(@PathVariable String matEmp) {
        employeService.supprimer(matEmp);
        return "redirect:/employes-en-attente?supprime=1";
    }

    // ------------------------------------------------------------------
    // Méthodes privées
    // ------------------------------------------------------------------

    private void ajouterListesDeroulantes(Model model) {
        model.addAttribute("services", employeService.listeServices());
        model.addAttribute("qualifications", employeService.listeQualifications());
    }

    private boolean champsObligatoiresManquants(Employe e) {
        return estVide(e.getNom()) || estVide(e.getPrenom()) || estVide(e.getTelPortable());
    }

    private boolean estVide(String valeur) {
        return valeur == null || valeur.isBlank();
    }
}
