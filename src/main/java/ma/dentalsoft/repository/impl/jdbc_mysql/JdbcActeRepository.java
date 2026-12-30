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
        try (Connection c = JdbcConnectionFactory.getConnection()) {
            synchroniserDepuisModuleSiPresent(c);
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Lecture des actes impossible", e);
        }
        return list;
    }

    @Override
    public void save(Acte a) {
        String sql = "INSERT INTO acte (libelle, categorie, prix_base, cree_par) VALUES (?, ?, ?, ?)";
        try (Connection c = JdbcConnectionFactory.getConnection()) {
            boolean prev = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, a.getLibelle());
                    ps.setString(2, a.getCategorie());
                    ps.setBigDecimal(3, a.getPrixBase());
                    JdbcSupport.setNullableLong(ps, 4, a.getCreePar());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) a.setId(keys.getLong(1));
                    }
                }
                synchroniserInsertionModule(c, a);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException ignored) { }
                throw e;
            } finally {
                try { c.setAutoCommit(prev); } catch (SQLException ignored) { }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Ajout de l'acte impossible", e);
        }
    }

    @Override
    public void update(Acte a) {
        String sql = "UPDATE acte SET libelle = ?, categorie = ?, prix_base = ?, "
                + "date_derniere_modification = CURRENT_TIMESTAMP, modifie_par = ? WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection()) {
            boolean prev = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                String ancienLibelle = lireLibelle(c, a.getId());
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, a.getLibelle());
                    ps.setString(2, a.getCategorie());
                    ps.setBigDecimal(3, a.getPrixBase());
                    JdbcSupport.setNullableLong(ps, 4, a.getModifiePar());
                    ps.setLong(5, a.getId());
                    ps.executeUpdate();
                }
                synchroniserModificationModule(c, ancienLibelle, a);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException ignored) { }
                throw e;
            } finally {
                try { c.setAutoCommit(prev); } catch (SQLException ignored) { }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Modification de l'acte impossible", e);
        }
    }

    @Override
    public void delete(Long id) {
        String sql = "DELETE FROM acte WHERE id = ?";
        try (Connection c = JdbcConnectionFactory.getConnection()) {
            boolean prev = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                String libelle = lireLibelle(c, id);
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setLong(1, id);
                    ps.executeUpdate();
                }
                if (libelle != null) {
                    synchroniserSuppressionModule(c, libelle);
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                try { c.rollback(); } catch (SQLException ignored) { }
                throw e;
            } finally {
                try { c.setAutoCommit(prev); } catch (SQLException ignored) { }
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            // fk_intervention_acte (ON DELETE RESTRICT) : un acte utilisé ne peut pas être supprimé.
            throw new IllegalStateException(
                    "Suppression impossible : cet acte est déjà utilisé dans des interventions.", e);
        } catch (SQLException e) {
            throw new IllegalStateException("Suppression de l'acte impossible", e);
        }
    }

    private static String lireLibelle(Connection c, Long id) throws SQLException {
        if (id == null) return null;
        try (PreparedStatement ps = c.prepareStatement("SELECT libelle FROM acte WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static void synchroniserDepuisModuleSiPresent(Connection c) {
        String sql = """
                INSERT INTO acte (libelle, categorie, prix_base)
                SELECT cma.libelle, cma.categorie, cma.prix
                FROM consultation_module_acte cma
                WHERE cma.actif = TRUE
                  AND NOT EXISTS (SELECT 1 FROM acte a WHERE LOWER(a.libelle) = LOWER(cma.libelle))
                """;
        try (Statement st = c.createStatement()) {
            st.executeUpdate(sql);
        } catch (SQLException ignored) {
            // Table consultation_module_acte absente dans un schéma de test minimal
        }
    }

    private static void synchroniserInsertionModule(Connection c, Acte a) {
        String sql = """
                INSERT INTO consultation_module_acte (libelle, categorie, description, prix, actif)
                VALUES (?, ?, ?, ?, TRUE)
                ON DUPLICATE KEY UPDATE
                    categorie = VALUES(categorie),
                    prix = VALUES(prix),
                    actif = TRUE
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, a.getLibelle());
            ps.setString(2, a.getCategorie());
            ps.setString(3, a.getDescription() == null ? "" : a.getDescription());
            ps.setBigDecimal(4, a.getPrixBase());
            ps.executeUpdate();
        } catch (SQLException ignored) {
            // Table consultation_module_acte absente dans un schéma minimal
        }
    }

    private static void synchroniserModificationModule(Connection c, String ancienLibelle, Acte a) {
        String cible = ancienLibelle != null ? ancienLibelle : a.getLibelle();
        String upd = """
                UPDATE consultation_module_acte
                SET libelle = ?, categorie = ?, prix = ?
                WHERE LOWER(libelle) = LOWER(?)
                """;
        try (PreparedStatement ps = c.prepareStatement(upd)) {
            ps.setString(1, a.getLibelle());
            ps.setString(2, a.getCategorie());
            ps.setBigDecimal(3, a.getPrixBase());
            ps.setString(4, cible);
            if (ps.executeUpdate() == 0) {
                synchroniserInsertionModule(c, a);
            }
        } catch (SQLException ignored) {
            // Table consultation_module_acte absente dans un schéma minimal
        }
    }

    private static void synchroniserSuppressionModule(Connection c, String libelle) {
        try (PreparedStatement del = c.prepareStatement(
                "DELETE FROM consultation_module_acte WHERE LOWER(libelle) = LOWER(?)")) {
            del.setString(1, libelle);
            del.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException fk) {
            // Référencé par une intervention existante : archiver plutôt que supprimer
            try (PreparedStatement arch = c.prepareStatement(
                    "UPDATE consultation_module_acte SET actif = FALSE WHERE LOWER(libelle) = LOWER(?)")) {
                arch.setString(1, libelle);
                arch.executeUpdate();
            } catch (SQLException ignored) { }
        } catch (SQLException ignored) {
            // Table consultation_module_acte absente dans un schéma minimal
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
