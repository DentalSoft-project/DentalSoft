package ma.dentalsoft.domain;

import java.math.BigDecimal;

public class Assurance extends BaseEntity {
    private String libelle;
    private BigDecimal tauxRemboursement;

    public Assurance() { super(); }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }
    public BigDecimal getTauxRemboursement() { return tauxRemboursement; }
    public void setTauxRemboursement(BigDecimal tauxRemboursement) { this.tauxRemboursement = tauxRemboursement; }

    @Override
    public String toString() { return libelle; }
}