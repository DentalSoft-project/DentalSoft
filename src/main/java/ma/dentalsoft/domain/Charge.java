package ma.dentalsoft.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Dépense du cabinet, distincte des paiements reçus des patients. */
public class Charge extends BaseEntity {
    private Long cabinetId;
    private Long auteurId;
    private String titre;
    private String description;
    private BigDecimal montant;
    private LocalDateTime dateCharge;

    public Charge(Long cabinetId, Long auteurId, String titre, String description,
                  BigDecimal montant, LocalDateTime dateCharge) {
        this.cabinetId = cabinetId;
        this.auteurId = auteurId;
        this.titre = titre;
        this.description = description;
        this.montant = montant;
        this.dateCharge = dateCharge;
    }

    public Long getCabinetId() { return cabinetId; }
    public Long getAuteurId() { return auteurId; }
    public String getTitre() { return titre; }
    public String getDescription() { return description; }
    public BigDecimal getMontant() { return montant; }
    public LocalDateTime getDateCharge() { return dateCharge; }

    public void setCabinetId(Long cabinetId) { this.cabinetId = cabinetId; }
    public void setAuteurId(Long auteurId) { this.auteurId = auteurId; }
    public void setTitre(String titre) { this.titre = titre; }
    public void setDescription(String description) { this.description = description; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }
    public void setDateCharge(LocalDateTime dateCharge) { this.dateCharge = dateCharge; }
}
