package com.noura.gestion_employes.model;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Enfant d'un employé (table ENFANT_UNITE).
 * Clé primaire composite : matricule de l'employé + nom de l'enfant.
 */
@Entity
@Table(name = "ENFANT_UNITE")
@IdClass(Enfant.EnfantId.class)
public class Enfant {

    @Id
    @Column(name = "MATEMP", length = 10)
    private String matEmp;

    @Id
    @Column(name = "NOMENF", length = 150)
    private String nomEnf;

    @Column(name = "DATNAIS")
    private LocalDate datNais;

    @Column(name = "EMPLOI", length = 150)
    private String emploi;

    @Column(name = "NIVSCOL", length = 100)
    private String nivScol;

    @Column(name = "RANG")
    private Integer rang;

    // Ces 3 colonnes sont de type BIT dans SQL Server -> Boolean cote Java
    @Column(name = "ENDUCAP")
    private Boolean enducap;

    @Column(name = "PRISECHARGE")
    private Boolean priseCharge;

    @Column(name = "NonBoursier")
    private Boolean nonBoursier;

    public Enfant() {}

    // Getters / setters
    public String getMatEmp() { return matEmp; }
    public void setMatEmp(String matEmp) { this.matEmp = matEmp; }

    public String getNomEnf() { return nomEnf; }
    public void setNomEnf(String nomEnf) { this.nomEnf = nomEnf; }

    public LocalDate getDatNais() { return datNais; }
    public void setDatNais(LocalDate datNais) { this.datNais = datNais; }

    public String getEmploi() { return emploi; }
    public void setEmploi(String emploi) { this.emploi = emploi; }

    public String getNivScol() { return nivScol; }
    public void setNivScol(String nivScol) { this.nivScol = nivScol; }

    public Integer getRang() { return rang; }
    public void setRang(Integer rang) { this.rang = rang; }

    public Boolean getEnducap() { return enducap; }
    public void setEnducap(Boolean enducap) { this.enducap = enducap; }

    public Boolean getPriseCharge() { return priseCharge; }
    public void setPriseCharge(Boolean priseCharge) { this.priseCharge = priseCharge; }

    public Boolean getNonBoursier() { return nonBoursier; }
    public void setNonBoursier(Boolean nonBoursier) { this.nonBoursier = nonBoursier; }

    // Classe pour la cle composite
    public static class EnfantId implements Serializable {
        private String matEmp;
        private String nomEnf;

        public EnfantId() {}

        public EnfantId(String matEmp, String nomEnf) {
            this.matEmp = matEmp;
            this.nomEnf = nomEnf;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof EnfantId)) return false;
            EnfantId that = (EnfantId) o;
            return Objects.equals(matEmp, that.matEmp) && Objects.equals(nomEnf, that.nomEnf);
        }

        @Override
        public int hashCode() {
            return Objects.hash(matEmp, nomEnf);
        }
    }
}
