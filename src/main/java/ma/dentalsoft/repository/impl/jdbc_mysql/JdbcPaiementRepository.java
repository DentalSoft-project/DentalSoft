package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.Paiement;
import ma.dentalsoft.domain.Revenu;
import ma.dentalsoft.repository.api.PaiementRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Persistance JDBC MySQL des paiements et rapprochement atomique SF / revenu. */
public class JdbcPaiementRepository implements PaiementRepository {

    private static final String SELECT_PAIEMENT = """
            SELECT id, facture_id, auteur_id, reference, date_paiement, montant, mode,
                   date_creation, cree_par
            FROM paiement
            """;

    @Override
    public Optional<Paiement> trouverParReference(Connection cn, String reference) throws SQLException {
        try (var ps = cn.prepareStatement(SELECT_PAIEMENT + " WHERE reference = ?")) {
            ps.setString(1, reference);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapPaiement(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Paiement> trouverParId(Connection cn, long paiementId) throws SQLException {
        try (var ps = cn.prepareStatement(SELECT_PAIEMENT + " WHERE id = ?")) {
            ps.setLong(1, paiementId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapPaiement(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Paiement> listerParFacture(Connection cn, long factureId) throws SQLException {
        var resultats = new ArrayList<Paiement>();
        try (var ps = cn.prepareStatement(
                SELECT_PAIEMENT + " WHERE facture_id = ? ORDER BY date_paiement ASC, id ASC")) {
            ps.setLong(1, factureId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultats.add(mapPaiement(rs));
                }
            }
        }
        return resultats;
    }

    @Override
    public Paiement inserer(Connection cn, Paiement paiement) throws SQLException {
        try (var ps = cn.prepareStatement("""
                INSERT INTO paiement (facture_id, auteur_id, reference, date_paiement, montant, mode, cree_par)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, paiement.getFactureId());
            ps.setLong(2, paiement.getAuteurId());
            ps.setString(3, paiement.getReference());
            ps.setTimestamp(4, Timestamp.valueOf(paiement.getDatePaiement()));
            ps.setBigDecimal(5, paiement.getMontant());
            ps.setString(6, paiement.getMode());
            ps.setLong(7, paiement.getCreePar());
            if (ps.executeUpdate() != 1) throw new SQLException("Échec de l'insertion du paiement.");
            try (var keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Identifiant de paiement non retourné.");
                paiement.setId(keys.getLong(1));
            }
        }
        return paiement;
    }

    @Override
    public void crediterSituationFinanciere(Connection cn, long sfId, BigDecimal montant, long modifiePar)
            throws SQLException {
        try (var ps = cn.prepareStatement("""
                UPDATE situation_financiere
                SET total_paye = total_paye + ?,
                    credit = credit - ?,
                    date_derniere_modification = CURRENT_TIMESTAMP,
                    modifie_par = ?
                WHERE id = ?
                """)) {
            ps.setBigDecimal(1, montant);
            ps.setBigDecimal(2, montant);
            ps.setLong(3, modifiePar);
            ps.setLong(4, sfId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Échec de la mise à jour de la situation financière.");
            }
        }
    }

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
        throw new SQLException("Aucun cabinet médical trouvé pour rattacher le revenu.");
    }

    @Override
    public void insererRevenu(Connection cn, Revenu revenu) throws SQLException {
        try (var ps = cn.prepareStatement("""
                INSERT INTO revenu (cabinet_id, auteur_id, paiement_id, titre, description, montant, date_revenu, cree_par)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, revenu.getCabinetId());
            ps.setLong(2, revenu.getAuteurId());
            ps.setLong(3, revenu.getPaiementId());
            ps.setString(4, revenu.getTitre());
            ps.setString(5, revenu.getDescription());
            ps.setBigDecimal(6, revenu.getMontant());
            ps.setTimestamp(7, Timestamp.valueOf(revenu.getDateRevenu()));
            ps.setLong(8, revenu.getCreePar());
            if (ps.executeUpdate() != 1) throw new SQLException("Échec de l'insertion du revenu.");
            try (var keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Identifiant de revenu non retourné.");
                revenu.setId(keys.getLong(1));
            }
        }
    }

    private Paiement mapPaiement(ResultSet rs) throws SQLException {
        var paiement = new Paiement(
                rs.getLong("facture_id"),
                rs.getLong("auteur_id"),
                rs.getString("reference"),
                rs.getTimestamp("date_paiement").toLocalDateTime(),
                rs.getBigDecimal("montant"),
                rs.getString("mode"));
        paiement.setId(rs.getLong("id"));
        paiement.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        long auteur = rs.getLong("cree_par");
        paiement.setCreePar(rs.wasNull() ? null : auteur);
        return paiement;
    }
}
