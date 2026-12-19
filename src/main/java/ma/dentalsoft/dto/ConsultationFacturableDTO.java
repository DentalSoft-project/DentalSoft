package ma.dentalsoft.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Résumé d'une consultation terminée (M5 ou schéma principal) prête à être facturée ou déjà facturée en M6.
 */
public record ConsultationFacturableDTO(
        long id,
        String source,
        long dossierId,
        String patientNomComplet,
        String medecinNomComplet,
        LocalDateTime dateConsultation,
        int nombreActes,
        BigDecimal total,
        Long factureId,
        String numeroFacture,
        String statutFacture
) {
    public boolean estFacturee() {
        return factureId != null && !"ANNULEE".equalsIgnoreCase(statutFacture);
    }

    @Override
    public String toString() {
        return "#" + id + " — " + patientNomComplet
                + " (" + (total == null ? "0.00" : total) + " MAD)";
    }
}
