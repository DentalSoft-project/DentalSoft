package ma.dentalsoft.dto;

import java.math.BigDecimal;

/**
 * Représentation exposée de la situation financière d'un dossier patient (M6).
 * {@code credit} correspond au reste dû ({@code totalActes - totalPaye}).
 */
public record SituationFinanciereDTO(
        Long id,
        Long dossierId,
        BigDecimal totalActes,
        BigDecimal totalPaye,
        BigDecimal credit,
        String statut,
        String enPromo
) {
}
