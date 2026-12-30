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
        try (Connection c = JdbcConnectionFactory.getConnection()) {
            synchroniserDepuisModuleSiPresent(c);
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Lecture des médicaments impossible", e);
        }
        return list;
    }

    @Override
    public void save(Medicament m) {
        String sql = "INSERT INTO medicament (nom, laboratoire, type, forme, remboursable, "
                + "prix_unitaire, description, cree_par) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = JdbcConnectionFactory.getConnection()) {
            boolean prev = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    bind(ps, m);
                    JdbcSupport.setNullableLong(ps, 8, m.getCreePar());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) m.setId(keys.getLong(1));
                    }
                }
                synchroniserInsertionModule(c, m);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException ignored) { }
                throw e;
            } finally {
                try { c.setAutoCommit(prev); } catch (SQLException ignored) { }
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
        try (Connection c = JdbcConnectionFactory.getConnection()) {
            boolean prev = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                String ancienNom = lireNom(c, m.getId());
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    bind(ps, m);
                    JdbcSupport.setNullableLong(ps, 8, m.getModifiePar());
                    ps.setLong(9, m.getId());
                    ps.executeUpdate();
                }
                synchroniserModificationModule(c, ancienNom, m);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException ignored) { }
                throw e;
            } finally {
                try { c.setAutoCommit(prev); } catch (SQLException ignored) { }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Modification du médicament impossible", e);
        }
    }

    @Override
    public void delete(Long id) {
        String sql = "DELETE FROM medicament WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection()) {
            boolean prev = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                String nom = lireNom(c, id);
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setLong(1, id);
                    ps.executeUpdate();
                }
                if (nom != null) {
                    synchroniserSuppressionModule(c, nom);
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException ignored) { }
                throw e;
            } finally {
                try { c.setAutoCommit(prev); } catch (SQLException ignored) { }
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException(
                    "Suppression impossible : ce médicament est déjà utilisé.", e);
        } catch (SQLException e) {
            throw new IllegalStateException("Suppression du médicament impossible", e);
        }
    }

    private static String lireNom(Connection c, Long id) throws SQLException {
        if (id == null) return null;
        try (PreparedStatement ps = c.prepareStatement("SELECT nom FROM medicament WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static void synchroniserDepuisModuleSiPresent(Connection c) {
        String sql = """
                INSERT INTO medicament (nom, forme, type, description, remboursable, prix_unitaire)
                SELECT mm.nom, LEFT(COALESCE(mm.forme, ''), 30), mm.dosage, mm.description, FALSE, 0.00
                FROM medicament_module mm
                WHERE mm.actif = TRUE
                  AND NOT EXISTS (SELECT 1 FROM medicament m WHERE LOWER(m.nom) = LOWER(mm.nom))
                """;
        try (Statement st = c.createStatement()) {
            st.executeUpdate(sql);
        } catch (SQLException ignored) {
            // Table medicament_module absente dans un schéma minimal
        }
    }

    private static void synchroniserInsertionModule(Connection c, Medicament m) {
        String forme = (m.getForme() == null || m.getForme().isBlank()) ? "Standard" : m.getForme().trim();
        String dosage = (m.getType() == null || m.getType().isBlank()) ? "Standard" : m.getType().trim();
        String desc = m.getDescription() == null ? "" : m.getDescription().trim();
        try (PreparedStatement check = c.prepareStatement(
                "SELECT id FROM medicament_module WHERE LOWER(nom) = LOWER(?) LIMIT 1")) {
            check.setString(1, m.getNom());
            try (ResultSet rs = check.executeQuery()) {
                if (rs.next()) {
                    try (PreparedStatement upd = c.prepareStatement(
                            "UPDATE medicament_module SET forme = ?, dosage = ?, description = ?, actif = TRUE WHERE id = ?")) {
                        upd.setString(1, forme);
                        upd.setString(2, dosage);
                        upd.setString(3, desc);
                        upd.setLong(4, rs.getLong(1));
                        upd.executeUpdate();
                    }
                    return;
                }
            }
            try (PreparedStatement ins = c.prepareStatement(
                    "INSERT INTO medicament_module (nom, forme, dosage, description, actif) VALUES (?, ?, ?, ?, TRUE)")) {
                ins.setString(1, m.getNom());
                ins.setString(2, forme);
                ins.setString(3, dosage);
                ins.setString(4, desc);
                ins.executeUpdate();
            }
        } catch (SQLException ignored) {
            // Table medicament_module absente dans un schéma minimal
        }
    }

    private static void synchroniserModificationModule(Connection c, String ancienNom, Medicament m) {
        String cible = ancienNom != null ? ancienNom : m.getNom();
        String forme = (m.getForme() == null || m.getForme().isBlank()) ? "Standard" : m.getForme().trim();
        String dosage = (m.getType() == null || m.getType().isBlank()) ? "Standard" : m.getType().trim();
        String desc = m.getDescription() == null ? "" : m.getDescription().trim();
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE medicament_module SET nom = ?, forme = ?, dosage = ?, description = ? WHERE LOWER(nom) = LOWER(?)")) {
            ps.setString(1, m.getNom());
            ps.setString(2, forme);
            ps.setString(3, dosage);
            ps.setString(4, desc);
            ps.setString(5, cible);
            if (ps.executeUpdate() == 0) {
                synchroniserInsertionModule(c, m);
            }
        } catch (SQLException ignored) {
            // Table medicament_module absente dans un schéma minimal
        }
    }

    private static void synchroniserSuppressionModule(Connection c, String nom) {
        try (PreparedStatement del = c.prepareStatement(
                "DELETE FROM medicament_module WHERE LOWER(nom) = LOWER(?)")) {
            del.setString(1, nom);
            del.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException fk) {
            try (PreparedStatement arch = c.prepareStatement(
                    "UPDATE medicament_module SET actif = FALSE WHERE LOWER(nom) = LOWER(?)")) {
                arch.setString(1, nom);
                arch.executeUpdate();
            } catch (SQLException ignored) { }
        } catch (SQLException ignored) {
            // Table medicament_module absente dans un schéma minimal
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
