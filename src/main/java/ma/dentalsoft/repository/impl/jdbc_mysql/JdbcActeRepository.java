package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.repository.api.ActeRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcActeRepository implements ActeRepository {

    private static final String COLS = "id, libelle, categorie, prix_base, " + JdbcSupport.AUDIT_COLS;

    @Override
    public Optional<Acte> findById(Long id) {
        String sql = "SELECT " + COLS + " FROM acte WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Lecture de l'acte impossible", e);
        }
    }

    @Override
    public List<Acte> findAll() {
        String sql = "SELECT " + COLS + " FROM acte ORDER BY categorie, libelle";
        List<Acte> list = new ArrayList<>();
        try (Connection c = JdbcConnectionFactory.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            throw new IllegalStateException("Lecture des actes impossible", e);
        }
        return list;
    }

    @Override
    public void save(Acte a) {
        String sql = "INSERT INTO acte (libelle, categorie, prix_base, cree_par) VALUES (?, ?, ?, ?)";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, a.getLibelle());
            ps.setString(2, a.getCategorie());
            ps.setBigDecimal(3, a.getPrixBase());
            JdbcSupport.setNullableLong(ps, 4, a.getCreePar());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) a.setId(keys.getLong(1));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Ajout de l'acte impossible", e);
        }
    }

    @Override
    public void update(Acte a) {
        String sql = "UPDATE acte SET libelle = ?, categorie = ?, prix_base = ?, "
                + "date_derniere_modification = CURRENT_TIMESTAMP, modifie_par = ? WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, a.getLibelle());
            ps.setString(2, a.getCategorie());
            ps.setBigDecimal(3, a.getPrixBase());
            JdbcSupport.setNullableLong(ps, 4, a.getModifiePar());
            ps.setLong(5, a.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Modification de l'acte impossible", e);
        }
    }

    @Override
    public void delete(Long id) {
        String sql = "DELETE FROM acte WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            // fk_intervention_acte (ON DELETE RESTRICT) : un acte utilisé ne peut pas être supprimé.
            throw new IllegalStateException(
                    "Suppression impossible : cet acte est déjà utilisé dans des interventions.", e);
        } catch (SQLException e) {
            throw new IllegalStateException("Suppression de l'acte impossible", e);
        }
    }

    private Acte map(ResultSet rs) throws SQLException {
        Acte a = new Acte();
        JdbcSupport.mapBase(rs, a);
        a.setLibelle(rs.getString("libelle"));
        a.setCategorie(rs.getString("categorie"));
        a.setPrixBase(rs.getBigDecimal("prix_base"));
        return a;
    }
}