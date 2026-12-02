package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.Notification;
import ma.dentalsoft.repository.api.NotificationRepository;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Persistance JDBC MySQL des notifications utilisateur (M6). */
public class JdbcNotificationRepository implements NotificationRepository {

    private static final String SELECT_NOTIFICATION = """
            SELECT id, utilisateur_id, objet, message, type, priorite,
                   date_notification, date_lecture, date_creation, cree_par
            FROM notification
            """;

    @Override
    public Notification inserer(Connection cn, Notification notification) throws SQLException {
        try (var ps = cn.prepareStatement("""
                INSERT INTO notification
                    (utilisateur_id, objet, message, type, priorite, date_notification, cree_par)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, notification.getUtilisateurId());
            ps.setString(2, notification.getObjet());
            ps.setString(3, notification.getMessage());
            ps.setString(4, notification.getType());
            ps.setString(5, notification.getPriorite());
            ps.setTimestamp(6, Timestamp.valueOf(notification.getDateNotification()));
            if (notification.getCreePar() != null) {
                ps.setLong(7, notification.getCreePar());
            } else {
                ps.setNull(7, java.sql.Types.BIGINT);
            }
            if (ps.executeUpdate() != 1) throw new SQLException("Échec de l'insertion de la notification.");
            try (var keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Identifiant de notification non retourné.");
                notification.setId(keys.getLong(1));
            }
        }
        return notification;
    }

    @Override
    public Optional<Notification> trouverParId(Connection cn, long notificationId) throws SQLException {
        try (var ps = cn.prepareStatement(SELECT_NOTIFICATION + " WHERE id = ?")) {
            ps.setLong(1, notificationId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapNotification(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Notification> listerParUtilisateur(Connection cn, long utilisateurId,
                                                   boolean nonLuesSeulement) throws SQLException {
        String filtre = nonLuesSeulement ? " AND date_lecture IS NULL" : "";
        var resultats = new ArrayList<Notification>();
        try (var ps = cn.prepareStatement(SELECT_NOTIFICATION
                + " WHERE utilisateur_id = ?" + filtre
                + " ORDER BY date_notification DESC, id DESC")) {
            ps.setLong(1, utilisateurId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultats.add(mapNotification(rs));
                }
            }
        }
        return resultats;
    }

    @Override
    public void marquerCommeLue(Connection cn, long notificationId, long modifiePar,
                                LocalDateTime dateLecture) throws SQLException {
        try (var ps = cn.prepareStatement("""
                UPDATE notification
                SET date_lecture = ?, date_derniere_modification = CURRENT_TIMESTAMP, modifie_par = ?
                WHERE id = ?
                """)) {
            ps.setTimestamp(1, Timestamp.valueOf(dateLecture));
            ps.setLong(2, modifiePar);
            ps.setLong(3, notificationId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Échec du marquage de lecture de la notification.");
            }
        }
    }

    private Notification mapNotification(ResultSet rs) throws SQLException {
        Timestamp lecture = rs.getTimestamp("date_lecture");
        var notification = new Notification(
                rs.getLong("utilisateur_id"),
                rs.getString("objet"),
                rs.getString("message"),
                rs.getString("type"),
                rs.getString("priorite"),
                rs.getTimestamp("date_notification").toLocalDateTime(),
                lecture != null ? lecture.toLocalDateTime() : null);
        notification.setId(rs.getLong("id"));
        notification.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        long auteur = rs.getLong("cree_par");
        notification.setCreePar(rs.wasNull() ? null : auteur);
        return notification;
    }
}
