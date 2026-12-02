package ma.dentalsoft.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Représentation exposée d'un paiement M6 entre Service, Controller et Swing.
 */
public record PaiementDTO(
        Long id,
        Long factureId,
        Long auteurId,
        String reference,
        LocalDateTime datePaiement,
        BigDecimal montant,
        String mode
) {
}
