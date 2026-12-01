package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Notification;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Connexion fournie par le service ; aucun commit/rollback dans le repository. */
public interface NotificationRepository {
    Notification inserer(Connection cn, Notification notification) throws SQLException;

    Optional<Notification> trouverParId(Connection cn, long notificationId) throws SQLException;

    List<Notification> listerParUtilisateur(Connection cn, long utilisateurId, boolean nonLuesSeulement)
            throws SQLException;

    void marquerCommeLue(Connection cn, long notificationId, long modifiePar, LocalDateTime dateLecture)
            throws SQLException;
}
