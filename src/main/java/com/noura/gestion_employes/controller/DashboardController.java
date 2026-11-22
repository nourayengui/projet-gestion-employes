package com.noura.gestion_employes.controller;
import com.noura.gestion_employes.repository.EnfantRepository;
import com.noura.gestion_employes.service.EmployeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
/**
 *
 * @author LOQ GAMING
 */
@Controller
public class DashboardController {
    private final EmployeService employeService;
 //   private final EnfantRepository enfantRepository;

    @Autowired
    public DashboardController(EmployeService employeService ) {
        this.employeService = employeService;
       
    }
    
    // La page d'accueil affiche le grand menu (landing page).
    @GetMapping("/")
    public String accueil() {
        return "menu";
    }
    // Accessible aussi via /menu (utilise par les liens "<- Retour au menu"
    // presents en haut de chaque page reelle de l'appli).
    @GetMapping("/menu")
    public String menu() {
        return "menu";
    }
    @GetMapping("/tableau-de-bord")
    public String tableauDeBord(Model model) {
        // ---- Cartes statistiques du haut ----
        model.addAttribute("totalEmployes", employeService.totalEmployes());
        model.addAttribute("totalEnAttente", employeService.totalEnAttente());
        model.addAttribute("totalDepartements", employeService.totalDepartements());
        model.addAttribute("nouveauxCeMois", employeService.totalCeMois());
        // ---- Repartition par service (panneau existant) ----
        EmployeService.SerieDonnees services = employeService.statsServices();
        model.addAttribute("servicesLabels", services.getLabels());
        model.addAttribute("servicesData", services.getData());
        // ---- Graphe 1 : Hommes / Femmes ----
        EmployeService.SerieDonnees sexe = employeService.statsSexe();
        model.addAttribute("sexeLabels", sexe.getLabels());
        model.addAttribute("sexeData", sexe.getData());
        // ---- Graphe 2 : Repartition par qualification / poste ----
        EmployeService.SerieDonnees qualifs = employeService.statsQualifications();
        model.addAttribute("qualifsLabels", qualifs.getLabels());
        model.addAttribute("qualifsData", qualifs.getData());
        // ---- Graphe 3 : Employes selon nombre d'enfants ----
        EmployeService.SerieDonnees enfants = employeService.statsNombreEnfants();
        model.addAttribute("enfantsLabels", enfants.getLabels());
        model.addAttribute("enfantsData", enfants.getData());
        return "tableau-de-bord";
    }
}