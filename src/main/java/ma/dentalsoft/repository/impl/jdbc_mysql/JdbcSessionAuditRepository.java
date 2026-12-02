package ma.dentalsoft.repository.impl.jdbc_mysql;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import ma.dentalsoft.domain.ActiveSession;
import ma.dentalsoft.domain.AuditAction;
import ma.dentalsoft.domain.AuditEvent;
import ma.dentalsoft.repository.api.SessionAuditRepository;
import ma.dentalsoft.shared.RepositoryException;

/** Persistance JDBC des sessions et écriture append-only du journal d'audit. */
public final class JdbcSessionAuditRepository implements SessionAuditRepository {

    private final Connection connection;
    private final Duration dureeInactivite;

    public JdbcSessionAuditRepository(Connection connection) {
        this(connection, Duration.ofMinutes(
                Long.getLong("dentalsoft.session.timeoutMinutes", 15L)));
    }

    public JdbcSessionAuditRepository(Connection connection, Duration dureeInactivite) {
        this.connection = Objects.requireNonNull(connection, "connection");
        this.dureeInactivite = Objects.requireNonNull(dureeInactivite, "dureeInactivite");
        if (dureeInactivite.isZero() || dureeInactivite.isNegative()
                || dureeInactivite.toSeconds() == 0) {
            throw new IllegalArgumentException("La durée d'inactivité doit être positive.");
        }
    }

