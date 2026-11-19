package ma.dentalsoft.domain;

import java.math.BigDecimal;

public class Acte extends BaseEntity {
    private String libelle;
    private String categorie;
    private BigDecimal prixBase;

    public Acte() { super(); }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }
    public String getCategorie() { return categorie; }
    public void setCategorie(String categorie) { this.categorie = categorie; }
    public BigDecimal getPrixBase() { return prixBase; }
    public void setPrixBase(BigDecimal prixBase) { this.prixBase = prixBase; }

    @Override
    public String toString() { return libelle; }
}