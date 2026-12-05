package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.repository.api.ActeCatalogueRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcActeCatalogueRepository implements ActeCatalogueRepository {
    @Override
    public List<Acte> listerTous() throws SQLException {
        return lister("SELECT * FROM consultation_module_acte ORDER BY actif DESC, categorie, libelle");
    }

    @Override
    public List<Acte> listerActifs() throws SQLException {
        return lister("SELECT * FROM consultation_module_acte WHERE actif = TRUE ORDER BY categorie, libelle");
    }

    @Override
    public Optional<Acte> trouverParId(long acteId) throws SQLException {
        String sql = "SELECT * FROM consultation_module_acte WHERE id = ?";
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, acteId);
            try (ResultSet results = statement.executeQuery()) {
                return results.next() ? Optional.of(mapper(results)) : Optional.empty();
            }
        }
    }

    @Override
    public Acte inserer(Acte acte) throws SQLException {
        String sql = """
                INSERT INTO consultation_module_acte (libelle, categorie, description, prix, actif)
                VALUES (?, ?, ?, ?, TRUE)
                """;
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, acte.getLibelle());
            statement.setString(2, acte.getCategorie());
            statement.setString(3, acte.getDescription());
            statement.setBigDecimal(4, acte.getPrix());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("La base de données n'a pas retourné l'identifiant de l'acte.");
                }
                return new Acte(keys.getLong(1), acte.getLibelle(), acte.getCategorie(),
                        acte.getDescription(), acte.getPrix(), true);
            }
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1062) {
                throw new SQLException("Un acte portant ce libellé existe déjà dans le catalogue.", ex);
            }
            throw ex;
        }
    }

    @Override
    public Acte modifier(Acte acte) throws SQLException {
        String sql = """
                UPDATE consultation_module_acte
                SET libelle = ?, categorie = ?, description = ?, prix = ?
                WHERE id = ?
                """;
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, acte.getLibelle());
            statement.setString(2, acte.getCategorie());
            statement.setString(3, acte.getDescription());
            statement.setBigDecimal(4, acte.getPrix());
            statement.setLong(5, acte.getId());
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Acte introuvable : " + acte.getId());
            }
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1062) {
                throw new SQLException("Un acte portant ce libellé existe déjà dans le catalogue.", ex);
            }
            throw ex;
        }
        return trouverParId(acte.getId()).orElseThrow(
                () -> new SQLException("Acte introuvable après modification : " + acte.getId()));
    }

    @Override
    public Acte changerDisponibilite(long acteId, boolean actif) throws SQLException {
        String sql = "UPDATE consultation_module_acte SET actif = ? WHERE id = ?";
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBoolean(1, actif);
            statement.setLong(2, acteId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Acte introuvable : " + acteId);
            }
        }
        return trouverParId(acteId).orElseThrow(
                () -> new SQLException("Acte introuvable après modification : " + acteId));
    }

    private List<Acte> lister(String sql) throws SQLException {
        List<Acte> actes = new ArrayList<>();
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                actes.add(mapper(results));
            }
        }
        return List.copyOf(actes);
    }

    private Acte mapper(ResultSet results) throws SQLException {
        return new Acte(results.getLong("id"), results.getString("libelle"),
                results.getString("categorie"), results.getString("description"),
                results.getBigDecimal("prix"), results.getBoolean("actif"));
    }
}
