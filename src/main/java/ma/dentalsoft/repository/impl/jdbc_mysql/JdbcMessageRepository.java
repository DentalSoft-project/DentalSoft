package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.ui.controllers.MessageController.DestinataireOption;
import ma.dentalsoft.ui.controllers.MessageController.MessageItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Repository JDBC pour la messagerie interne (`message_interne`). */
public class JdbcMessageRepository {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static volatile boolean tableVerifiee;

    private static void assurerTableExiste(Connection cn) throws SQLException {
        if (tableVerifiee) {
            return;
        }
        try (var st = cn.createStatement()) {
            st.execute("""
                    CREATE TABLE IF NOT EXISTS message_interne (
                        id                  BIGINT         NOT NULL AUTO_INCREMENT,
                        expediteur_id       BIGINT         NOT NULL,
                        destinataire_id     BIGINT         NOT NULL,
                        objet               VARCHAR(160)   NOT NULL,
                        contenu             TEXT           NOT NULL,
                        lu                  BOOLEAN        NOT NULL DEFAULT FALSE,
                        date_envoi          DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (id),
                        KEY idx_message_destinataire (destinataire_id, lu, date_envoi),
                        KEY idx_message_expediteur (expediteur_id, date_envoi)
                    ) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci
                    """);
            tableVerifiee = true;
        }
    }

    public int compterNonLus(Long userId) {
        if (userId == null) {
            return 0;
        }
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            assurerTableExiste(cn);
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT COUNT(*) FROM message_interne WHERE destinataire_id = ? AND lu = FALSE")) {
                ps.setLong(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            }
        } catch (SQLException ex) {
            return 0;
        }
    }

    public List<MessageItem> listerRecus(long userId) throws SQLException {
        List<MessageItem> list = new ArrayList<>();
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            assurerTableExiste(cn);
            try (PreparedStatement ps = cn.prepareStatement("""
                     SELECT m.id, m.expediteur_id, m.destinataire_id,
                            CONCAT(u.prenom, ' ', u.nom, ' (', r.libelle, ')') AS exp_nom,
                            m.objet, m.contenu, m.lu, m.date_envoi
                     FROM message_interne m
                     JOIN utilisateurs u ON u.id_utilisateur = m.expediteur_id
                     JOIN roles r ON r.id_role = u.id_role
                     WHERE m.destinataire_id = ?
                     ORDER BY m.date_envoi DESC
                     """)) {
                ps.setLong(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Timestamp ts = rs.getTimestamp("date_envoi");
                        list.add(new MessageItem(
                                rs.getLong("id"), rs.getLong("expediteur_id"), rs.getLong("destinataire_id"),
                                rs.getString("exp_nom"), rs.getString("objet"), rs.getString("contenu"),
                                rs.getBoolean("lu"), ts == null ? "—" : ts.toLocalDateTime().format(FMT)));
                    }
                }
            }
        }
        return list;
    }

    public List<MessageItem> listerEnvoyes(long userId) throws SQLException {
        List<MessageItem> list = new ArrayList<>();
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            assurerTableExiste(cn);
            try (PreparedStatement ps = cn.prepareStatement("""
                     SELECT m.id, m.expediteur_id, m.destinataire_id,
                            CONCAT(u.prenom, ' ', u.nom, ' (', r.libelle, ')') AS dest_nom,
                            m.objet, m.contenu, m.lu, m.date_envoi
                     FROM message_interne m
                     JOIN utilisateurs u ON u.id_utilisateur = m.destinataire_id
                     JOIN roles r ON r.id_role = u.id_role
                     WHERE m.expediteur_id = ?
                     ORDER BY m.date_envoi DESC
                     """)) {
                ps.setLong(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Timestamp ts = rs.getTimestamp("date_envoi");
                        list.add(new MessageItem(
                                rs.getLong("id"), rs.getLong("expediteur_id"), rs.getLong("destinataire_id"),
                                rs.getString("dest_nom"), rs.getString("objet"), rs.getString("contenu"),
                                rs.getBoolean("lu"), ts == null ? "—" : ts.toLocalDateTime().format(FMT)));
                    }
                }
            }
        }
        return list;
    }

    public List<DestinataireOption> listerDestinatairesActifs(long excluUserId) throws SQLException {
        List<DestinataireOption> list = new ArrayList<>();
        try (Connection cn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = cn.prepareStatement("""
                     SELECT u.id_utilisateur, CONCAT(u.prenom, ' ', u.nom, ' — ', r.libelle) AS lib
                     FROM utilisateurs u
                     JOIN roles r ON r.id_role = u.id_role
                     WHERE u.actif = TRUE AND u.id_utilisateur <> ?
                     ORDER BY u.nom, u.prenom
                     """)) {
            ps.setLong(1, excluUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new DestinataireOption(rs.getLong(1), rs.getString(2)));
                }
            }
        }
        return list;
    }

    public void envoyer(long expediteurId, long destinataireId, String objet, String contenu) throws SQLException {
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            assurerTableExiste(cn);
            try (PreparedStatement ps = cn.prepareStatement(
                    "INSERT INTO message_interne (expediteur_id, destinataire_id, objet, contenu) VALUES (?, ?, ?, ?)")) {
                ps.setLong(1, expediteurId);
                ps.setLong(2, destinataireId);
                ps.setString(3, objet);
                ps.setString(4, contenu);
                ps.executeUpdate();
            }
        }
    }

    public void marquerCommeLu(long messageId) throws SQLException {
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            assurerTableExiste(cn);
            try (PreparedStatement ps = cn.prepareStatement("UPDATE message_interne SET lu = TRUE WHERE id = ?")) {
                ps.setLong(1, messageId);
                ps.executeUpdate();
            }
        }
    }

    public void supprimer(long messageId) throws SQLException {
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            assurerTableExiste(cn);
            try (PreparedStatement ps = cn.prepareStatement("DELETE FROM message_interne WHERE id = ?")) {
                ps.setLong(1, messageId);
                ps.executeUpdate();
            }
        }
    }
}
