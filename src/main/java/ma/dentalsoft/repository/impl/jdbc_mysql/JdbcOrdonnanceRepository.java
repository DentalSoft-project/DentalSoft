package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.Ordonnance;
import ma.dentalsoft.domain.Prescription;
import ma.dentalsoft.domain.StatutDocumentMedical;
import ma.dentalsoft.repository.api.OrdonnanceRepository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcOrdonnanceRepository implements OrdonnanceRepository {
    @Override
    public Ordonnance inserer(Connection connection, Ordonnance ordonnance) throws SQLException {
        long id;
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO ordonnance_module
                    (dossier_id, consultation_id, date_ordonnance, statut, cree_par)
                VALUES (?, ?, ?, ?, ?)
                """, Statement.RETURN_GENERATED_KEYS)) {
            binderEntete(statement, ordonnance, false);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("La base n'a pas retourné l'identifiant de l'ordonnance.");
                }
                id = keys.getLong(1);
            }
        }
        insererPrescriptions(connection, id, ordonnance.prescriptions());
        return trouverParId(connection, id)
                .orElseThrow(() -> new SQLException("Ordonnance introuvable après création : " + id));
    }

    @Override
    public Optional<Ordonnance> trouverParId(Connection connection, long ordonnanceId) throws SQLException {
        Ordonnance entete;
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, dossier_id, consultation_id, date_ordonnance, statut, motif_annulation,
                       cree_par, modifie_par
                FROM ordonnance_module WHERE id = ?
                """)) {
            statement.setLong(1, ordonnanceId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    return Optional.empty();
                }
                entete = new Ordonnance(
                        results.getLong("id"),
                        results.getLong("dossier_id"),
                        results.getLong("consultation_id"),
                        results.getDate("date_ordonnance").toLocalDate(),
                        StatutDocumentMedical.valueOf(results.getString("statut")),
                        results.getString("motif_annulation"),
                        nullableLong(results, "cree_par"),
                        nullableLong(results, "modifie_par"),
                        List.of()
                );
            }
        }
        return Optional.of(new Ordonnance(entete.id(), entete.dossierId(), entete.consultationId(),
                entete.dateOrdonnance(), entete.statut(), entete.motifAnnulation(), entete.creePar(),
                entete.modifiePar(), listerPrescriptions(connection, entete.id())));
    }

    @Override
    public List<Ordonnance> listerParDossier(Connection connection, long dossierId) throws SQLException {
        return lister(connection, "dossier_id", dossierId);
    }

    @Override
    public List<Ordonnance> listerParConsultation(Connection connection, long consultationId)
            throws SQLException {
        return lister(connection, "consultation_id", consultationId);
    }

    @Override
    public Ordonnance modifier(Connection connection, Ordonnance ordonnance) throws SQLException {
        verifierModifiable(connection, ordonnance.id());
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE ordonnance_module
                SET date_ordonnance = ?, modifie_par = ?,
                    date_derniere_modification = CURRENT_TIMESTAMP
                WHERE id = ? AND statut = 'ACTIF'
                """)) {
            statement.setDate(1, Date.valueOf(ordonnance.dateOrdonnance()));
            setNullableLong(statement, 2, ordonnance.modifiePar());
            statement.setLong(3, ordonnance.id());
            statement.executeUpdate();
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "DELETE FROM prescription_module WHERE ordonnance_id = ?")) {
            statement.setLong(1, ordonnance.id());
            statement.executeUpdate();
        }
        insererPrescriptions(connection, ordonnance.id(), ordonnance.prescriptions());
        return trouverParId(connection, ordonnance.id())
                .orElseThrow(() -> new SQLException("Ordonnance introuvable : " + ordonnance.id()));
    }

    @Override
    public Ordonnance annuler(Connection connection, long ordonnanceId, String motif, Long modifiePar)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE ordonnance_module
                SET statut = 'ANNULE', motif_annulation = ?, modifie_par = ?,
                    date_derniere_modification = CURRENT_TIMESTAMP
                WHERE id = ? AND statut = 'ACTIF'
                """)) {
            statement.setString(1, motif);
            setNullableLong(statement, 2, modifiePar);
            statement.setLong(3, ordonnanceId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Ordonnance introuvable ou déjà annulée : " + ordonnanceId);
            }
        }
        return trouverParId(connection, ordonnanceId)
                .orElseThrow(() -> new SQLException("Ordonnance introuvable : " + ordonnanceId));
    }

    private void binderEntete(PreparedStatement statement, Ordonnance ordonnance, boolean modification)
            throws SQLException {
        statement.setLong(1, ordonnance.dossierId());
        statement.setLong(2, ordonnance.consultationId());
        statement.setDate(3, Date.valueOf(ordonnance.dateOrdonnance()));
        statement.setString(4, ordonnance.statut().name());
        setNullableLong(statement, 5, modification ? ordonnance.modifiePar() : ordonnance.creePar());
    }

    private void insererPrescriptions(Connection connection, long ordonnanceId, List<Prescription> lignes)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO prescription_module
                    (ordonnance_id, medicament_id, nom_medicament_snapshot, forme_snapshot,
                     dosage_snapshot, posologie, quantite, duree_jours, instructions)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            for (Prescription ligne : lignes) {
                statement.setLong(1, ordonnanceId);
                statement.setLong(2, ligne.medicamentId());
                statement.setString(3, ligne.nomMedicament());
                statement.setString(4, ligne.forme());
                statement.setString(5, ligne.dosage());
                statement.setString(6, ligne.posologie());
                statement.setInt(7, ligne.quantite());
                statement.setInt(8, ligne.dureeJours());
                statement.setString(9, ligne.instructions());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private List<Prescription> listerPrescriptions(Connection connection, long ordonnanceId)
            throws SQLException {
        List<Prescription> lignes = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, medicament_id, nom_medicament_snapshot, forme_snapshot, dosage_snapshot,
                       posologie, quantite, duree_jours, instructions
                FROM prescription_module
                WHERE ordonnance_id = ?
                ORDER BY id
                """)) {
            statement.setLong(1, ordonnanceId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    lignes.add(new Prescription(results.getLong("id"), results.getLong("medicament_id"),
                            results.getString("nom_medicament_snapshot"), results.getString("forme_snapshot"),
                            results.getString("dosage_snapshot"), results.getString("posologie"),
                            results.getInt("quantite"), results.getInt("duree_jours"),
                            results.getString("instructions")));
                }
            }
        }
        return List.copyOf(lignes);
    }

    private List<Ordonnance> lister(Connection connection, String colonne, long valeur) throws SQLException {
        List<Long> ids = new ArrayList<>();
        String sql = "SELECT id FROM ordonnance_module WHERE " + colonne
                + " = ? ORDER BY date_ordonnance DESC, id DESC";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, valeur);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    ids.add(results.getLong(1));
                }
            }
        }
        List<Ordonnance> ordonnances = new ArrayList<>(ids.size());
        for (Long id : ids) {
            trouverParId(connection, id).ifPresent(ordonnances::add);
        }
        return List.copyOf(ordonnances);
    }

    private Long nullableLong(ResultSet results, String column) throws SQLException {
        long value = results.getLong(column);
        return results.wasNull() ? null : value;
    }

    private void verifierModifiable(Connection connection, long ordonnanceId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT statut FROM ordonnance_module WHERE id = ? FOR UPDATE")) {
            statement.setLong(1, ordonnanceId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next() || !"ACTIF".equals(results.getString(1))) {
                    throw new SQLException("Ordonnance introuvable ou déjà annulée : " + ordonnanceId);
                }
            }
        }
    }

    private void setNullableLong(PreparedStatement statement, int index, Long value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.BIGINT);
        } else {
            statement.setLong(index, value);
        }
    }
}
