package ma.dentalsoft.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO généré automatiquement lors de la clôture d'une consultation (§4) :
 * transporte le patient, le médecin, la consultation, les actes/interventions,
 * les prix unitaires et le total vers la situation financière et la facturation.
 */
public record FacturationClotureDTO(
        Long consultationId,
        Long dossierId,
        Long rdvId,
        Long medecinId,
        String patientNomComplet,
        String medecinNomComplet,
        List<LigneCloture> interventions,
        BigDecimal total,
        LocalDateTime dateCloture
) {
    public record LigneCloture(
            String libelleActe,
            int quantite,
            BigDecimal prixUnitaire,
            BigDecimal sousTotal
    ) {}
}
