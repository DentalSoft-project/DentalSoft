package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.Charge;
import ma.dentalsoft.repository.api.ChargeRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Persistance JDBC MySQL des charges du cabinet (M6). */
public class JdbcChargeRepository implements ChargeRepository {

    private static final String SELECT_CHARGE = """
            SELECT id, cabinet_id, auteur_id, titre, description, montant, date_charge,
                   date_creation, cree_par
            FROM charge
            """;

    @Override
    public long obtenirCabinetId(Connection cn, long utilisateurId) throws SQLException {
        try (var ps = cn.prepareStatement(
                "SELECT cabinet_id FROM utilisateurs WHERE id_utilisateur = ?")) {
            ps.setLong(1, utilisateurId);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) {
                    long cabinetId = rs.getLong(1);
                    if (!rs.wasNull() && cabinetId > 0) {
                        return cabinetId;
                    }
                }
            }
        }
        try (var ps = cn.prepareStatement("SELECT id FROM cabinet_medical ORDER BY id LIMIT 1");
             var rs = ps.executeQuery()) {
            if (rs.next()) return rs.getLong(1);
        }
        throw new SQLException("Aucun cabinet médical trouvé pour rattacher la charge.");
    }

    @Override
    public Charge inserer(Connection cn, Charge charge) throws SQLException {
        try (var ps = cn.prepareStatement("""
                INSERT INTO charge (cabinet_id, auteur_id, titre, description, montant, date_charge, cree_par)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, charge.getCabinetId());
            ps.setLong(2, charge.getAuteurId());
            ps.setString(3, charge.getTitre());
            ps.setString(4, charge.getDescription());
            ps.setBigDecimal(5, charge.getMontant());
            ps.setTimestamp(6, Timestamp.valueOf(charge.getDateCharge()));
            ps.setLong(7, charge.getCreePar());
            if (ps.executeUpdate() != 1) throw new SQLException("Échec de l'insertion de la charge.");
            try (var keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Identifiant de charge non retourné.");
                charge.setId(keys.getLong(1));
            }
        }
        return charge;
    }

    @Override
    public Optional<Charge> trouverParId(Connection cn, long chargeId) throws SQLException {
        try (var ps = cn.prepareStatement(SELECT_CHARGE + " WHERE id = ?")) {
            ps.setLong(1, chargeId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapCharge(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Charge> listerToutes(Connection cn) throws SQLException {
        var resultats = new ArrayList<Charge>();
        try (var ps = cn.prepareStatement(SELECT_CHARGE + " ORDER BY date_charge DESC, id DESC");
             var rs = ps.executeQuery()) {
            while (rs.next()) {
                resultats.add(mapCharge(rs));
            }
        }
        return resultats;
    }

    @Override
    public List<Charge> listerParPeriode(Connection cn, LocalDateTime debut, LocalDateTime finExcluse)
            throws SQLException {
        var resultats = new ArrayList<Charge>();
        try (var ps = cn.prepareStatement(SELECT_CHARGE
                + " WHERE date_charge >= ? AND date_charge < ? ORDER BY date_charge DESC, id DESC")) {
            ps.setTimestamp(1, Timestamp.valueOf(debut));
            ps.setTimestamp(2, Timestamp.valueOf(finExcluse));
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultats.add(mapCharge(rs));
                }
            }
        }
        return resultats;
    }

    @Override
    public BigDecimal calculerTotalParPeriode(Connection cn, LocalDateTime debut, LocalDateTime finExcluse)
            throws SQLException {
        try (var ps = cn.prepareStatement("""
                SELECT COALESCE(SUM(montant), 0.00)
                FROM charge
                WHERE date_charge >= ? AND date_charge < ?
                """)) {
            ps.setTimestamp(1, Timestamp.valueOf(debut));
            ps.setTimestamp(2, Timestamp.valueOf(finExcluse));
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) return new BigDecimal("0.00");
                return rs.getBigDecimal(1);
            }
        }
    }

    private Charge mapCharge(ResultSet rs) throws SQLException {
        var charge = new Charge(
                rs.getLong("cabinet_id"),
                rs.getLong("auteur_id"),
                rs.getString("titre"),
                rs.getString("description"),
                rs.getBigDecimal("montant"),
                rs.getTimestamp("date_charge").toLocalDateTime());
        charge.setId(rs.getLong("id"));
        charge.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        long auteur = rs.getLong("cree_par");
        charge.setCreePar(rs.wasNull() ? null : auteur);
        return charge;
    }
}
