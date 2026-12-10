package com.noura.gestion_employes.model;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * Employé de l'unité (table EMPLOYER_UNITE).
 * Les noms de colonnes reprennent ceux de la base SQL Server existante.
 */
@Entity
@Table(name = "EMPLOYER_UNITE")
public class Employe {

    @Id
    @Column(name = "MATEMP", length = 10)
    private String matEmp; // matricule employe, saisi manuellement (cle metier)

    @Column(name = "MATSER")
    private String matSer;

    @Column(name = "CODQUAL", length = 150)
    private String codQual;

    @Column(name = "CATEG", length = 15)
    private String categ;

    @Column(name = "ECH", length = 15)
    private String echelon;

    @Column(name = "NOMEMP", length = 150)
    private String nom;

    @Column(name = "PRENEMP", length = 150)
    private String prenom;

    @Column(name = "DATNAISS")
    private LocalDate dateNaissance;

    @Column(name = "LIEUNAISS", length = 150)
    private String lieuNaissance;

    @Column(name = "ADREMP", length = 100)
    private String adresse;

    @Column(name = "CINEMP", length = 10)
    private String cin;

    @Column(name = "DATCIN")
    private LocalDate dateCin;

    @Column(name = "NATIONALITE", length = 50)
    private String nationalite;

    @Column(name = "SEXEMP", length = 1)
    private String sexe;

    @Column(name = "ECIVIL", length = 1)
    private String situationMatrimoniale;

    @Column(name = "NBRENF")
    private Integer nombreEnfants;

    @Column(name = "NUMCNSS", length = 15)
    private String numCnss;

    @Column(name = "DATCNSS")
    private LocalDate dateCnss;

    @Column(name = "DATEMB")
    private LocalDate dateEmbauche;

    @Column(name = "Email", length = 150)
    private String email;

    @Column(name = "TelFix", length = 30)
    private String telFixe;

    @Column(name = "TelPort", length = 30)
    private String telPortable;

    @Column(name = "Ville", length = 100)
    private String ville;

    @Column(name = "Codpost", length = 10)
    private String codePostal;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_dossier", length = 20)
    private StatutEmploye statut = StatutEmploye.NOUVEAU;

    public Employe() {
    }

    public String getMatEmp() { return matEmp; }
    public void setMatEmp(String matEmp) { this.matEmp = matEmp; }

    public String getMatSer() { return matSer; }
    public void setMatSer(String matSer) { this.matSer = matSer; }

    public String getCodQual() { return codQual; }
    public void setCodQual(String codQual) { this.codQual = codQual; }

    public String getCateg() { return categ; }
    public void setCateg(String categ) { this.categ = categ; }

    public String getEchelon() { return echelon; }
    public void setEchelon(String echelon) { this.echelon = echelon; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public LocalDate getDateNaissance() { return dateNaissance; }
    public void setDateNaissance(LocalDate dateNaissance) { this.dateNaissance = dateNaissance; }

    public String getLieuNaissance() { return lieuNaissance; }
    public void setLieuNaissance(String lieuNaissance) { this.lieuNaissance = lieuNaissance; }

    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }

    public String getCin() { return cin; }
    public void setCin(String cin) { this.cin = cin; }

    public LocalDate getDateCin() { return dateCin; }
    public void setDateCin(LocalDate dateCin) { this.dateCin = dateCin; }

    public String getNationalite() { return nationalite; }
    public void setNationalite(String nationalite) { this.nationalite = nationalite; }

    public String getSexe() { return sexe; }
    public void setSexe(String sexe) { this.sexe = sexe; }

    public String getSituationMatrimoniale() { return situationMatrimoniale; }
    public void setSituationMatrimoniale(String situationMatrimoniale) { this.situationMatrimoniale = situationMatrimoniale; }

    public Integer getNombreEnfants() { return nombreEnfants; }
    public void setNombreEnfants(Integer nombreEnfants) { this.nombreEnfants = nombreEnfants; }

    public String getNumCnss() { return numCnss; }
    public void setNumCnss(String numCnss) { this.numCnss = numCnss; }

    public LocalDate getDateCnss() { return dateCnss; }
    public void setDateCnss(LocalDate dateCnss) { this.dateCnss = dateCnss; }

    public LocalDate getDateEmbauche() { return dateEmbauche; }
    public void setDateEmbauche(LocalDate dateEmbauche) { this.dateEmbauche = dateEmbauche; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelFixe() { return telFixe; }
    public void setTelFixe(String telFixe) { this.telFixe = telFixe; }

    public String getTelPortable() { return telPortable; }
    public void setTelPortable(String telPortable) { this.telPortable = telPortable; }

    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }

    public String getCodePostal() { return codePostal; }
    public void setCodePostal(String codePostal) { this.codePostal = codePostal; }

    public StatutEmploye getStatut() { return statut; }
    public void setStatut(StatutEmploye statut) { this.statut = statut; }

    @Transient
    public StatutEmploye getStatutAffiche() {
        return statut != null ? statut : StatutEmploye.NOUVEAU;
    }

    @Transient
    public String getNomComplet() {
        String n = nom != null ? nom : "";
        String p = prenom != null ? prenom : "";
        return (n + " " + p).trim();
    }

    @Transient
    public String getInitiales() {
        String nomComplet = getNomComplet();
        if (nomComplet.isBlank()) return "?";
        String[] parts = nomComplet.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) sb.append(Character.toUpperCase(part.charAt(0)));
            if (sb.length() >= 2) break;
        }
        return sb.toString();
    }

    @Transient
    public long getEnAttenteDepuisJours() {
        if (dateEmbauche == null) return 0;
        return java.time.temporal.ChronoUnit.DAYS.between(dateEmbauche, LocalDate.now());
    }
}
