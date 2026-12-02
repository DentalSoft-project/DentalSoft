package ma.dentalsoft.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Recette du cabinet ; paiementId peut être absent selon le schéma SQL. */
public class Revenu extends BaseEntity {
    private Long cabinetId;
    private Long auteurId;
    private Long paiementId;
    private String titre;
    private String description;
    private BigDecimal montant;
    private LocalDateTime dateRevenu;

    public Revenu(Long cabinetId, Long auteurId, Long paiementId, String titre,
                  String description, BigDecimal montant, LocalDateTime dateRevenu) {
        this.cabinetId = cabinetId;
        this.auteurId = auteurId;
        this.paiementId = paiementId;
        this.titre = titre;
        this.description = description;
        this.montant = montant;
        this.dateRevenu = dateRevenu;
    }

    public Long getCabinetId() { return cabinetId; }
    public Long getAuteurId() { return auteurId; }
    public Long getPaiementId() { return paiementId; }
    public String getTitre() { return titre; }
    public String getDescription() { return description; }
    public BigDecimal getMontant() { return montant; }
    public LocalDateTime getDateRevenu() { return dateRevenu; }

    public void setCabinetId(Long cabinetId) { this.cabinetId = cabinetId; }
    public void setAuteurId(Long auteurId) { this.auteurId = auteurId; }
    public void setPaiementId(Long paiementId) { this.paiementId = paiementId; }
    public void setTitre(String titre) { this.titre = titre; }
    public void setDescription(String description) { this.description = description; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }
    public void setDateRevenu(LocalDateTime dateRevenu) { this.dateRevenu = dateRevenu; }
}
