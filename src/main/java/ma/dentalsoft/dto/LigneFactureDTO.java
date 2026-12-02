package ma.dentalsoft.dto;

import java.math.BigDecimal;

/**
 * Représentation exposée d'une ligne figée de facture (M6) entre Service, Controller et Swing.
 */
public record LigneFactureDTO(
        Long id,
        Long factureId,
        int position,
        String libelleActeSnapshot,
        int quantite,
        BigDecimal prixUnitaire
) {
    /** Sous-total calculé à la volée sans stockage redondant. */
    public BigDecimal sousTotal() {
        if (prixUnitaire == null) {
            return BigDecimal.ZERO;
        }
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite));
    }
}
