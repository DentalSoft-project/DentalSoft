package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Antecedent;
import ma.dentalsoft.repository.api.AntecedentRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcAntecedentRepository implements AntecedentRepository {

    private static final String COLS = "id, nom, categorie, niveau_risque, " + JdbcSupport.AUDIT_COLS;

    @Override
    public Optional<Antecedent> findById(Long id) {
        String sql = "SELECT " + COLS + " FROM antecedent WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Lecture de l'antécédent impossible", e);
        }
    }

    @Override
    public List<Antecedent> findAll() {
        String sql = "SELECT " + COLS + " FROM antecedent ORDER BY categorie, nom";
        List<Antecedent> list = new ArrayList<>();
        try (Connection c = JdbcConnectionFactory.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            throw new IllegalStateException("Lecture des antécédents impossible", e);
        }
        return list;
    }

    @Override
    public void save(Antecedent a) {
        String sql = "INSERT INTO antecedent (nom, categorie, niveau_risque, cree_par) VALUES (?, ?, ?, ?)";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, a.getNom());
            ps.setString(2, a.getCategorie());
            ps.setString(3, a.getNiveauRisque());
            JdbcSupport.setNullableLong(ps, 4, a.getCreePar());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) a.setId(keys.getLong(1));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Ajout de l'antécédent impossible", e);
        }
    }

    @Override
    public void update(Antecedent a) {
        String sql = "UPDATE antecedent SET nom = ?, categorie = ?, niveau_risque = ?, "
                + "date_derniere_modification = CURRENT_TIMESTAMP, modifie_par = ? WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, a.getNom());
            ps.setString(2, a.getCategorie());
            ps.setString(3, a.getNiveauRisque());
            JdbcSupport.setNullableLong(ps, 4, a.getModifiePar());
            ps.setLong(5, a.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Modification de l'antécédent impossible", e);
        }
    }

    @Override
    public void delete(Long id) {
        String sql = "DELETE FROM antecedent WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException(
                    "Suppression impossible : cet antécédent est déjà rattaché à des dossiers patients.", e);
        } catch (SQLException e) {
            throw new IllegalStateException("Suppression de l'antécédent impossible", e);
        }
    }

    private Antecedent map(ResultSet rs) throws SQLException {
        Antecedent a = new Antecedent();
        JdbcSupport.mapBase(rs, a);
        a.setNom(rs.getString("nom"));
        a.setCategorie(rs.getString("categorie"));
        a.setNiveauRisque(rs.getString("niveau_risque"));
        return a;
    }
}