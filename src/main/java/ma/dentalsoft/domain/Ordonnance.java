package ma.dentalsoft.domain;

import java.time.LocalDate;
import java.util.List;

public record Ordonnance(
        Long id,
        Long dossierId,
        Long consultationId,
        LocalDate dateOrdonnance,
        StatutDocumentMedical statut,
        String motifAnnulation,
        Long creePar,
        Long modifiePar,
        List<Prescription> prescriptions
) {
    public Ordonnance {
        prescriptions = List.copyOf(prescriptions);
    }
}
