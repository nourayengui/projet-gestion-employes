package com.noura.gestion_employes.model;

import jakarta.persistence.*;

/**
 * Compte de connexion à l'application.
 * Table créée automatiquement dans la base "Stage" via ddl-auto=update.
 * Le champ matemp permet de relier (facultativement) un compte à un employé
 * de la table dbo.EMPLOYER_UNITE, sans créer de relation JPA (même logique
 * que MATSER / CODQUAL : simple champ texte).
 */
@Entity
@Table(name = "UTILISATEUR")
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 255)
    private String password;

    /** ex : ROLE_ADMIN, ROLE_RH, ROLE_EMPLOYE */
    @Column(nullable = false, length = 30)
    private String role;

    /** Référence facultative vers EMPLOYER_UNITE.MATEMP */
    @Column(length = 10)
    private String matemp;

    @Column(nullable = false)
    private boolean actif = true;

    public Utilisateur() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getMatemp() {
        return matemp;
    }

    public void setMatemp(String matemp) {
        this.matemp = matemp;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }
}
