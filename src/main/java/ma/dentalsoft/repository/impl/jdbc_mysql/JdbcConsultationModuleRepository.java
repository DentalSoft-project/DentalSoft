package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.Intervention;
import ma.dentalsoft.repository.api.ConsultationModuleRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcConsultationModuleRepository implements ConsultationModuleRepository {
    @Override
    public Consultation inserer(Consultation consultation) throws SQLException {
        String sql = """
                INSERT INTO consultation_module
                    (dossier_id, medecin_id, rdv_id, date_consultation, observation, statut)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, consultation.getDossierId());
            statement.setLong(2, consultation.getMedecinId());
            setNullableLong(statement, 3, consultation.getRdvId());
            statement.setTimestamp(4, Timestamp.valueOf(consultation.getDateConsultation()));
            statement.setString(5, consultation.getObservation());
            statement.setString(6, consultation.getStatut());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("La base de données n'a pas retourné l'identifiant de consultation.");
                }
                consultation.setId(keys.getLong(1));
            }
        } catch (SQLException ex) {
            if (consultation.getRdvId() != null && ex.getErrorCode() == 1062) {
                throw new SQLException("Une consultation est déjà associée à ce rendez-vous.", ex);
            }
            throw ex;
        }
        return consultation;
    }

    @Override
    public Optional<Consultation> trouverParId(long consultationId) throws SQLException {
        return trouver("SELECT * FROM consultation_module WHERE id = ?", consultationId);
    }

    @Override
    public Optional<Consultation> trouverParRdv(long rdvId) throws SQLException {
        return trouver("SELECT * FROM consultation_module WHERE rdv_id = ?", rdvId);
    }

    @Override
    public List<Consultation> listerParDossier(long dossierId) throws SQLException {
        String sql = """
                SELECT * FROM consultation_module
                WHERE dossier_id = ?
                ORDER BY date_consultation DESC, id DESC
                """;
        List<Consultation> result = new ArrayList<>();
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, dossierId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    result.add(mapperConsultation(results));
                }
            }
        }
        return List.copyOf(result);
    }

    @Override
    public Consultation changerStatut(long consultationId, String statut, String... statutsAutorises)
            throws SQLException {
        String placeholders = String.join(", ", java.util.Collections.nCopies(statutsAutorises.length, "?"));
        String sql = "UPDATE consultation_module SET statut = ? WHERE id = ? AND statut IN ("
                + placeholders + ")";
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, statut);
            statement.setLong(2, consultationId);
            for (int index = 0; index < statutsAutorises.length; index++) {
                statement.setString(index + 3, statutsAutorises[index]);
            }
            if (statement.executeUpdate() != 1) {
                throw new SQLException("La consultation n'est plus dans un état permettant cette action.");
            }
        }
        return trouverParId(consultationId).orElseThrow(
                () -> new SQLException("Consultation introuvable après modification : " + consultationId));
    }

    @Override
    public Consultation reprendre(long consultationId, long prochainRdvId) throws SQLException {
        String sql = """
                UPDATE consultation_module
                SET rdv_id = ?, statut = 'EN_COURS'
                WHERE id = ? AND statut = 'SUSPENDUE'
                """;
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, prochainRdvId);
            statement.setLong(2, consultationId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("La consultation n'est pas suspendue ou le rendez-vous est déjà utilisé.");
            }
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1062) {
                throw new SQLException("Ce rendez-vous est déjà associé à une autre consultation.", ex);
            }
            throw ex;
        }
        return trouverParId(consultationId).orElseThrow(
                () -> new SQLException("Consultation introuvable après reprise : " + consultationId));
    }

    @Override
    public Consultation enregistrerObservation(long consultationId, String observation) throws SQLException {
        String sql = """
                UPDATE consultation_module
                SET observation = ?
                WHERE id = ? AND statut IN ('EN_COURS', 'SUSPENDUE')
                """;
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, observation);
            statement.setLong(2, consultationId);
            int lignesModifiees = statement.executeUpdate();
            if (lignesModifiees != 1) {
                Consultation consultation = trouverParId(consultationId)
                        .orElseThrow(() -> new SQLException("Consultation introuvable : " + consultationId));
                if (!"EN_COURS".equals(consultation.getStatut())
                        && !"SUSPENDUE".equals(consultation.getStatut())) {
                    throw new SQLException("L'observation ne peut être modifiée que pour une consultation ouverte.");
                }
            }
        }
        return trouverParId(consultationId).orElseThrow(
                () -> new SQLException("Consultation introuvable après modification : " + consultationId));
    }

    @Override
    public Intervention insererIntervention(Intervention intervention) throws SQLException {
        String sql = """
                INSERT INTO consultation_module_intervention
                    (id_consultation, id_acte, libelle_acte_snapshot, dent, quantite, prix_unitaire)
                SELECT c.id, a.id, a.libelle, ?, ?, COALESCE(?, a.prix)
                FROM consultation_module c
                JOIN consultation_module_acte a ON a.id = ?
                WHERE c.id = ? AND c.statut = 'EN_COURS' AND a.actif = TRUE
                """;
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, intervention.getDent());
            statement.setInt(2, intervention.getQuantite());
            if (intervention.getPrixUnitaire() == null) {
                statement.setNull(3, Types.DECIMAL);
            } else {
                statement.setBigDecimal(3, intervention.getPrixUnitaire());
            }
            statement.setLong(4, intervention.getActeId());
            statement.setLong(5, intervention.getConsultationId());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Consultation inactive ou acte absent/inactif du catalogue.");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("La base de données n'a pas retourné l'identifiant d'intervention.");
                }
                intervention.setId(keys.getLong(1));
            }
        }
        return intervention;
    }

    @Override
    public Intervention modifierIntervention(long consultationId, long interventionId, String dent, int quantite)
            throws SQLException {
        return modifierIntervention(consultationId, interventionId, dent, quantite, null);
    }

    @Override
    public Intervention modifierIntervention(
            long consultationId, long interventionId, String dent, int quantite, BigDecimal prixUnitaire)
            throws SQLException {
        String sql = prixUnitaire == null
                ? """
                  UPDATE consultation_module_intervention i
                  JOIN consultation_module c ON c.id = i.id_consultation
                  SET i.dent = ?, i.quantite = ?
                  WHERE i.id_intervention = ? AND i.id_consultation = ? AND c.statut = 'EN_COURS'
                  """
                : """
                  UPDATE consultation_module_intervention i
                  JOIN consultation_module c ON c.id = i.id_consultation
                  SET i.dent = ?, i.quantite = ?, i.prix_unitaire = ?
                  WHERE i.id_intervention = ? AND i.id_consultation = ? AND c.statut = 'EN_COURS'
                  """;
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            if (dent == null || dent.isBlank()) {
                statement.setNull(1, Types.VARCHAR);
            } else {
                statement.setString(1, dent.trim());
            }
            statement.setInt(2, quantite);
            if (prixUnitaire == null) {
                statement.setLong(3, interventionId);
                statement.setLong(4, consultationId);
            } else {
                statement.setBigDecimal(3, prixUnitaire);
                statement.setLong(4, interventionId);
                statement.setLong(5, consultationId);
            }
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Intervention introuvable ou consultation verrouillée.");
            }
        }
        return listerInterventions(consultationId).stream()
                .filter(item -> Long.valueOf(interventionId).equals(item.getId()))
                .findFirst()
                .orElseThrow(() -> new SQLException("Intervention introuvable après modification."));
    }

    @Override
    public void supprimerIntervention(long consultationId, long interventionId) throws SQLException {
        String sql = """
                DELETE i
                FROM consultation_module_intervention i
                JOIN consultation_module c ON c.id = i.id_consultation
                WHERE i.id_intervention = ? AND i.id_consultation = ? AND c.statut = 'EN_COURS'
                """;
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, interventionId);
            statement.setLong(2, consultationId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Intervention introuvable ou consultation verrouillée.");
            }
        }
    }

    @Override
    public List<Intervention> listerInterventions(long consultationId) throws SQLException {
        String sql = """
                SELECT id_intervention, id_consultation, id_acte, libelle_acte_snapshot,
                       dent, quantite, prix_unitaire
                FROM consultation_module_intervention
                WHERE id_consultation = ?
                ORDER BY id_intervention
                """;
        List<Intervention> interventions = new ArrayList<>();
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, consultationId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    interventions.add(new Intervention(
                            results.getLong("id_consultation"),
                            results.getLong("id_acte"),
                            results.getString("libelle_acte_snapshot"),
                            results.getString("dent"),
                            results.getInt("quantite"),
                            results.getBigDecimal("prix_unitaire")
                    ));
                    interventions.get(interventions.size() - 1).setId(results.getLong("id_intervention"));
                }
            }
        }
        return List.copyOf(interventions);
    }

    @Override
    public BigDecimal calculerTotal(long consultationId) throws SQLException {
        String sql = """
                SELECT COALESCE(SUM(quantite * prix_unitaire), 0)
                FROM consultation_module_intervention
                WHERE id_consultation = ?
                """;
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, consultationId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    return BigDecimal.ZERO;
                }
                return results.getBigDecimal(1);
            }
        }
    }

    @Override
    public Optional<String> trouverStatutRdv(long rdvId) throws SQLException {
        String sql = "SELECT statut FROM rdv WHERE id = ?";
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, rdvId);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.ofNullable(rs.getString("statut")) : Optional.empty();
            }
        }
    }

    private Optional<Consultation> trouver(String sql, long valeur) throws SQLException {
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, valeur);
            try (ResultSet results = statement.executeQuery()) {
                return results.next() ? Optional.of(mapperConsultation(results)) : Optional.empty();
            }
        }
    }

    private Consultation mapperConsultation(ResultSet results) throws SQLException {
        Consultation consultation = new Consultation(
                results.getLong("dossier_id"),
                results.getLong("medecin_id"),
                getNullableLong(results, "rdv_id")
        );
        consultation.setId(results.getLong("id"));
        Timestamp date = results.getTimestamp("date_consultation");
        consultation.setDateConsultation(date == null ? null : date.toLocalDateTime());
        consultation.setObservation(results.getString("observation"));
        consultation.setStatut(results.getString("statut"));
        return consultation;
    }

    private Long getNullableLong(ResultSet results, String column) throws SQLException {
        long value = results.getLong(column);
        return results.wasNull() ? null : value;
    }

    private void setNullableLong(PreparedStatement statement, int index, Long value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.BIGINT);
        } else {
            statement.setLong(index, value);
        }
    }
}
