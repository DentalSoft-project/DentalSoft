package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Assurance;
import ma.dentalsoft.dto.AssuranceDTO;
import ma.dentalsoft.repository.api.AssuranceRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcAssuranceRepository implements AssuranceRepository {
    private static final String COLS = "id, libelle, taux_remboursement, " + JdbcSupport.AUDIT_COLS;

    @Override
    public List<AssuranceDTO> listerToutes(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id, libelle FROM assurance ORDER BY libelle");
             ResultSet results = statement.executeQuery()) {
            List<AssuranceDTO> assurances = new ArrayList<>();
            while (results.next()) {
                assurances.add(new AssuranceDTO(results.getLong("id"), results.getString("libelle")));
            }
            return assurances;
        }
    }

    @Override
    public Optional<Assurance> findById(Long id) {
        String sql = "SELECT " + COLS + " FROM assurance WHERE id = ?";
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet results = statement.executeQuery()) {
                return results.next() ? Optional.of(map(results)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Lecture de l'assurance impossible", ex);
        }
    }

    @Override
    public List<Assurance> findAll() {
        String sql = "SELECT " + COLS + " FROM assurance ORDER BY libelle";
        List<Assurance> assurances = new ArrayList<>();
        try (Connection connection = JdbcConnectionFactory.getConnection();
             Statement statement = connection.createStatement();
             ResultSet results = statement.executeQuery(sql)) {
            while (results.next()) {
                assurances.add(map(results));
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Lecture des assurances impossible", ex);
        }
        return assurances;
    }

    @Override
    public void save(Assurance assurance) {
        String sql = "INSERT INTO assurance (libelle, taux_remboursement, cree_par) VALUES (?, ?, ?)";
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, assurance.getLibelle());
            statement.setBigDecimal(2, assurance.getTauxRemboursement());
            JdbcSupport.setNullableLong(statement, 3, assurance.getCreePar());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    assurance.setId(keys.getLong(1));
                }
            }
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new IllegalStateException(
                    "Une assurance « " + assurance.getLibelle() + " » existe déjà.", ex);
        } catch (SQLException ex) {
            throw new IllegalStateException("Ajout de l'assurance impossible", ex);
        }
    }

    @Override
    public void update(Assurance assurance) {
        String sql = "UPDATE assurance SET libelle = ?, taux_remboursement = ?, "
                + "date_derniere_modification = CURRENT_TIMESTAMP, modifie_par = ? WHERE id = ?";
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, assurance.getLibelle());
            statement.setBigDecimal(2, assurance.getTauxRemboursement());
            JdbcSupport.setNullableLong(statement, 3, assurance.getModifiePar());
            statement.setLong(4, assurance.getId());
            statement.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new IllegalStateException(
                    "Une assurance « " + assurance.getLibelle() + " » existe déjà.", ex);
        } catch (SQLException ex) {
            throw new IllegalStateException("Modification de l'assurance impossible", ex);
        }
    }

    @Override
    public void delete(Long id) {
        String sql = "DELETE FROM assurance WHERE id = ?";
        try (Connection connection = JdbcConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new IllegalStateException(
                    "Suppression impossible : cette assurance est déjà utilisée.", ex);
        } catch (SQLException ex) {
            throw new IllegalStateException("Suppression de l'assurance impossible", ex);
        }
    }

    private Assurance map(ResultSet results) throws SQLException {
        Assurance assurance = new Assurance();
        JdbcSupport.mapBase(results, assurance);
        assurance.setLibelle(results.getString("libelle"));
        assurance.setTauxRemboursement(results.getBigDecimal("taux_remboursement"));
        return assurance;
    }
}
