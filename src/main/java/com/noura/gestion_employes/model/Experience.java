package com.noura.gestion_employes.model;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * Expérience professionnelle antérieure d'un employé (table EXPERIENCE_UNITE).
 */
@Entity
@Table(name = "EXPERIENCE_UNITE")
public class Experience {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID_EXP")
    private Long id;
    @Column(name = "MATEMP", length = 10)
    private String matEmp; // rattache l'experience a l'employe (Employe.matEmp)

    @Column(name = "Poste", length = 150)
    private String poste;

    @Column(name = "DatDeb")
    private LocalDate dateDebut;

    @Column(name = "DatFin")
    private LocalDate dateFin;

    @Column(name = "Lieu", length = 150)
    private String lieu;

    public Experience() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getMatEmp() { return matEmp; }
    public void setMatEmp(String matEmp) { this.matEmp = matEmp; }

    public String getPoste() { return poste; }
    public void setPoste(String poste) { this.poste = poste; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }

    public String getLieu() { return lieu; }
    public void setLieu(String lieu) { this.lieu = lieu; }
}
