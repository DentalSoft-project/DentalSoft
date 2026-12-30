package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.repository.api.StatistiqueRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/** Requêtes d'agrégation JDBC MySQL pour la caisse et le tableau de bord M6 (isolées par cabinet). */
public class JdbcStatistiqueRepository implements StatistiqueRepository {

    @Override
    public BigDecimal calculerRecettes(Connection cn, LocalDateTime debut, LocalDateTime finExcluse)
            throws SQLException {
        return calculerRecettes(cn, debut, finExcluse, null);
    }

    @Override
    public BigDecimal calculerRecettes(
            Connection cn, LocalDateTime debut, LocalDateTime finExcluse, Long cabinetId) throws SQLException {
        // RG-12 : recettes calculées uniquement depuis les paiements encaissés (sans double comptage).
        String sql = cabinetId == null
                ? """
                  SELECT COALESCE(SUM(montant), 0.00)
                  FROM paiement
                  WHERE date_paiement >= ? AND date_paiement < ?
                  """
                : """
                  SELECT COALESCE(SUM(pa.montant), 0.00)
                  FROM paiement pa
                  JOIN facture f ON f.id = pa.facture_id
                  JOIN situation_financiere sf ON sf.id = f.id_sf
                  JOIN dossier_medical d ON d.id = sf.id_dossier
                  JOIN patient p ON p.id = d.patient_id
                  WHERE pa.date_paiement >= ? AND pa.date_paiement < ?
                    AND COALESCE(p.cabinet_id, 1) = ?
                  """;
        try (var ps = cn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(debut));
            ps.setTimestamp(2, Timestamp.valueOf(finExcluse));
            if (cabinetId != null) {
                ps.setLong(3, cabinetId);
            }
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : new BigDecimal("0.00");
            }
        }
    }

    @Override
    public long compterFacturesImpayees(Connection cn) throws SQLException {
        return compterFacturesImpayees(cn, null);
    }

    @Override
    public long compterFacturesImpayees(Connection cn, Long cabinetId) throws SQLException {
        String sql = cabinetId == null
                ? """
                  SELECT COUNT(*)
                  FROM v_facture_reglement
                  WHERE statut = 'VALIDEE' AND reste > 0
                  """
                : """
                  SELECT COUNT(*)
                  FROM v_facture_reglement v
                  JOIN facture f ON f.id = v.id
                  JOIN situation_financiere sf ON sf.id = f.id_sf
                  JOIN dossier_medical d ON d.id = sf.id_dossier
                  JOIN patient p ON p.id = d.patient_id
                  WHERE v.statut = 'VALIDEE' AND v.reste > 0
                    AND COALESCE(p.cabinet_id, 1) = ?
                  """;
        try (var ps = cn.prepareStatement(sql)) {
            if (cabinetId != null) {
                ps.setLong(1, cabinetId);
            }
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    @Override
    public BigDecimal calculerMontantImpayes(Connection cn) throws SQLException {
        return calculerMontantImpayes(cn, null);
    }

    @Override
    public BigDecimal calculerMontantImpayes(Connection cn, Long cabinetId) throws SQLException {
        String sql = cabinetId == null
                ? """
                  SELECT COALESCE(SUM(reste), 0.00)
                  FROM v_facture_reglement
                  WHERE statut = 'VALIDEE' AND reste > 0
                  """
                : """
                  SELECT COALESCE(SUM(v.reste), 0.00)
                  FROM v_facture_reglement v
                  JOIN facture f ON f.id = v.id
                  JOIN situation_financiere sf ON sf.id = f.id_sf
                  JOIN dossier_medical d ON d.id = sf.id_dossier
                  JOIN patient p ON p.id = d.patient_id
                  WHERE v.statut = 'VALIDEE' AND v.reste > 0
                    AND COALESCE(p.cabinet_id, 1) = ?
                  """;
        try (var ps = cn.prepareStatement(sql)) {
            if (cabinetId != null) {
                ps.setLong(1, cabinetId);
            }
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : new BigDecimal("0.00");
            }
        }
    }

    @Override
    public long compterRdvDuJour(Connection cn, LocalDateTime debutJour, LocalDateTime finJourExcluse)
            throws SQLException {
        return compterRdvDuJour(cn, debutJour, finJourExcluse, null);
    }

    @Override
    public long compterRdvDuJour(
            Connection cn, LocalDateTime debutJour, LocalDateTime finJourExcluse, Long cabinetId) throws SQLException {
        String sql = cabinetId == null
                ? """
                  SELECT COUNT(*)
                  FROM rdv
                  WHERE debut >= ? AND debut < ?
                    AND statut NOT IN ('ANNULE', 'ANNULEE')
                  """
                : """
                  SELECT COUNT(*)
                  FROM rdv r
                  JOIN dossier_medical d ON d.id = r.dossier_id
                  JOIN patient p ON p.id = d.patient_id
                  WHERE r.debut >= ? AND r.debut < ?
                    AND r.statut NOT IN ('ANNULE', 'ANNULEE')
                    AND COALESCE(p.cabinet_id, 1) = ?
                  """;
        try (var ps = cn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(debutJour));
            ps.setTimestamp(2, Timestamp.valueOf(finJourExcluse));
            if (cabinetId != null) {
                ps.setLong(3, cabinetId);
            }
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    @Override
    public long compterPatientsEnAttente(Connection cn, LocalDateTime debutJour, LocalDateTime finJourExcluse)
            throws SQLException {
        return compterPatientsEnAttente(cn, debutJour, finJourExcluse, null);
    }

    @Override
    public long compterPatientsEnAttente(
            Connection cn, LocalDateTime debutJour, LocalDateTime finJourExcluse, Long cabinetId) throws SQLException {
        String sql = cabinetId == null
                ? """
                  SELECT COUNT(*)
                  FROM rdv
                  WHERE debut >= ? AND debut < ?
                    AND arrivee_at IS NOT NULL
                    AND statut NOT IN ('TERMINE', 'TERMINEE', 'CLOTURE', 'ANNULE', 'ANNULEE')
                  """
                : """
                  SELECT COUNT(*)
                  FROM rdv r
                  JOIN dossier_medical d ON d.id = r.dossier_id
                  JOIN patient p ON p.id = d.patient_id
                  WHERE r.debut >= ? AND r.debut < ?
                    AND r.arrivee_at IS NOT NULL
                    AND r.statut NOT IN ('TERMINE', 'TERMINEE', 'CLOTURE', 'ANNULE', 'ANNULEE')
                    AND COALESCE(p.cabinet_id, 1) = ?
                  """;
        try (var ps = cn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(debutJour));
            ps.setTimestamp(2, Timestamp.valueOf(finJourExcluse));
            if (cabinetId != null) {
                ps.setLong(3, cabinetId);
            }
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }
}
