package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Medicament;
import ma.dentalsoft.repository.api.MedicamentRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcMedicamentRepository implements MedicamentRepository {

    private static final String COLS =
            "id, nom, laboratoire, type, forme, remboursable, prix_unitaire, description, "
                    + JdbcSupport.AUDIT_COLS;

    @Override
    public Optional<Medicament> findById(Long id) {
        String sql = "SELECT " + COLS + " FROM medicament WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Lecture du médicament impossible", e);
        }
    }

    @Override
    public List<Medicament> findAll() {
        String sql = "SELECT " + COLS + " FROM medicament ORDER BY nom";
        List<Medicament> list = new ArrayList<>();
        try (Connection c = JdbcConnectionFactory.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        } catch (SQLException e) {
            throw new IllegalStateException("Lecture des médicaments impossible", e);
        }
        return list;
    }

    @Override
    public void save(Medicament m) {
        String sql = "INSERT INTO medicament (nom, laboratoire, type, forme, remboursable, "
                + "prix_unitaire, description, cree_par) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, m);
            JdbcSupport.setNullableLong(ps, 8, m.getCreePar());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) m.setId(keys.getLong(1));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Ajout du médicament impossible", e);
        }
    }

    @Override
    public void update(Medicament m) {
        String sql = "UPDATE medicament SET nom = ?, laboratoire = ?, type = ?, forme = ?, "
                + "remboursable = ?, prix_unitaire = ?, description = ?, "
                + "date_derniere_modification = CURRENT_TIMESTAMP, modifie_par = ? WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, m);
            JdbcSupport.setNullableLong(ps, 8, m.getModifiePar());
            ps.setLong(9, m.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Modification du médicament impossible", e);
        }
    }

    @Override
    public void delete(Long id) {
        String sql = "DELETE FROM medicament WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException(
                    "Suppression impossible : ce médicament est déjà utilisé.", e);
        } catch (SQLException e) {
            throw new IllegalStateException("Suppression du médicament impossible", e);
        }
    }

    /** Paramètres 1 à 7 communs à l'INSERT et à l'UPDATE. */
    private void bind(PreparedStatement ps, Medicament m) throws SQLException {
        ps.setString(1, m.getNom());
        ps.setString(2, m.getLaboratoire());
        ps.setString(3, m.getType());
        ps.setString(4, m.getForme());
        ps.setBoolean(5, m.isRemboursable());
        ps.setBigDecimal(6, m.getPrixUnitaire());
        ps.setString(7, m.getDescription());
    }

    private Medicament map(ResultSet rs) throws SQLException {
        Medicament m = new Medicament();
        JdbcSupport.mapBase(rs, m);
        m.setNom(rs.getString("nom"));
        m.setLaboratoire(rs.getString("laboratoire"));
        m.setType(rs.getString("type"));
        m.setForme(rs.getString("forme"));
        m.setRemboursable(rs.getBoolean("remboursable"));
        m.setPrixUnitaire(rs.getBigDecimal("prix_unitaire"));
        m.setDescription(rs.getString("description"));
        return m;
    }
}