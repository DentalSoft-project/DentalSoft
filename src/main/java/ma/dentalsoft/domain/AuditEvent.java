package ma.dentalsoft.domain;

import java.time.LocalDateTime;

public record AuditEvent(
        LocalDateTime horodatage,
        Long utilisateurId,
        String action,
        String ressource,
        String detail) {
}
