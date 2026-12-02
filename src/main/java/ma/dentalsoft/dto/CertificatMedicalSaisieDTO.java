package ma.dentalsoft.dto;

import java.time.LocalDate;

public record CertificatMedicalSaisieDTO(
        Long consultationId,
        LocalDate dateDebut,
        LocalDate dateFin,
        String motif,
        String noteMedecin
) {
}
