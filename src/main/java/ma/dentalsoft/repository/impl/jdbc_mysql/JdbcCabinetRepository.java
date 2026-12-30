package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.CabinetMedical;
import ma.dentalsoft.repository.api.CabinetRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implémentation JDBC/MySQL de la gestion multi-cabinet et multi-secrétaire. */
public class JdbcCabinetRepository implements CabinetRepository {

    private static final String SQL_SELECT = """
            SELECT id, nom, email, adresse, telephone1, telephone2, site_web, description,
                   date_creation, date_derniere_modification, cree_par, modifie_par
            FROM cabinet_medical
            """;

    @Override
    public List<CabinetMedical> listerTous(Connection cn) throws SQLException {
        List<CabinetMedical> list = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(SQL_SELECT + " ORDER BY id ASC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapper(rs));
            }
        }
        return list;
    }

    @Override
    public Optional<CabinetMedical> trouverParId(Connection cn, Long id) throws SQLException {
        if (id == null) return Optional.empty();
        try (PreparedStatement ps = cn.prepareStatement(SQL_SELECT + " WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapper(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public CabinetMedical inserer(Connection cn, CabinetMedical cabinet) throws SQLException {
        String sql = """
                INSERT INTO cabinet_medical
                    (nom, email, adresse, telephone1, telephone2, site_web, description, cree_par)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cabinet.getNom());
            setNullable(ps, 2, cabinet.getEmail());
            setNullable(ps, 3, cabinet.getAdresse());
            setNullable(ps, 4, cabinet.getTelephone1());
            setNullable(ps, 5, cabinet.getTelephone2());
            setNullable(ps, 6, cabinet.getSiteWeb());
            setNullable(ps, 7, cabinet.getDescription());
            if (cabinet.getCreePar() == null) ps.setNull(8, Types.BIGINT);
            else ps.setLong(8, cabinet.getCreePar());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) cabinet.setId(keys.getLong(1));
            }
        }
        return cabinet;
    }

    @Override
    public void modifier(Connection cn, CabinetMedical cabinet) throws SQLException {
        String sql = """
                UPDATE cabinet_medical
                SET nom = ?, email = ?, adresse = ?, telephone1 = ?, telephone2 = ?,
                    site_web = ?, description = ?, modifie_par = ?, date_derniere_modification = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, cabinet.getNom());
            setNullable(ps, 2, cabinet.getEmail());
            setNullable(ps, 3, cabinet.getAdresse());
            setNullable(ps, 4, cabinet.getTelephone1());
            setNullable(ps, 5, cabinet.getTelephone2());
            setNullable(ps, 6, cabinet.getSiteWeb());
            setNullable(ps, 7, cabinet.getDescription());
            if (cabinet.getModifiePar() == null) ps.setNull(8, Types.BIGINT);
            else ps.setLong(8, cabinet.getModifiePar());
            ps.setLong(9, cabinet.getId());
            ps.executeUpdate();
        }
    }

    @Override
    public void affecterUtilisateurAuCabinet(Connection cn, Long utilisateurId, Long cabinetId) throws SQLException {
        String sql = "UPDATE utilisateurs SET cabinet_id = ?, date_derniere_modification = CURRENT_TIMESTAMP WHERE id_utilisateur = ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            if (cabinetId == null) ps.setNull(1, Types.BIGINT);
            else ps.setLong(1, cabinetId);
            ps.setLong(2, utilisateurId);
            ps.executeUpdate();
        }
    }

    @Override
    public List<Long> listerSecretairesDuMedecin(Connection cn, Long medecinId) throws SQLException {
        List<Long> ids = new ArrayList<>();
        if (medecinId != null) {
            String sql = """
                    SELECT ms.secretaire_id
                    FROM medecin_secretaire ms
                    JOIN utilisateurs u ON u.id_utilisateur = ms.secretaire_id
                    WHERE ms.medecin_id = ? AND u.actif = TRUE
                    ORDER BY ms.secretaire_id
                    """;
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                ps.setLong(1, medecinId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) ids.add(rs.getLong(1));
                }
            } catch (SQLException ignored) {
                // La table medecin_secretaire peut être absente sur certaines bases locales
            }
            // Fallback 1 : secrétaires actives du même cabinet
            if (ids.isEmpty()) {
                String fallback = """
                        SELECT s.id_utilisateur
                        FROM utilisateurs s
                        JOIN roles r ON r.id_role = s.id_role AND r.code = 'SECRETAIRE'
                        JOIN utilisateurs m ON m.id_utilisateur = ?
                        WHERE s.actif = TRUE
                          AND COALESCE(s.cabinet_id, 1) = COALESCE(m.cabinet_id, 1)
                        ORDER BY s.id_utilisateur
                        """;
                try (PreparedStatement ps = cn.prepareStatement(fallback)) {
                    ps.setLong(1, medecinId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) ids.add(rs.getLong(1));
                    }
                } catch (SQLException ignored) {
                    // Colonne cabinet_id potentiellement absente
                }
            }
        }
        // Fallback 2 : toutes les secrétaires actives du cabinet
        if (ids.isEmpty()) {
            String fallbackGlobal = """
                    SELECT s.id_utilisateur
                    FROM utilisateurs s
                    JOIN roles r ON r.id_role = s.id_role AND r.code = 'SECRETAIRE'
                    WHERE s.actif = TRUE
                    ORDER BY s.id_utilisateur
                    """;
            try (PreparedStatement ps = cn.prepareStatement(fallbackGlobal);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getLong(1));
            }
        }
        return ids;
    }

    @Override
    public List<Long> listerMedecinsDeLaSecretaire(Connection cn, Long secretaireId) throws SQLException {
        if (secretaireId == null) return List.of();
        String sql = """
                SELECT ms.medecin_id
                FROM medecin_secretaire ms
                JOIN utilisateurs u ON u.id_utilisateur = ms.medecin_id
                WHERE ms.secretaire_id = ? AND u.actif = TRUE
                ORDER BY ms.medecin_id
                """;
        List<Long> ids = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, secretaireId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getLong(1));
            }
        }
        return ids;
    }

    @Override
    public void associerSecretaire(Connection cn, Long medecinId, Long secretaireId, Long creePar) throws SQLException {
        String sql = "INSERT IGNORE INTO medecin_secretaire (medecin_id, secretaire_id, cree_par) VALUES (?, ?, ?)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, medecinId);
            ps.setLong(2, secretaireId);
            if (creePar == null) ps.setNull(3, Types.BIGINT);
            else ps.setLong(3, creePar);
            ps.executeUpdate();
        }
    }

    @Override
    public void dissocierSecretaire(Connection cn, Long medecinId, Long secretaireId) throws SQLException {
        String sql = "DELETE FROM medecin_secretaire WHERE medecin_id = ? AND secretaire_id = ?";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, medecinId);
            ps.setLong(2, secretaireId);
            ps.executeUpdate();
        }
    }

    private static CabinetMedical mapper(ResultSet rs) throws SQLException {
        CabinetMedical c = new CabinetMedical(
                rs.getLong("id"),
                rs.getString("nom"),
                rs.getString("email"),
                rs.getString("adresse"),
                rs.getString("telephone1"),
                rs.getString("telephone2"),
                rs.getString("site_web"),
                rs.getString("description")
        );
        var dc = rs.getTimestamp("date_creation");
        if (dc != null) c.setDateCreation(dc.toLocalDateTime());
        var dm = rs.getTimestamp("date_derniere_modification");
        if (dm != null) c.setDateDerniereModification(dm.toLocalDateTime());
        long cp = rs.getLong("cree_par");
        if (!rs.wasNull()) c.setCreePar(cp);
        long mp = rs.getLong("modifie_par");
        if (!rs.wasNull()) c.setModifiePar(mp);
        return c;
    }

    private static void setNullable(PreparedStatement ps, int idx, String val) throws SQLException {
        if (val == null || val.isBlank()) ps.setNull(idx, Types.VARCHAR);
        else ps.setString(idx, val.trim());
    }
}
