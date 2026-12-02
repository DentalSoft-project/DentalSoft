package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.OrdonnanceMedicament;
import ma.dentalsoft.repository.api.OrdonnanceMedicamentRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcOrdonnanceMedicamentRepository implements OrdonnanceMedicamentRepository {
    @Override
    public List<OrdonnanceMedicament> lister(Connection connection, boolean actifsSeulement) throws SQLException {
        String sql = """
                SELECT id, nom, forme, dosage, description, actif
                FROM medicament_module
                """ + (actifsSeulement ? " WHERE actif = TRUE" : "")
                + " ORDER BY actif DESC, nom, forme, dosage";
        List<OrdonnanceMedicament> medicaments = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                medicaments.add(mapper(results));
            }
        }
        return List.copyOf(medicaments);
    }

    @Override
    public Optional<OrdonnanceMedicament> trouverParId(Connection connection, long medicamentId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, nom, forme, dosage, description, actif
                FROM medicament_module WHERE id = ?
                """)) {
            statement.setLong(1, medicamentId);
            try (ResultSet results = statement.executeQuery()) {
                return results.next() ? Optional.of(mapper(results)) : Optional.empty();
            }
        }
    }

    @Override
    public boolean existeEquivalent(
            Connection connection, String nom, String forme, String dosage, Long idExclu
    ) throws SQLException {
        String sql = """
                SELECT 1 FROM medicament_module
                WHERE nom = ? AND forme = ? AND dosage = ?
                """ + (idExclu == null ? "" : " AND id <> ?");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nom);
            statement.setString(2, forme);
            statement.setString(3, dosage);
            if (idExclu != null) {
                statement.setLong(4, idExclu);
            }
            try (ResultSet results = statement.executeQuery()) {
                return results.next();
            }
        }
    }

    @Override
    public OrdonnanceMedicament inserer(Connection connection, OrdonnanceMedicament medicament)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO medicament_module (nom, forme, dosage, description, actif)
                VALUES (?, ?, ?, ?, TRUE)
                """, Statement.RETURN_GENERATED_KEYS)) {
            binder(statement, medicament);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("La base n'a pas retourné l'identifiant du médicament.");
                }
                return new OrdonnanceMedicament(keys.getLong(1), medicament.nom(), medicament.forme(),
                        medicament.dosage(), medicament.description(), true);
            }
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1062) {
                throw new SQLException("Ce médicament existe déjà dans le catalogue.", ex);
            }
            throw ex;
        }
    }

    @Override
    public OrdonnanceMedicament modifier(Connection connection, OrdonnanceMedicament medicament)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE medicament_module
                SET nom = ?, forme = ?, dosage = ?, description = ?,
                    date_derniere_modification = CURRENT_TIMESTAMP
                WHERE id = ?
                """)) {
            binder(statement, medicament);
            statement.setLong(5, medicament.id());
            statement.executeUpdate();
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1062) {
                throw new SQLException("Ce médicament existe déjà dans le catalogue.", ex);
            }
            throw ex;
        }
        return trouverParId(connection, medicament.id())
                .orElseThrow(() -> new SQLException("Médicament introuvable : " + medicament.id()));
    }

    @Override
    public OrdonnanceMedicament changerDisponibilite(Connection connection, long medicamentId, boolean actif)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE medicament_module
                SET actif = ?, date_derniere_modification = CURRENT_TIMESTAMP
                WHERE id = ?
                """)) {
            statement.setBoolean(1, actif);
            statement.setLong(2, medicamentId);
            if (statement.executeUpdate() == 0 && trouverParId(connection, medicamentId).isEmpty()) {
                throw new SQLException("Médicament introuvable : " + medicamentId);
            }
        }
        return trouverParId(connection, medicamentId)
                .orElseThrow(() -> new SQLException("Médicament introuvable : " + medicamentId));
    }

    private void binder(PreparedStatement statement, OrdonnanceMedicament medicament) throws SQLException {
        statement.setString(1, medicament.nom());
        statement.setString(2, medicament.forme());
        statement.setString(3, medicament.dosage());
        statement.setString(4, medicament.description());
    }

    private OrdonnanceMedicament mapper(ResultSet results) throws SQLException {
        return new OrdonnanceMedicament(results.getLong("id"), results.getString("nom"),
                results.getString("forme"), results.getString("dosage"),
                results.getString("description"), results.getBoolean("actif"));
    }
}
