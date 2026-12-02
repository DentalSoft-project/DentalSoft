package ma.dentalsoft.domain;

import java.time.LocalDateTime;

public record ActiveSession(
        Long idSession,
        String nom,
        String role,
        LocalDateTime debut,
        LocalDateTime derniereActivite,
        LocalDateTime expiration,
        long dureeSecondes) {
}
