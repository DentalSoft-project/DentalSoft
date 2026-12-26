package ma.dentalsoft.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Synthèse financière et indicateurs du tableau de bord M6 sur une période donnée.
 */
public record StatistiqueDTO(
        LocalDate dateDebut,
        LocalDate dateFin,
        BigDecimal totalRecettes,
        long nombreFacturesImpayees,
        BigDecimal montantImpayes,
        long rdvDuJour,
        long patientsEnAttente
) {
}