    @Override
    public synchronized long ouvrirSession(Long utilisateurId) {
        if (utilisateurId == null) {
            throw new IllegalArgumentException("L'utilisateur est obligatoire.");
        }
        return dansTransaction(() -> {
            long idSession;
            try (var statement = connection.prepareStatement("""
                    INSERT INTO session_utilisateur
                        (utilisateur_id, debut, derniere_activite, expiration, etat)
                    VALUES (?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP,
                            DATE_ADD(CURRENT_TIMESTAMP, INTERVAL ? SECOND), 'ACTIVE')
                    """, Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, utilisateurId);
                statement.setLong(2, dureeInactivite.toSeconds());
                statement.executeUpdate();
                try (var keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new RepositoryException("Impossible d'ouvrir la session.");
                    }
                    idSession = keys.getLong(1);
                }
            }
            insererAudit(utilisateurId, AuditAction.CONNEXION);
            return idSession;
        });
    }

    @Override
    public synchronized boolean fermerSession(
            Long idSession, Long utilisateurId, String etat, AuditAction action) {
        if (idSession == null || utilisateurId == null
                || (!"FERMEE".equals(etat) && !"EXPIREE".equals(etat)) || action == null) {
            throw new IllegalArgumentException("Les données de fermeture de session sont invalides.");
        }
        return dansTransaction(() -> {
            try (var statement = connection.prepareStatement("""
                    UPDATE session_utilisateur
                    SET etat = ?, derniere_activite = CURRENT_TIMESTAMP
                    WHERE id_session = ? AND utilisateur_id = ? AND etat = 'ACTIVE'
                    """)) {
                statement.setString(1, etat);
                statement.setLong(2, idSession);
                statement.setLong(3, utilisateurId);
                if (statement.executeUpdate() != 1) {
                    return false;
                }
            }
            insererAudit(utilisateurId, action);
            return true;
        });
    }

    @Override
    public synchronized void toucherSession(Long idSession, Long utilisateurId) {
        try (var statement = connection.prepareStatement("""
                UPDATE session_utilisateur
                SET derniere_activite = CURRENT_TIMESTAMP,
                    expiration = DATE_ADD(CURRENT_TIMESTAMP, INTERVAL ? SECOND)
                WHERE id_session = ? AND utilisateur_id = ? AND etat = 'ACTIVE'
                """)) {
            statement.setLong(1, dureeInactivite.toSeconds());
            statement.setObject(2, idSession);
            statement.setObject(3, utilisateurId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("Impossible d'enregistrer l'activité de la session.", e);
        }
    }

    @Override
    public synchronized boolean fermerSessionParAdmin(Long idSession, Long administrateurId) {
        if (idSession == null || administrateurId == null) {
            throw new IllegalArgumentException("La session et l'administrateur sont obligatoires.");
        }
        return dansTransaction(() -> {
            try (var statement = connection.prepareStatement("""
                    UPDATE session_utilisateur
                    SET etat = 'FERMEE_ADMIN', derniere_activite = CURRENT_TIMESTAMP
                    WHERE id_session = ? AND etat = 'ACTIVE'
                    """)) {
                statement.setLong(1, idSession);
                if (statement.executeUpdate() != 1) {
                    return false;
                }
            }
            insererAudit(administrateurId, AuditAction.SESSION_FERMEE_ADMIN);
            return true;
        });
    }

    @Override
    public synchronized List<AuditEvent> historiqueConnexions(Long utilisateurId) {
        if (utilisateurId == null) {
            throw new IllegalArgumentException("L'utilisateur est obligatoire.");
        }
        var resultats = new ArrayList<AuditEvent>();
        try (var statement = connection.prepareStatement("""
                SELECT horodatage, utilisateur_id, action, ressource, detail
                FROM journal_audit
                WHERE utilisateur_id = ?
                  AND action IN ('CONNEXION', 'DECONNEXION', 'SESSION_EXPIREE',
                                 'SESSION_FERMEE_ADMIN')
                ORDER BY horodatage DESC, id_audit DESC
                """)) {
            statement.setLong(1, utilisateurId);
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    resultats.add(mapperAudit(rows));
                }
            }
            return resultats;
        } catch (SQLException e) {
            throw new RepositoryException("Impossible de lire l'historique des connexions.", e);
        }
    }

    @Override
    public synchronized List<AuditEvent> journalAudit() {
        var resultats = new ArrayList<AuditEvent>();
        try (var statement = connection.prepareStatement("""
                SELECT horodatage, utilisateur_id, action, ressource, detail
                FROM journal_audit
                ORDER BY horodatage DESC, id_audit DESC
                """);
             var rows = statement.executeQuery()) {
            while (rows.next()) {
                resultats.add(mapperAudit(rows));
            }
            return resultats;
        } catch (SQLException e) {
            throw new RepositoryException("Impossible de lire le journal d'audit.", e);
        }
    }

    @Override
    public synchronized List<ActiveSession> sessionsActives() {
        var resultats = new ArrayList<ActiveSession>();
        try (var statement = connection.prepareStatement("""
                SELECT s.id_session, CONCAT(u.prenom, ' ', u.nom) AS nom,
                       r.libelle AS role, s.debut, s.derniere_activite, s.expiration,
                       TIMESTAMPDIFF(SECOND, s.debut, CURRENT_TIMESTAMP) AS duree_secondes
                FROM session_utilisateur s
                JOIN utilisateurs u ON u.id_utilisateur = s.utilisateur_id
                JOIN roles r ON r.id_role = u.id_role
                WHERE s.etat = 'ACTIVE' AND s.expiration > CURRENT_TIMESTAMP
                ORDER BY s.debut DESC, s.id_session DESC
                """);
             var rows = statement.executeQuery()) {
            while (rows.next()) {
                resultats.add(new ActiveSession(
                        rows.getLong("id_session"),
                        rows.getString("nom"),
                        rows.getString("role"),
                        localDateTime(rows, "debut"),
                        localDateTime(rows, "derniere_activite"),
                        localDateTime(rows, "expiration"),
                        rows.getLong("duree_secondes")));
            }
            return resultats;
        } catch (SQLException e) {
            throw new RepositoryException("Impossible de lire les sessions actives.", e);
        }
    }

    @Override
    public synchronized void enregistrerAudit(Long utilisateurId, AuditAction action) {
        if (action == null) {
            throw new IllegalArgumentException("L'action d'audit est obligatoire.");
        }
        try {
            insererAudit(utilisateurId, action);
        } catch (SQLException e) {
            throw new RepositoryException("Impossible d'enregistrer l'événement d'audit.", e);
        }
    }

    private void insererAudit(Long utilisateurId, AuditAction action) throws SQLException {
        try (var statement = connection.prepareStatement("""
                INSERT INTO journal_audit (horodatage, utilisateur_id, action, ressource, detail)
                VALUES (CURRENT_TIMESTAMP, ?, ?, ?, ?)
                """)) {
            statement.setObject(1, utilisateurId);
            statement.setString(2, action.getCode());
            statement.setString(3, action.getRessource());
            statement.setString(4, action.getDetail());
            statement.executeUpdate();
        }
    }

    private AuditEvent mapperAudit(ResultSet rows) throws SQLException {
        long id = rows.getLong("utilisateur_id");
        Long utilisateurId = rows.wasNull() ? null : id;
        var horodatage = localDateTime(rows, "horodatage");
        return new AuditEvent(horodatage, utilisateurId,
                rows.getString("action"), rows.getString("ressource"), rows.getString("detail"));
    }

    private LocalDateTime localDateTime(ResultSet rows, String column) throws SQLException {
        Timestamp value = rows.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }

    private <T> T dansTransaction(Operation<T> operation) {
        try {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                T resultat = operation.executer();
                connection.commit();
                return resultat;
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                if (e instanceof RuntimeException runtime) {
                    throw runtime;
                }
                throw new RepositoryException("Échec de l'opération sur la session.", e);
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Impossible de gérer la transaction de session.", e);
        }
    }

    @FunctionalInterface
    private interface Operation<T> {
        T executer() throws SQLException;
    }
}
