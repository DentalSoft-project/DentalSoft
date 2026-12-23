package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.shared.formatting.DisplayFormats;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Repository JDBC pour l'écran Rapports & Statistiques (DoD §9 : aucun SQL dans l'UI). */
public class JdbcRapportRepository {

    public record RapportData(
            long patients, long totalRdv, long totalCons, BigDecimal recettes,
            List<String> labels, List<Integer> sRdv, List<Integer> sCons,
            Map<String, Integer> statuts, List<Object[]> lignesActes) {}

    public RapportData chargerRapport(int nbMois) {
        YearMonth courant = YearMonth.now();
        LocalDateTime debutPeriode = courant.minusMonths(nbMois - 1).atDay(1).atStartOfDay();
        LocalDateTime finPeriode = courant.plusMonths(1).atDay(1).atStartOfDay();
        List<String> labels = new ArrayList<>();
        List<Integer> sRdv = new ArrayList<>();
        List<Integer> sCons = new ArrayList<>();
        Map<String, Integer> statuts = new LinkedHashMap<>();
        List<Object[]> lignesActes = new ArrayList<>();
        long patients = 0;
        long totalRdv = 0;
        long totalCons = 0;
        BigDecimal recettes = BigDecimal.ZERO;

        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            patients = count(cn, "SELECT COUNT(*) FROM patient WHERE archive = FALSE");
            totalRdv = count(cn, "SELECT COUNT(*) FROM rdv WHERE debut >= ? AND debut < ?", debutPeriode, finPeriode);
            totalCons = count(cn, "SELECT COUNT(*) FROM consultation_module WHERE date_consultation >= ? AND date_consultation < ? AND statut <> 'ANNULEE'", debutPeriode, finPeriode);

            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT COALESCE(SUM(montant), 0) FROM paiement WHERE date_paiement >= ? AND date_paiement < ?")) {
                ps.setTimestamp(1, Timestamp.valueOf(debutPeriode));
                ps.setTimestamp(2, Timestamp.valueOf(finPeriode));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getBigDecimal(1) != null) {
                        recettes = rs.getBigDecimal(1);
                    }
                }
            }

            for (int i = nbMois - 1; i >= 0; i--) {
                YearMonth ym = courant.minusMonths(i);
                LocalDateTime d1 = ym.atDay(1).atStartOfDay();
                LocalDateTime d2 = ym.plusMonths(1).atDay(1).atStartOfDay();
                labels.add(ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.FRENCH).replace(".", ""));
                sRdv.add((int) count(cn, "SELECT COUNT(*) FROM rdv WHERE debut >= ? AND debut < ? AND statut NOT IN ('ANNULE','ANNULEE')", d1, d2));
                sCons.add((int) count(cn, "SELECT COUNT(*) FROM consultation_module WHERE date_consultation >= ? AND date_consultation < ? AND statut <> 'ANNULEE'", d1, d2));
            }

            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT statut, COUNT(*) FROM rdv WHERE debut >= ? AND debut < ? GROUP BY statut")) {
                ps.setTimestamp(1, Timestamp.valueOf(debutPeriode));
                ps.setTimestamp(2, Timestamp.valueOf(finPeriode));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        statuts.put(rs.getString(1), rs.getInt(2));
                    }
                }
            }

            try (PreparedStatement ps = cn.prepareStatement("""
                    SELECT i.libelle_acte_snapshot, COALESCE(a.categorie, 'Soins'),
                           SUM(i.quantite) AS qte, SUM(i.quantite * i.prix_unitaire) AS total
                    FROM consultation_module_intervention i
                    LEFT JOIN consultation_module_acte a ON a.id = i.id_acte
                    GROUP BY i.libelle_acte_snapshot, a.categorie
                    ORDER BY total DESC
                    """);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lignesActes.add(new Object[]{
                            rs.getString(1), rs.getString(2), rs.getInt(3),
                            DisplayFormats.formatAmount(rs.getBigDecimal(4))
                    });
                }
            }
        } catch (SQLException ignored) {
            // Tolérant si table vide
        }
        return new RapportData(patients, totalRdv, totalCons, recettes, labels, sRdv, sCons, statuts, lignesActes);
    }

    private long count(Connection cn, String sql, LocalDateTime... dates) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            for (int i = 0; i < dates.length; i++) {
                ps.setTimestamp(i + 1, Timestamp.valueOf(dates[i]));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }
}
