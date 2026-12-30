package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.SituationFinanciere;
import ma.dentalsoft.repository.api.SituationFinanciereRepository;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Persistance JDBC MySQL de la situation financière des dossiers (M6). */
public class JdbcSituationFinanciereRepository implements SituationFinanciereRepository {

    private static final String SELECT_SF = """
            SELECT id, id_dossier, total_actes, total_paye, credit, statut, en_promo,
                   date_creation, cree_par
            FROM situation_financiere
            """;

    @Override
    public Optional<SituationFinanciere> trouverParId(Connection cn, long sfId) throws SQLException {
        try (var ps = cn.prepareStatement(SELECT_SF + " WHERE id = ?")) {
            ps.setLong(1, sfId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapSf(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<SituationFinanciere> trouverParDossier(Connection cn, long dossierId)
            throws SQLException {
        try (var ps = cn.prepareStatement(SELECT_SF + " WHERE id_dossier = ?")) {
            ps.setLong(1, dossierId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapSf(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<SituationFinanciere> verrouillerParId(Connection cn, long sfId) throws SQLException {
        if (cn.getAutoCommit()) {
            throw new SQLException("La lecture verrouillée exige une transaction.");
        }
        try (var ps = cn.prepareStatement(SELECT_SF + " WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, sfId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapSf(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<SituationFinanciere> listerToutes(Connection cn) throws SQLException {
        return listerToutes(cn, null);
    }

    @Override
    public List<SituationFinanciere> listerToutes(Connection cn, Long cabinetId) throws SQLException {
        var resultats = new ArrayList<SituationFinanciere>();
        String sql = cabinetId == null
                ? SELECT_SF + " ORDER BY credit DESC, id DESC"
                : """
                  SELECT sf.id, sf.id_dossier, sf.total_actes, sf.total_paye, sf.credit,
                         sf.statut, sf.en_promo, sf.date_creation, sf.cree_par
                  FROM situation_financiere sf
                  JOIN dossier_medical d ON d.id = sf.id_dossier
                  JOIN patient p ON p.id = d.patient_id
                  WHERE COALESCE(p.cabinet_id, 1) = ?
                  ORDER BY sf.credit DESC, sf.id DESC
                  """;
        try (var ps = cn.prepareStatement(sql)) {
            if (cabinetId != null) {
                ps.setLong(1, cabinetId);
            }
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultats.add(mapSf(rs));
                }
            }
        }
        return resultats;
    }

    @Override
    public void reinitialiser(Connection cn, long sfId, long modifiePar) throws SQLException {
        try (var ps = cn.prepareStatement("""
                UPDATE situation_financiere
                SET total_actes = 0.00,
                    total_paye = 0.00,
                    credit = 0.00,
                    date_derniere_modification = CURRENT_TIMESTAMP,
                    modifie_par = ?
                WHERE id = ?
                """)) {
            ps.setLong(1, modifiePar);
            ps.setLong(2, sfId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Échec de la réinitialisation de la situation financière.");
            }
        }
    }

    private SituationFinanciere mapSf(ResultSet rs) throws SQLException {
        var sf = new SituationFinanciere(
                rs.getLong("id_dossier"),
                rs.getBigDecimal("total_actes"),
                rs.getBigDecimal("total_paye"),
                rs.getBigDecimal("credit"),
                rs.getString("statut"),
                rs.getString("en_promo"));
        sf.setId(rs.getLong("id"));
        sf.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        long auteur = rs.getLong("cree_par");
        sf.setCreePar(rs.wasNull() ? null : auteur);
        return sf;
    }
}
