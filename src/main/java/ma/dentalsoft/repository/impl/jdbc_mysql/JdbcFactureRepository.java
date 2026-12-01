package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.Facture;
import ma.dentalsoft.domain.LigneFacture;
import ma.dentalsoft.dto.ConsultationMontantsDTO;
import ma.dentalsoft.repository.api.FactureRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Lecture financière des tables M5 et écriture M6 dans la même transaction JDBC. */
public class JdbcFactureRepository implements FactureRepository {

    private static final String SELECT_FACTURE = """
            SELECT id, consultation_id, id_sf, numero, date_facture, total, statut,
                   motif_annulation, date_creation, cree_par
            FROM facture
            """;

    @Override
    public Optional<ConsultationMontantsDTO> verrouillerConsultation(Connection cn, long id)
            throws SQLException {
        if (cn.getAutoCommit()) {
            throw new SQLException("La lecture verrouillée exige une transaction.");
        }
        try (var ps = cn.prepareStatement(
                "SELECT id, dossier_id, statut FROM consultation WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, id);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                long dossierId = rs.getLong("dossier_id");
                String statut = rs.getString("statut");
                var lignes = new ArrayList<ConsultationMontantsDTO.Ligne>();
                try (var interventions = cn.prepareStatement("""
                        SELECT libelle_acte_snapshot, quantite, prix_unitaire FROM intervention
                        WHERE consultation_id = ? ORDER BY id FOR UPDATE
                        """)) {
                    interventions.setLong(1, id);
                    try (var details = interventions.executeQuery()) {
                        while (details.next()) {
                            lignes.add(new ConsultationMontantsDTO.Ligne(
                                    details.getString("libelle_acte_snapshot"),
                                    details.getInt("quantite"),
                                    details.getBigDecimal("prix_unitaire")));
                        }
                    }
                }
                return Optional.of(new ConsultationMontantsDTO(id, dossierId, statut, lignes));
            }
        }
    }

