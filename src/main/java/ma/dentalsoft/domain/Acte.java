package ma.dentalsoft.domain;

import java.math.BigDecimal;

public class Acte {
    private final Long id;
    private final String libelle;
    private final String categorie;
    private final String description;
    private final BigDecimal prix;
    private final boolean actif;

    public Acte(Long id, String libelle, String categorie, String description, BigDecimal prix, boolean actif) {
        this.id = id;
        this.libelle = libelle;
        this.categorie = categorie;
        this.description = description;
        this.prix = prix;
        this.actif = actif;
    }

    public Long getId() {
        return id;
    }

    public String getLibelle() {
        return libelle;
    }

    public String getCategorie() {
        return categorie;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrix() {
        return prix;
    }

    public boolean isActif() {
        return actif;
    }

    @Override
    public String toString() {
        return libelle;
    }
}
