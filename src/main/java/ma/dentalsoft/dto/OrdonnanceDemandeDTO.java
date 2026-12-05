package ma.dentalsoft.dto;

import java.time.LocalDate;
import java.util.List;

public record OrdonnanceDemandeDTO(
        Long consultationId,
        LocalDate dateOrdonnance,
        List<PrescriptionSaisieDTO> prescriptions
) {
}
