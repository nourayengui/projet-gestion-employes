package com.noura.gestion_employes.dto;

import java.util.List;

/**
 * Série de données (libellés + valeurs) prête à être injectée
 * dans un graphique Chart.js côté vue.
 *
 * @param labels libellés de l'axe / des parts du graphique
 * @param data   valeurs associées à chaque libellé
 */
public record SerieDonnees(List<String> labels, List<Long> data) {

    // Accesseurs au format JavaBean, utilisés par les contrôleurs et les vues Thymeleaf
    public List<String> getLabels() {
        return labels;
    }

    public List<Long> getData() {
        return data;
    }
}
