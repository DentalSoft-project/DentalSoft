package ma.dentalsoft.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Représentation exposée d'une facture M6 entre Service, Controller et Swing.
 * Distingue le statut documentaire ({@code statut}) du statut de règlement ({@code statutReglement}),
 * sans exposer d'entité Domain ni de donnée clinique.
 */
public record FactureDTO(
        Long id,
        Long consultationId,
        Long situationFinanciereId,
        String numero,
        LocalDateTime dateFacture,
        BigDecimal total,
        String statut,
        String motifAnnulation,
        BigDecimal totalPaye,
        BigDecimal reste,
        String statutReglement
) {
}
