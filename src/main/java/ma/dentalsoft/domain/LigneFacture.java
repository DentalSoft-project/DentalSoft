package ma.dentalsoft.domain;

import java.math.BigDecimal;

/**
 * Copie d'un détail facturé, indépendante du catalogue et de l'intervention.
 * Le service doit interdire sa modification persistée après validation.
 */
public class LigneFacture extends BaseEntity {
    private Long factureId;
    private int position;
    private String libelleActeSnapshot;
    private int quantite;
    private BigDecimal prixUnitaire;

    public LigneFacture(Long factureId, int position, String libelleActeSnapshot,
                        int quantite, BigDecimal prixUnitaire) {
        this.factureId = factureId;
        this.position = position;
        this.libelleActeSnapshot = libelleActeSnapshot;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
    }

    public Long getFactureId() { return factureId; }
    public int getPosition() { return position; }
    public String getLibelleActeSnapshot() { return libelleActeSnapshot; }
    public int getQuantite() { return quantite; }
    public BigDecimal getPrixUnitaire() { return prixUnitaire; }

    public void setFactureId(Long factureId) { this.factureId = factureId; }
    public void setPosition(int position) { this.position = position; }
    public void setLibelleActeSnapshot(String libelleActeSnapshot) { this.libelleActeSnapshot = libelleActeSnapshot; }
    public void setQuantite(int quantite) { this.quantite = quantite; }
    public void setPrixUnitaire(BigDecimal prixUnitaire) { this.prixUnitaire = prixUnitaire; }

    /** Sous-total calculé sans arrondi ni stockage redondant. */
    public BigDecimal getSousTotal() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite));
    }
}
