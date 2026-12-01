package ma.dentalsoft.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Représentation exposée d'une charge du cabinet M6 entre Service, Controller et Swing.
 */
public record ChargeDTO(
        Long id,
        Long cabinetId,
        Long auteurId,
        String titre,
        String description,
        BigDecimal montant,
        LocalDateTime dateCharge
) {
}
