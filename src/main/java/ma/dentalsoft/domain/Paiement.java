package ma.dentalsoft.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Paiement enregistré sur une facture ; la référence identifie une soumission. */
public class Paiement extends BaseEntity {
    private Long factureId;
    private Long auteurId;
    private String reference;
    private LocalDateTime datePaiement;
    private BigDecimal montant;
    private String mode;

    public Paiement(Long factureId, Long auteurId, String reference,
                    LocalDateTime datePaiement, BigDecimal montant, String mode) {
        this.factureId = factureId;
        this.auteurId = auteurId;
        this.reference = reference;
        this.datePaiement = datePaiement;
        this.montant = montant;
        this.mode = mode;
    }

    public Long getFactureId() { return factureId; }
    public Long getAuteurId() { return auteurId; }
    public String getReference() { return reference; }
    public LocalDateTime getDatePaiement() { return datePaiement; }
    public BigDecimal getMontant() { return montant; }
    public String getMode() { return mode; }

    public void setFactureId(Long factureId) { this.factureId = factureId; }
    public void setAuteurId(Long auteurId) { this.auteurId = auteurId; }
    public void setReference(String reference) { this.reference = reference; }
    public void setDatePaiement(LocalDateTime datePaiement) { this.datePaiement = datePaiement; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }
    public void setMode(String mode) { this.mode = mode; }
}
