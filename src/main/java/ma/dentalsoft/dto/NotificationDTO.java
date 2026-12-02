package ma.dentalsoft.dto;

import java.time.LocalDateTime;

/**
 * Représentation exposée d'une notification destinée à un utilisateur (M6).
 * Une {@code dateLecture} nulle indique une notification non lue.
 */
public record NotificationDTO(
        Long id,
        Long utilisateurId,
        String objet,
        String message,
        String type,
        String priorite,
        LocalDateTime dateNotification,
        LocalDateTime dateLecture
) {
    /** Indique si la notification a été marquée comme lue. */
    public boolean isLue() {
        return dateLecture != null;
    }
}
