package ma.dentalsoft.domain;

import java.time.LocalDate;

public record CertificatMedical(
        Long id,
        Long dossierId,
        Long consultationId,
        LocalDate dateEmission,
        LocalDate dateDebut,
        LocalDate dateFin,
        int dureeJours,
        String motif,
        String noteMedecin,
        StatutDocumentMedical statut,
        String motifAnnulation,
        Long creePar,
        Long modifiePar
) {
}
