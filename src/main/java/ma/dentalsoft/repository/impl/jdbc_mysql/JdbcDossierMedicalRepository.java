package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.DossierMedical;
import ma.dentalsoft.repository.api.DossierMedicalRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Optional;

public class JdbcDossierMedicalRepository implements DossierMedicalRepository {

    private static final String SQL_INSERT = """
            INSERT INTO dossier_medical (patient_id, observations_cliniques, cree_par)
            VALUES (?, ?, ?)
            """;

    private static final String SQL_PAR_PATIENT = """
            SELECT id, patient_id, observations_cliniques, date_creation,
                   date_derniere_modification, cree_par, modifie_par
            FROM dossier_medical
            WHERE patient_id = ?
            """;

    private static final String SQL_PAR_PATIENT_SANS_OBS = """
            SELECT id, patient_id, date_creation,
                   date_derniere_modification, cree_par, modifie_par
            FROM dossier_medical
            WHERE patient_id = ?
            """;

    private static final String SQL_UPDATE = """
            UPDATE dossier_medical
            SET observations_cliniques = ?, date_derniere_modification = CURRENT_TIMESTAMP,
                modifie_par = ?
            WHERE id = ?
            """;

    @Override
    public DossierMedical inserer(Connection connection, DossierMedical dossier) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, dossier.getPatientId());
            ps.setString(2, dossier.getObservationsCliniques());
            if (dossier.getCreePar() == null) {
                ps.setNull(3, Types.BIGINT);
            } else {
                ps.setLong(3, dossier.getCreePar());
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    dossier.setId(keys.getLong(1));
                }
            }
        }
        return dossier;
    }

    @Override
    public Optional<DossierMedical> trouverParPatientId(Connection connection, long patientId)
            throws SQLException {
        try {
            return lireParPatient(connection, patientId, true);
        } catch (SQLException e) {
            // Compatibilité avec une base locale créée avant l'ajout de observations_cliniques
            if (e.getErrorCode() == 1054 || "42S22".equals(e.getSQLState())) {
                return lireParPatient(connection, patientId, false);
            }
            throw e;
        }
    }

    @Override
    public Optional<Long> trouverPatientIdParDossierId(Connection connection, long dossierId)
            throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT patient_id FROM dossier_medical WHERE id = ?")) {
            ps.setLong(1, dossierId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getLong("patient_id")) : Optional.empty();
            }
        }
    }

    private Optional<DossierMedical> lireParPatient(Connection connection, long patientId, boolean avecObservations)
            throws SQLException {
        String sql = avecObservations ? SQL_PAR_PATIENT : SQL_PAR_PATIENT_SANS_OBS;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                DossierMedical dossier = new DossierMedical(
                        rs.getLong("patient_id"),
                        avecObservations ? rs.getString("observations_cliniques") : null
                );
                dossier.setId(rs.getLong("id"));
                Timestamp creation = rs.getTimestamp("date_creation");
                if (creation != null) dossier.setDateCreation(creation.toLocalDateTime());
                Timestamp modification = rs.getTimestamp("date_derniere_modification");
                if (modification != null) dossier.setDateDerniereModification(modification.toLocalDateTime());
                long creePar = rs.getLong("cree_par");
                dossier.setCreePar(rs.wasNull() ? null : creePar);
                long modifiePar = rs.getLong("modifie_par");
                dossier.setModifiePar(rs.wasNull() ? null : modifiePar);
                return Optional.of(dossier);
            }
        }
    }

    @Override
    public DossierMedical mettreAJour(Connection connection, DossierMedical dossier) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SQL_UPDATE)) {
            ps.setString(1, dossier.getObservationsCliniques());
            if (dossier.getModifiePar() == null) {
                ps.setNull(2, Types.BIGINT);
            } else {
                ps.setLong(2, dossier.getModifiePar());
            }
            ps.setLong(3, dossier.getId());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Dossier médical introuvable : " + dossier.getId());
            }
        }
        return dossier;
    }

}