    @Override
    public Optional<Facture> trouverParConsultation(Connection cn, long consultationId)
            throws SQLException {
        try (var ps = cn.prepareStatement(SELECT_FACTURE + " WHERE consultation_id = ?")) {
            ps.setLong(1, consultationId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapFacture(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Facture> trouverParId(Connection cn, long factureId) throws SQLException {
        try (var ps = cn.prepareStatement(SELECT_FACTURE + " WHERE id = ?")) {
            ps.setLong(1, factureId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapFacture(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<Facture> verrouillerFacture(Connection cn, long factureId) throws SQLException {
        if (cn.getAutoCommit()) {
            throw new SQLException("La lecture verrouillée exige une transaction.");
        }
        try (var ps = cn.prepareStatement(SELECT_FACTURE + " WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, factureId);
            try (var rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapFacture(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Facture> listerToutes(Connection cn) throws SQLException {
        var resultats = new ArrayList<Facture>();
        try (var ps = cn.prepareStatement(SELECT_FACTURE + " ORDER BY date_facture DESC, id DESC");
             var rs = ps.executeQuery()) {
            while (rs.next()) {
                resultats.add(mapFacture(rs));
            }
        }
        return resultats;
    }

    @Override
    public long obtenirSituationFinanciere(Connection cn, long dossierId, long auteurId)
            throws SQLException {
        // L'unicité du dossier sérialise les créations concurrentes de la même SF.
        // Les montants existants sont conservés ; aucun agrégat pour un brouillon.
        try (var ps = cn.prepareStatement("""
                INSERT INTO situation_financiere (id_dossier, cree_par) VALUES (?, ?)
                ON DUPLICATE KEY UPDATE id = LAST_INSERT_ID(id)
                """)) {
            ps.setLong(1, dossierId);
            ps.setLong(2, auteurId);
            ps.executeUpdate();
        }
        try (var ps = cn.prepareStatement(
                "SELECT id FROM situation_financiere WHERE id_dossier = ? FOR UPDATE")) {
            ps.setLong(1, dossierId);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) throw new SQLException("Situation financière introuvable après création.");
                return rs.getLong(1);
            }
        }
    }

    @Override
    public Facture inserer(Connection cn, Facture facture) throws SQLException {
        try (var ps = cn.prepareStatement("""
                INSERT INTO facture (consultation_id, id_sf, numero, date_facture, total, statut, cree_par)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, facture.getConsultationId());
            ps.setLong(2, facture.getSituationFinanciereId());
            ps.setString(3, facture.getNumero());
            ps.setTimestamp(4, Timestamp.valueOf(facture.getDateFacture()));
            ps.setBigDecimal(5, facture.getTotal());
            ps.setString(6, facture.getStatut());
            ps.setLong(7, facture.getCreePar());
            if (ps.executeUpdate() != 1) throw new SQLException("Échec de l'insertion de la facture.");
            try (var keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Identifiant de facture non retourné.");
                facture.setId(keys.getLong(1));
            }
        }
        return facture;
    }

    @Override
    public void insererLignes(Connection cn, List<LigneFacture> lignes) throws SQLException {
        if (lignes.isEmpty()) return;
        try (var ps = cn.prepareStatement("""
                INSERT INTO ligne_facture
                    (facture_id, position, libelle_acte_snapshot, quantite, prix_unitaire, cree_par)
                VALUES (?, ?, ?, ?, ?, ?)
                """, Statement.RETURN_GENERATED_KEYS)) {
            for (var ligne : lignes) {
                ps.setLong(1, ligne.getFactureId());
                ps.setInt(2, ligne.getPosition());
                ps.setString(3, ligne.getLibelleActeSnapshot());
                ps.setInt(4, ligne.getQuantite());
                ps.setBigDecimal(5, ligne.getPrixUnitaire());
                ps.setLong(6, ligne.getCreePar());
                if (ps.executeUpdate() != 1) {
                    throw new SQLException("Échec de l'insertion d'une ligne de facture.");
                }
                try (var keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Identifiant de ligne de facture non retourné.");
                    ligne.setId(keys.getLong(1));
                }
            }
        }
    }

    @Override
    public List<LigneFacture> listerLignes(Connection cn, long factureId) throws SQLException {
        var resultats = new ArrayList<LigneFacture>();
        try (var ps = cn.prepareStatement("""
                SELECT id, facture_id, position, libelle_acte_snapshot, quantite, prix_unitaire,
                       date_creation, cree_par
                FROM ligne_facture
                WHERE facture_id = ?
                ORDER BY position ASC
                """)) {
            ps.setLong(1, factureId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    var ligne = new LigneFacture(
                            rs.getLong("facture_id"),
                            rs.getInt("position"),
                            rs.getString("libelle_acte_snapshot"),
                            rs.getInt("quantite"),
                            rs.getBigDecimal("prix_unitaire"));
                    ligne.setId(rs.getLong("id"));
                    ligne.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
                    long auteur = rs.getLong("cree_par");
                    ligne.setCreePar(rs.wasNull() ? null : auteur);
                    resultats.add(ligne);
                }
            }
        }
        return resultats;
    }

    @Override
    public BigDecimal calculerTotalPaye(Connection cn, long factureId) throws SQLException {
        try (var ps = cn.prepareStatement(
                "SELECT COALESCE(SUM(montant), 0.00) FROM paiement WHERE facture_id = ?")) {
            ps.setLong(1, factureId);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) return new BigDecimal("0.00");
                return rs.getBigDecimal(1);
            }
        }
    }

    @Override
    public void valider(Connection cn, long factureId, long modifiePar) throws SQLException {
        try (var ps = cn.prepareStatement("""
                UPDATE facture
                SET statut = 'VALIDEE', date_derniere_modification = CURRENT_TIMESTAMP, modifie_par = ?
                WHERE id = ?
                """)) {
            ps.setLong(1, modifiePar);
            ps.setLong(2, factureId);
            if (ps.executeUpdate() != 1) throw new SQLException("Échec de la validation de la facture.");
        }
    }

    @Override
    public void annuler(Connection cn, long factureId, String motifAnnulation, long modifiePar)
            throws SQLException {
        try (var ps = cn.prepareStatement("""
                UPDATE facture
                SET statut = 'ANNULEE', motif_annulation = ?,
                    date_derniere_modification = CURRENT_TIMESTAMP, modifie_par = ?
                WHERE id = ?
                """)) {
            ps.setString(1, motifAnnulation);
            ps.setLong(2, modifiePar);
            ps.setLong(3, factureId);
            if (ps.executeUpdate() != 1) throw new SQLException("Échec de l'annulation de la facture.");
        }
    }

    @Override
    public void ajusterSituationFinanciere(Connection cn, long sfId, BigDecimal deltaTotalActes,
                                           long modifiePar) throws SQLException {
        try (var ps = cn.prepareStatement("""
                UPDATE situation_financiere
                SET total_actes = total_actes + ?,
                    credit = credit + ?,
                    date_derniere_modification = CURRENT_TIMESTAMP,
                    modifie_par = ?
                WHERE id = ?
                """)) {
            ps.setBigDecimal(1, deltaTotalActes);
            ps.setBigDecimal(2, deltaTotalActes);
            ps.setLong(3, modifiePar);
            ps.setLong(4, sfId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Échec de la mise à jour de la situation financière.");
            }
        }
    }

    private Facture mapFacture(ResultSet rs) throws SQLException {
        var facture = new Facture(
                rs.getLong("consultation_id"),
                rs.getLong("id_sf"),
                rs.getString("numero"),
                rs.getTimestamp("date_facture").toLocalDateTime(),
                rs.getBigDecimal("total"),
                rs.getString("statut"));
        facture.setId(rs.getLong("id"));
        facture.setMotifAnnulation(rs.getString("motif_annulation"));
        facture.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        long auteur = rs.getLong("cree_par");
        facture.setCreePar(rs.wasNull() ? null : auteur);
        return facture;
    }
}
