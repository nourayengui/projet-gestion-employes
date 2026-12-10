package com.noura.gestion_employes.model;

/**
 * Statut du dossier d'un employé, avec son libellé affiché dans les vues.
 */
public enum StatutEmploye {
    NOUVEAU("Nouveau"),
    EN_COURS("En cours"),
    EN_ATTENTE("En attente"),
    VALIDE("Valide"),
    REJETE("Rejete");

    private final String libelle;

    StatutEmploye(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
