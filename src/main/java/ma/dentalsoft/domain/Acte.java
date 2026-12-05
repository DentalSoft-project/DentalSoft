package ma.dentalsoft.domain;

import java.math.BigDecimal;

public class Acte extends BaseEntity {
    private String libelle;
    private String categorie;
    private String description;
    private BigDecimal prixBase;
    private boolean actif = true;

    public Acte() {
        super();
    }

    public Acte(Long id, String libelle, String categorie, String description,
                BigDecimal prix, boolean actif) {
        this();
        setId(id);
        this.libelle = libelle;
        this.categorie = categorie;
        this.description = description;
        this.prixBase = prix;
        this.actif = actif;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public String getCategorie() {
        return categorie;
    }

    public void setCategorie(String categorie) {
        this.categorie = categorie;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrix() {
        return prixBase;
    }

    public BigDecimal getPrixBase() {
        return prixBase;
    }

    public void setPrixBase(BigDecimal prixBase) {
        this.prixBase = prixBase;
    }

    public boolean isActif() {
        return actif;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
