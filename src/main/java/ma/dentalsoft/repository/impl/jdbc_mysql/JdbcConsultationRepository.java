package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.StatutConsultation;
import ma.dentalsoft.repository.api.ConsultationRepository;
import ma.dentalsoft.repository.jdbc.RowMappers;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.Optional;

public class JdbcConsultationRepository implements ConsultationRepository {

    private static final String SQL_INSERT = """
            INSERT INTO consultation
                (dossier_id, medecin_id, rdv_id, observation, statut, cree_par)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private static final String SQL_PAR_RDV = """
            SELECT id, dossier_id, medecin_id, rdv_id, date_consultation, observation, statut
            FROM consultation
            WHERE rdv_id = ?
            """;

    private static final String SQL_SUSPENDUE_PAR_DOSSIER = """
            SELECT id, dossier_id, medecin_id, rdv_id, date_consultation, observation, statut
            FROM consultation
            WHERE dossier_id = ? AND statut = 'SUSPENDUE'
            ORDER BY date_consultation DESC
            LIMIT 1
            """;

    private static final String SQL_SUSPENDRE = """
            UPDATE consultation
            SET statut = 'SUSPENDUE', date_derniere_modification = CURRENT_TIMESTAMP
            WHERE id = ? AND statut = 'EN_COURS'
            """;

    private static final String SQL_REPRENDRE = """
            UPDATE consultation
            SET rdv_id = ?, statut = 'EN_COURS',
                date_derniere_modification = CURRENT_TIMESTAMP
            WHERE id = ? AND statut = 'SUSPENDUE'
            """;

    @Override
    public Consultation inserer(Connection connection, Consultation consultation) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, consultation.getDossierId());
            ps.setLong(2, consultation.getMedecinId());
            if (consultation.getRdvId() == null) {
                ps.setNull(3, Types.BIGINT);
            } else {
                ps.setLong(3, consultation.getRdvId());
            }
            ps.setString(4, consultation.getObservation());
            ps.setString(5, StatutConsultation.EN_COURS.name());
            ps.setNull(6, Types.BIGINT);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    consultation.setId(keys.getLong(1));
                }
            }
        }
        return consultation;
    }

    @Override
    public Optional<Consultation> trouverParRdv(Connection connection, long rdvId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SQL_PAR_RDV)) {
            ps.setLong(1, rdvId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(RowMappers.toConsultation(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Consultation> trouverSuspendueParDossier(Connection connection, long dossierId)
            throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SQL_SUSPENDUE_PAR_DOSSIER)) {
            ps.setLong(1, dossierId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(RowMappers.toConsultation(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Consultation suspendre(Connection connection, long consultationId) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SQL_SUSPENDRE)) {
            ps.setLong(1, consultationId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("La consultation " + consultationId
                        + " n'est pas en cours et ne peut pas être suspendue.");
            }
        }
        Consultation consultation = new Consultation(null, null, null);
        consultation.setId(consultationId);
        consultation.setStatut(StatutConsultation.SUSPENDUE.name());
        return consultation;
    }

    @Override
    public Consultation reprendre(Connection connection, long consultationId, long prochainRdvId)
            throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SQL_REPRENDRE)) {
            ps.setLong(1, prochainRdvId);
            ps.setLong(2, consultationId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("La consultation " + consultationId
                        + " n'est pas suspendue ou le prochain RDV est invalide.");
            }
        }
        Consultation consultation = new Consultation(null, null, prochainRdvId);
        consultation.setId(consultationId);
        consultation.setStatut(StatutConsultation.EN_COURS.name());
        return consultation;
    }
}
