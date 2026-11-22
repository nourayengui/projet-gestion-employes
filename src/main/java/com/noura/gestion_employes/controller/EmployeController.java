package com.noura.gestion_employes.controller;

import com.noura.gestion_employes.model.Employe;
import com.noura.gestion_employes.model.Enfant;
import com.noura.gestion_employes.model.Experience;
import com.noura.gestion_employes.model.StatutEmploye;
import com.noura.gestion_employes.repository.EnfantRepository;
import com.noura.gestion_employes.repository.ExperienceRepository;
import com.noura.gestion_employes.service.EmployeService;
import org.springframework.beans.factory.annotation.Autowired;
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

@Controller
@RequestMapping("/employes-en-attente")
public class EmployeController {

    private final EmployeService employeService;
    private final EnfantRepository enfantRepository;
    private final ExperienceRepository experienceRepository;

    @Autowired
    public EmployeController(EmployeService employeService,
                              EnfantRepository enfantRepository,
                              ExperienceRepository experienceRepository) {
        this.employeService = employeService;
        this.enfantRepository = enfantRepository;
        this.experienceRepository = experienceRepository;
    }

    // Ecran "Employes en attente" (liste + filtres + pagination + recherche par nom/prenom)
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
        model.addAttribute("services", employeService.listeServices());
        model.addAttribute("qualifications", employeService.listeQualifications());
        model.addAttribute("statuts", StatutEmploye.values());

        model.addAttribute("totalEnAttente", employeService.totalEnAttente());
        model.addAttribute("nouveauxAujourdHui", employeService.nouveauxAujourdHui());
        model.addAttribute("enAttentePlusDe7Jours", employeService.enAttentePlusDe7Jours());
        model.addAttribute("totalCeMois", employeService.totalCeMois());

        model.addAttribute("filtreMatSer", matSer);
        model.addAttribute("filtreCodQual", codQual);
        model.addAttribute("filtreDate", dateEmbauche);
        model.addAttribute("filtreStatut", statut);
        model.addAttribute("filtreQ", q);

