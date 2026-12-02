package ma.dentalsoft.dto;

import ma.dentalsoft.domain.StatutDocumentMedical;

import java.time.LocalDate;
import java.util.List;

public record OrdonnanceDTO(
        Long id,
        Long dossierId,
        Long consultationId,
        LocalDate dateOrdonnance,
        StatutDocumentMedical statut,
        String motifAnnulation,
        List<PrescriptionDTO> prescriptions
) {
    public OrdonnanceDTO {
        prescriptions = List.copyOf(prescriptions);
    }
}
