package ma.dentalsoft.dto;

import ma.dentalsoft.domain.StatutDocumentMedical;

import java.time.LocalDate;

public record CertificatMedicalDTO(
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
        String motifAnnulation
) {
}
