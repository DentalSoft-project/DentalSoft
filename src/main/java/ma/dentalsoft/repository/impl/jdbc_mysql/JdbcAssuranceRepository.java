package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Assurance;
import ma.dentalsoft.repository.api.AssuranceRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcAssuranceRepository implements AssuranceRepository {

    private static final String COLS = "id, libelle, taux_remboursement, " + JdbcSupport.AUDIT_COLS;

    @Override
    public Optional<Assurance> findById(Long id) {
        String sql = "SELECT " + COLS + " FROM assurance WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Lecture de l'assurance impossible", e);
        }
    }

    @Override
    public List<Assurance> findAll() {
        String sql = "SELECT " + COLS + " FROM assurance ORDER BY libelle";
        List<Assurance> list = new ArrayList<>();
        try (Connection c = JdbcConnectionFactory.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            throw new IllegalStateException("Lecture des assurances impossible", e);
        }
        return list;
    }

    @Override
    public void save(Assurance a) {
        String sql = "INSERT INTO assurance (libelle, taux_remboursement, cree_par) VALUES (?, ?, ?)";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, a.getLibelle());
            ps.setBigDecimal(2, a.getTauxRemboursement());
            JdbcSupport.setNullableLong(ps, 3, a.getCreePar());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) a.setId(keys.getLong(1));
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException("Une assurance « " + a.getLibelle() + " » existe déjà.", e);
        } catch (SQLException e) {
            throw new IllegalStateException("Ajout de l'assurance impossible", e);
        }
    }

    @Override
    public void update(Assurance a) {
        String sql = "UPDATE assurance SET libelle = ?, taux_remboursement = ?, "
                + "date_derniere_modification = CURRENT_TIMESTAMP, modifie_par = ? WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, a.getLibelle());
            ps.setBigDecimal(2, a.getTauxRemboursement());
            JdbcSupport.setNullableLong(ps, 3, a.getModifiePar());
            ps.setLong(4, a.getId());
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException("Une assurance « " + a.getLibelle() + " » existe déjà.", e);
        } catch (SQLException e) {
            throw new IllegalStateException("Modification de l'assurance impossible", e);
        }
    }

    @Override
    public void delete(Long id) {
        String sql = "DELETE FROM assurance WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException(
                    "Suppression impossible : cette assurance est déjà utilisée.", e);
        } catch (SQLException e) {
            throw new IllegalStateException("Suppression de l'assurance impossible", e);
        }
    }

    private Assurance map(ResultSet rs) throws SQLException {
        Assurance a = new Assurance();
        JdbcSupport.mapBase(rs, a);
        a.setLibelle(rs.getString("libelle"));
        a.setTauxRemboursement(rs.getBigDecimal("taux_remboursement"));
        return a;
    }
}