        return "employes-attente";
    }

    // Ecran "Ajouter un employe"
    @GetMapping("/ajouter")
    public String formulaireAjout(Model model) {
        Employe nouvelEmploye = new Employe();
        nouvelEmploye.setDateEmbauche(LocalDate.now());
        nouvelEmploye.setStatut(StatutEmploye.NOUVEAU);
        // Matricule auto-incrémenté : propose le prochain numéro disponible.
        // La valeur définitive est de toute façon régénérée à l'enregistrement (POST)
        // pour éviter tout conflit si deux ajouts se font en même temps.
        nouvelEmploye.setMatEmp(employeService.genererProchainMatricule());

        model.addAttribute("employe", nouvelEmploye);
        model.addAttribute("services", employeService.listeServices());
        model.addAttribute("qualifications", employeService.listeQualifications());
        return "employe-ajouter";
    }

    // Enregistrer le nouvel employe + ses enfants + ses experiences
    @PostMapping("/ajouter")
    public String ajouter(
            @ModelAttribute Employe employeForm,
            Model model,

            // Listes paralleles pour les enfants (une entree par ligne du formulaire)
            @RequestParam(required = false) List<String> enfantNom,
            @RequestParam(required = false) List<String> enfantDatNais,
            @RequestParam(required = false) List<String> enfantNivScol,
            @RequestParam(required = false) List<String> enfantRang,
            @RequestParam(required = false) List<String> enfantEmploi,

            // Champs booleens des enfants : chaque ligne envoie toujours "true" ou "false"
            // grace a un input hidden synchronise en JS (voir employe-ajouter.html),
            // ce qui garantit que l'index correspond bien a celui de enfantNom.
            @RequestParam(required = false) List<String> enfantEnducap,
            @RequestParam(required = false) List<String> enfantPriseCharge,
            @RequestParam(required = false) List<String> enfantNonBoursier,

            // Listes paralleles pour les experiences (une entree par ligne du formulaire)
            @RequestParam(required = false) List<String> expPoste,
            @RequestParam(required = false) List<String> expLieu,
            @RequestParam(required = false) List<String> expDatDeb,
            @RequestParam(required = false) List<String> expDatFin
    ) {
        // Validation serveur des champs obligatoires (filet de sécurité si le
        // navigateur laisse passer un envoi, ex: JS désactivé, requête manuelle).
        if (employeForm.getNom() == null || employeForm.getNom().isBlank()
                || employeForm.getPrenom() == null || employeForm.getPrenom().isBlank()
                || employeForm.getTelPortable() == null || employeForm.getTelPortable().isBlank()) {

            if (employeForm.getMatEmp() == null || employeForm.getMatEmp().isBlank()) {
                employeForm.setMatEmp(employeService.genererProchainMatricule());
            }

            model.addAttribute("employe", employeForm);
            model.addAttribute("services", employeService.listeServices());
            model.addAttribute("qualifications", employeService.listeQualifications());
            model.addAttribute("erreurFormulaire",
                    "Merci de remplir les champs obligatoires : Nom, Prénom et Téléphone portable.");
            return "employe-ajouter";
        }

        if (employeForm.getDateEmbauche() == null) {
            employeForm.setDateEmbauche(LocalDate.now());
        }
        if (employeForm.getStatut() == null) {
            employeForm.setStatut(StatutEmploye.NOUVEAU);
        }

        // Matricule auto-incrémenté : on regénère le numéro ici, côté serveur,
        // sans faire confiance à la valeur venue du formulaire. Ca garantit
        // un vrai auto-increment (même si la page était ouverte depuis un moment,
        // ou si le champ a été modifié manuellement dans le navigateur).
        employeForm.setMatEmp(employeService.genererProchainMatricule());

        // 1) On enregistre d'abord l'employe (les enfants/experiences referencent son MATEMP)
        employeService.enregistrer(employeForm);

        String matEmp = employeForm.getMatEmp();

        // 2) Enregistrer les enfants (on ignore les lignes vides / non remplies)
        if (enfantNom != null) {
            for (int i = 0; i < enfantNom.size(); i++) {
                String nom = enfantNom.get(i);
                if (nom == null || nom.isBlank()) {
                    continue;
                }

                Enfant enfant = new Enfant();
                enfant.setMatEmp(matEmp);
                enfant.setNomEnf(nom);

                if (enfantDatNais != null && i < enfantDatNais.size()
                        && enfantDatNais.get(i) != null && !enfantDatNais.get(i).isBlank()) {
                    enfant.setDatNais(LocalDate.parse(enfantDatNais.get(i)));
                }
                if (enfantNivScol != null && i < enfantNivScol.size()) {
                    enfant.setNivScol(enfantNivScol.get(i));
                }
                if (enfantRang != null && i < enfantRang.size()
                        && enfantRang.get(i) != null && !enfantRang.get(i).isBlank()) {
                    enfant.setRang(Integer.parseInt(enfantRang.get(i)));
                }
                if (enfantEmploi != null && i < enfantEmploi.size()) {
                    enfant.setEmploi(enfantEmploi.get(i));
                }

                // Champs BIT : on convertit "true"/"false" (envoyes par le formulaire) en Boolean.
                // Valeur par defaut = false si absente (colonnes NOT NULL en base).
                enfant.setEnducap(estCoche(enfantEnducap, i));
                enfant.setPriseCharge(estCoche(enfantPriseCharge, i));
                enfant.setNonBoursier(estCoche(enfantNonBoursier, i));

                enfantRepository.save(enfant);
            }
        }

        // 3) Enregistrer les experiences (on ignore les lignes vides / non remplies)
        if (expPoste != null) {
            for (int i = 0; i < expPoste.size(); i++) {
                String poste = expPoste.get(i);
                if (poste == null || poste.isBlank()) {
                    continue;
                }

                Experience experience = new Experience();
                experience.setMatEmp(matEmp);
                experience.setPoste(poste);

                if (expLieu != null && i < expLieu.size()) {
                    experience.setLieu(expLieu.get(i));
                }
                if (expDatDeb != null && i < expDatDeb.size()
                        && expDatDeb.get(i) != null && !expDatDeb.get(i).isBlank()) {
                    experience.setDateDebut(LocalDate.parse(expDatDeb.get(i)));
                }
                if (expDatFin != null && i < expDatFin.size()
                        && expDatFin.get(i) != null && !expDatFin.get(i).isBlank()) {
                    experience.setDateFin(LocalDate.parse(expDatFin.get(i)));
                }

                experienceRepository.save(experience);
            }
        }

        return "redirect:/employes-en-attente";
    }

    // Convertit la valeur "true"/"false" (ou absence de valeur) d'une liste parallele en boolean
    private Boolean estCoche(List<String> valeurs, int index) {
        if (valeurs == null || index >= valeurs.size()) {
            return Boolean.FALSE;
        }
        return "true".equalsIgnoreCase(valeurs.get(index));
    }

    // Ecran "Details de l'employe"
    @GetMapping("/{matEmp}")
    public String details(@PathVariable String matEmp, Model model) {
        Employe employe = employeService.trouverParId(matEmp)
                .orElseThrow(() -> new IllegalArgumentException("Employe introuvable: " + matEmp));
        model.addAttribute("employe", employe);
        model.addAttribute("enfants", enfantRepository.findByMatEmp(matEmp));
        model.addAttribute("experiences", experienceRepository.findByMatEmp(matEmp));
        model.addAttribute("services", employeService.listeServices());
        model.addAttribute("qualifications", employeService.listeQualifications());
        return "employe-details";
    }

    // Enregistrer les modifications
    @PostMapping("/{matEmp}")
    public String enregistrer(@PathVariable String matEmp, @ModelAttribute Employe employeForm) {
        employeForm.setMatEmp(matEmp);
        employeService.enregistrer(employeForm);
        return "redirect:/employes-en-attente/" + matEmp;
    }

    // Valider le dossier
    @PostMapping("/{matEmp}/valider")
    public String valider(@PathVariable String matEmp) {
        employeService.valider(matEmp);
        return "redirect:/employes-en-attente?valide=1";
    }

    // Supprimer
    @PostMapping("/{matEmp}/supprimer")
    public String supprimer(@PathVariable String matEmp) {
        employeService.supprimer(matEmp);
        return "redirect:/employes-en-attente?supprime=1";
    }
}