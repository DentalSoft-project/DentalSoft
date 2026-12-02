package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.repository.api.StatistiqueRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/** Requêtes d'agrégation JDBC MySQL pour la caisse et le tableau de bord M6. */
public class JdbcStatistiqueRepository implements StatistiqueRepository {

    @Override
    public BigDecimal calculerRecettes(Connection cn, LocalDateTime debut, LocalDateTime finExcluse)
            throws SQLException {
        // RG-12 : recettes calculées uniquement depuis les paiements encaissés (sans double comptage).
        try (var ps = cn.prepareStatement("""
                SELECT COALESCE(SUM(montant), 0.00)
                FROM paiement
                WHERE date_paiement >= ? AND date_paiement < ?
                """)) {
            ps.setTimestamp(1, Timestamp.valueOf(debut));
            ps.setTimestamp(2, Timestamp.valueOf(finExcluse));
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : new BigDecimal("0.00");
            }
        }
    }

    @Override
    public BigDecimal calculerCharges(Connection cn, LocalDateTime debut, LocalDateTime finExcluse)
            throws SQLException {
        try (var ps = cn.prepareStatement("""
                SELECT COALESCE(SUM(montant), 0.00)
                FROM charge
                WHERE date_charge >= ? AND date_charge < ?
                """)) {
            ps.setTimestamp(1, Timestamp.valueOf(debut));
            ps.setTimestamp(2, Timestamp.valueOf(finExcluse));
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : new BigDecimal("0.00");
            }
        }
    }

    @Override
    public long compterFacturesImpayees(Connection cn) throws SQLException {
        try (var ps = cn.prepareStatement("""
                SELECT COUNT(*)
                FROM v_facture_reglement
                WHERE statut = 'VALIDEE' AND reste > 0
                """);
             var rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        }
    }

    @Override
    public BigDecimal calculerMontantImpayes(Connection cn) throws SQLException {
        try (var ps = cn.prepareStatement("""
                SELECT COALESCE(SUM(reste), 0.00)
                FROM v_facture_reglement
                WHERE statut = 'VALIDEE' AND reste > 0
                """);
             var rs = ps.executeQuery()) {
            return rs.next() ? rs.getBigDecimal(1) : new BigDecimal("0.00");
        }
    }

    @Override
    public long compterRdvDuJour(Connection cn, LocalDateTime debutJour, LocalDateTime finJourExcluse)
            throws SQLException {
        try (var ps = cn.prepareStatement("""
                SELECT COUNT(*)
                FROM rdv
                WHERE debut >= ? AND debut < ?
                  AND statut NOT IN ('ANNULE', 'ANNULEE')
                """)) {
            ps.setTimestamp(1, Timestamp.valueOf(debutJour));
            ps.setTimestamp(2, Timestamp.valueOf(finJourExcluse));
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    @Override
    public long compterPatientsEnAttente(Connection cn, LocalDateTime debutJour, LocalDateTime finJourExcluse)
            throws SQLException {
        try (var ps = cn.prepareStatement("""
                SELECT COUNT(*)
                FROM rdv
                WHERE debut >= ? AND debut < ?
                  AND arrivee_at IS NOT NULL
                  AND statut NOT IN ('TERMINE', 'TERMINEE', 'ANNULE', 'ANNULEE')
                """)) {
            ps.setTimestamp(1, Timestamp.valueOf(debutJour));
            ps.setTimestamp(2, Timestamp.valueOf(finJourExcluse));
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }
}
