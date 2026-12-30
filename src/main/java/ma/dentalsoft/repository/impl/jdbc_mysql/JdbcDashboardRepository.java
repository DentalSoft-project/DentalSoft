package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.ActiviteItem;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.AdminDashboardData;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.CabinetStatsItem;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.MedecinDashboardData;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.PatientRecentItem;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.RdvItem;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.SecretaireDashboardData;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Repository JDBC agrégé pour les 3 tableaux de bord (Administrateur, Médecin, Secrétaire).
 * Isole toutes les requêtes SQL hors de la couche UI (DoD §9) sans impact sur les performances.
 */
public class JdbcDashboardRepository {

    private static final Locale FR = Locale.FRENCH;
    private static final DateTimeFormatter FMT_HEURE = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy - HH:mm");

    public AdminDashboardData chargerAdmin(int nbMois) {
        int fenetre = Math.max(3, Math.min(12, nbMois));
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            YearMonth moisCourant = YearMonth.now();
            YearMonth moisPrec = moisCourant.minusMonths(1);
            LocalDateTime debutMois = moisCourant.atDay(1).atStartOfDay();
            LocalDateTime finMois = moisCourant.plusMonths(1).atDay(1).atStartOfDay();
            LocalDateTime debutMoisPrec = moisPrec.atDay(1).atStartOfDay();

            long patients = queryLong(cn, "SELECT COUNT(*) FROM patient WHERE archive = FALSE");
            long patientsMois = queryLong(cn,
                    "SELECT COUNT(*) FROM patient WHERE archive = FALSE AND date_creation >= ? AND date_creation < ?",
                    debutMois, finMois);
            long patientsMoisPrec = queryLong(cn,
                    "SELECT COUNT(*) FROM patient WHERE archive = FALSE AND date_creation >= ? AND date_creation < ?",
                    debutMoisPrec, debutMois);

            long rdvMois = queryLong(cn,
                    "SELECT COUNT(*) FROM rdv WHERE debut >= ? AND debut < ? AND statut NOT IN ('ANNULE','ANNULEE')",
                    debutMois, finMois);
            long rdvMoisPrec = queryLong(cn,
                    "SELECT COUNT(*) FROM rdv WHERE debut >= ? AND debut < ? AND statut NOT IN ('ANNULE','ANNULEE')",
                    debutMoisPrec, debutMois);

            long medecinsActifs = queryLong(cn, """
                    SELECT COUNT(*) FROM utilisateurs u
                    JOIN roles r ON r.id_role = u.id_role
                    WHERE r.code = 'MEDECIN' AND u.actif = TRUE
                    """);

            long consultMois = compterConsultationsPeriode(cn, null, debutMois, finMois);
            long consultMoisPrec = compterConsultationsPeriode(cn, null, debutMoisPrec, debutMois);

            List<String> labels = new ArrayList<>();
            List<Integer> sPatients = new ArrayList<>();
            List<Integer> sRdv = new ArrayList<>();
            List<Integer> sConsult = new ArrayList<>();
            for (int i = fenetre - 1; i >= 0; i--) {
                YearMonth ym = moisCourant.minusMonths(i);
                LocalDateTime d1 = ym.atDay(1).atStartOfDay();
                LocalDateTime d2 = ym.plusMonths(1).atDay(1).atStartOfDay();
                String nomMois = ym.getMonth().getDisplayName(TextStyle.SHORT, FR);
                labels.add(capitaliser(nomMois.replace(".", "")));
                sPatients.add((int) queryLong(cn,
                        "SELECT COUNT(*) FROM patient WHERE archive = FALSE AND date_creation < ?", d2));
                sRdv.add((int) queryLong(cn,
                        "SELECT COUNT(*) FROM rdv WHERE debut >= ? AND debut < ? AND statut NOT IN ('ANNULE','ANNULEE')",
                        d1, d2));
                sConsult.add((int) compterConsultationsPeriode(cn, null, d1, d2));
            }

            long nbAdmins = queryLong(cn, """
                    SELECT COUNT(*) FROM utilisateurs u
                    JOIN roles r ON r.id_role = u.id_role WHERE r.code = 'ADMIN'
                    """);
            long nbMedecins = queryLong(cn, """
                    SELECT COUNT(*) FROM utilisateurs u
                    JOIN roles r ON r.id_role = u.id_role WHERE r.code = 'MEDECIN'
                    """);
            long nbSecretaires = queryLong(cn, """
                    SELECT COUNT(*) FROM utilisateurs u
                    JOIN roles r ON r.id_role = u.id_role WHERE r.code = 'SECRETAIRE'
                    """);

            List<ActiviteItem> activites = chargerActivitesRecentes(cn);
            String derniereSauvegarde = chargerDerniereSauvegarde(cn);
            List<CabinetStatsItem> statsCabinets = chargerStatsParCabinet(cn);

            return new AdminDashboardData(
                    patients, rdvMois, medecinsActifs, consultMois,
                    formatVariation(patientsMois, patientsMoisPrec),
                    formatVariation(rdvMois, rdvMoisPrec),
                    "+0%",
                    formatVariation(consultMois, consultMoisPrec),
                    labels, sPatients, sRdv, sConsult,
                    activites, nbAdmins, nbMedecins, nbSecretaires,
                    true, derniereSauvegarde, statsCabinets
            );
        } catch (SQLException ex) {
            return new AdminDashboardData(
                    0, 0, 0, 0, "+0%", "+0%", "+0%", "+0%",
                    List.of("M-5", "M-4", "M-3", "M-2", "M-1", "M"),
                    List.of(0, 0, 0, 0, 0, 0),
                    List.of(0, 0, 0, 0, 0, 0),
                    List.of(0, 0, 0, 0, 0, 0),
                    List.of(), 0, 0, 0, false, "Indisponible", List.of()
            );
        }
    }

    public MedecinDashboardData chargerMedecin(Long medecinId) {
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            LocalDate today = LocalDate.now();
            LocalDateTime debutJour = today.atStartOfDay();
            LocalDateTime finJour = today.plusDays(1).atStartOfDay();
            LocalDateTime debutHier = today.minusDays(1).atStartOfDay();
            LocalDateTime maintenant = LocalDateTime.now();

            long patients = queryLong(cn, "SELECT COUNT(*) FROM patient WHERE archive = FALSE");
            long consultJour = compterConsultationsPeriode(cn, medecinId, debutJour, finJour);
            long consultHier = compterConsultationsPeriode(cn, medecinId, debutHier, debutJour);

            long rdvAVenir = medecinId == null
                    ? queryLong(cn, "SELECT COUNT(*) FROM rdv WHERE debut >= ? AND statut NOT IN ('ANNULE','ANNULEE','TERMINE','TERMINEE')", maintenant)
                    : queryLong(cn, "SELECT COUNT(*) FROM rdv WHERE medecin_id = ? AND debut >= ? AND statut NOT IN ('ANNULE','ANNULEE','TERMINE','TERMINEE')", medecinId, maintenant);

            long ordonnances = queryLongSafe(cn, "SELECT COUNT(*) FROM ordonnance_module WHERE statut = 'ACTIF'")
                    + queryLongSafe(cn, "SELECT COUNT(*) FROM ordonnance");

            YearMonth ym = YearMonth.now();
            int dernierJour = ym.lengthOfMonth();
            int[] bornes = {1, 7, 14, 21, dernierJour};
            List<String> joursLabels = new ArrayList<>();
            List<Integer> activite = new ArrayList<>();
            int precedent = 1;
            for (int b : bornes) {
                joursLabels.add(String.valueOf(b));
                LocalDateTime d1 = ym.atDay(precedent).atStartOfDay();
                LocalDateTime d2 = ym.atDay(b).plusDays(1).atStartOfDay();
                long c = compterConsultationsPeriode(cn, medecinId, d1, d2);
                long r = medecinId == null
                        ? queryLong(cn, "SELECT COUNT(*) FROM rdv WHERE debut >= ? AND debut < ? AND statut NOT IN ('ANNULE','ANNULEE')", d1, d2)
                        : queryLong(cn, "SELECT COUNT(*) FROM rdv WHERE medecin_id = ? AND debut >= ? AND debut < ? AND statut NOT IN ('ANNULE','ANNULEE')", medecinId, d1, d2);
                activite.add((int) (c + r));
                precedent = Math.min(dernierJour, b + 1);
            }

            List<RdvItem> prochainsRdv = chargerProchainsRdv(cn, medecinId, 4);
            List<PatientRecentItem> patientsRecents = chargerPatientsRecents(cn, 4);
            Map<String, Integer> repartition = chargerRepartitionConsultations(cn, medecinId);

            long patientsEnAttente = medecinId == null
                    ? queryLongSafe(cn, "SELECT COUNT(*) FROM rdv WHERE DATE(debut) = CURDATE() AND statut IN ('EN_ATTENTE','APPELE')")
                    : queryLongSafe(cn, "SELECT COUNT(*) FROM rdv WHERE medecin_id = ? AND DATE(debut) = CURDATE() AND statut IN ('EN_ATTENTE','APPELE')", medecinId);

            long actesRealises = medecinId == null
                    ? queryLongSafe(cn, "SELECT COALESCE(SUM(quantite), 0) FROM consultation_module_intervention")
                            + queryLongSafe(cn, "SELECT COUNT(*) FROM intervention")
                    : queryLongSafe(cn, """
                            SELECT COALESCE(SUM(i.quantite), 0)
                            FROM consultation_module_intervention i
                            JOIN consultation_module c ON c.id = i.consultation_id
                            WHERE c.medecin_id = ?
                            """, medecinId)
                            + queryLongSafe(cn, """
                            SELECT COUNT(*)
                            FROM intervention i
                            JOIN consultation c ON c.id = i.consultation_id
                            WHERE c.medecin_id = ?
                            """, medecinId);

            LocalDate lundi = today.with(DayOfWeek.MONDAY);
            java.math.BigDecimal recetteJour = calculerRecettePeriode(cn, medecinId, debutJour, finJour);
            java.math.BigDecimal recetteSemaine = calculerRecettePeriode(cn, medecinId, lundi.atStartOfDay(), lundi.plusDays(7).atStartOfDay());
            java.math.BigDecimal recetteMois = calculerRecettePeriode(cn, medecinId, ym.atDay(1).atStartOfDay(), ym.plusMonths(1).atDay(1).atStartOfDay());

            return new MedecinDashboardData(
                    patients, consultJour, rdvAVenir, ordonnances,
                    "+0%", formatVariation(consultJour, consultHier), "+0%", "+0%",
                    joursLabels, activite, prochainsRdv, patientsRecents, repartition,
                    patientsEnAttente, actesRealises, recetteJour, recetteSemaine, recetteMois
            );
        } catch (SQLException ex) {
            return new MedecinDashboardData(
                    0, 0, 0, 0, "+0%", "+0%", "+0%", "+0%",
                    List.of("1", "7", "14", "21", "30"),
                    List.of(0, 0, 0, 0, 0),
                    List.of(), List.of(), Map.of(),
                    0, 0, java.math.BigDecimal.ZERO, java.math.BigDecimal.ZERO, java.math.BigDecimal.ZERO
            );
        }
    }

    public SecretaireDashboardData chargerSecretaire() {
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            LocalDate today = LocalDate.now();
            LocalDateTime debutJour = today.atStartOfDay();
            LocalDateTime finJour = today.plusDays(1).atStartOfDay();
            LocalDateTime debutHier = today.minusDays(1).atStartOfDay();

            long rdvJour = queryLong(cn,
                    "SELECT COUNT(*) FROM rdv WHERE debut >= ? AND debut < ? AND statut NOT IN ('ANNULE','ANNULEE')",
                    debutJour, finJour);
            long rdvHier = queryLong(cn,
                    "SELECT COUNT(*) FROM rdv WHERE debut >= ? AND debut < ? AND statut NOT IN ('ANNULE','ANNULEE')",
                    debutHier, debutJour);

            long patients = queryLong(cn, "SELECT COUNT(*) FROM patient WHERE archive = FALSE");
            long patientsJour = queryLong(cn,
                    "SELECT COUNT(*) FROM patient WHERE archive = FALSE AND date_creation >= ? AND date_creation < ?",
                    debutJour, finJour);

            long consultJour = compterConsultationsPeriode(cn, null, debutJour, finJour);
            long consultHier = compterConsultationsPeriode(cn, null, debutHier, debutJour);

            long ordonnances = queryLongSafe(cn,
                    "SELECT COUNT(*) FROM ordonnance_module WHERE statut = 'ACTIF' AND date_ordonnance >= ?",
                    java.sql.Date.valueOf(today.minusDays(7)));

            LocalDate lundi = today.with(DayOfWeek.MONDAY);
            LocalDateTime debutSem = lundi.atStartOfDay();
            LocalDateTime finSem = lundi.plusDays(7).atStartOfDay();
            List<RdvItem> rdvSemaine = chargerRdvPeriode(cn, debutSem, finSem);
            List<RdvItem> prochainsRdv = chargerProchainsRdv(cn, null, 4);
            List<PatientRecentItem> derniersPatients = chargerPatientsRecents(cn, 4);

            long patientsEnAttente = queryLongSafe(cn,
                    "SELECT COUNT(*) FROM rdv WHERE DATE(debut) = CURDATE() AND statut IN ('EN_ATTENTE','APPELE')");
            long facturesImprimees = queryLongSafe(cn,
                    "SELECT COALESCE(SUM(COALESCE(nb_impressions, 0)), 0) FROM facture");
            long rdvCrees = queryLongSafe(cn,
                    "SELECT COUNT(*) FROM rdv WHERE statut NOT IN ('ANNULE','ANNULEE')");
            long consultationsCloturees = queryLongSafe(cn,
                    "SELECT COUNT(*) FROM consultation WHERE statut IN ('TERMINEE','CLOTURE')")
                    + queryLongSafe(cn,
                    "SELECT COUNT(*) FROM consultation_module WHERE statut IN ('TERMINEE','CLOTURE')");
            String heuresTravail = calculerHeuresTravailJour(cn);

            return new SecretaireDashboardData(
                    rdvJour, patients, consultJour, ordonnances,
                    formatDelta(rdvJour - rdvHier),
                    formatDelta(patientsJour),
                    formatDelta(consultJour - consultHier),
                    lundi, rdvSemaine, prochainsRdv, derniersPatients,
                    patientsEnAttente, facturesImprimees, rdvCrees, consultationsCloturees, heuresTravail
            );
        } catch (SQLException ex) {
            return new SecretaireDashboardData(
                    0, 0, 0, 0, "+0", "+0", "+0",
                    LocalDate.now().with(DayOfWeek.MONDAY),
                    List.of(), List.of(), List.of(),
                    0, 0, 0, 0, "08:30–18:00"
            );
        }
    }

    private String calculerHeuresTravailJour(Connection cn) {
        try (PreparedStatement ps = cn.prepareStatement("""
                SELECT MIN(s.debut) AS debut_jour
                FROM session_utilisateur s
                JOIN utilisateurs u ON u.id_utilisateur = s.utilisateur_id
                JOIN roles r ON r.id_role = u.id_role AND r.code = 'SECRETAIRE'
                WHERE DATE(s.debut) = CURDATE()
                """);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next() && rs.getTimestamp("debut_jour") != null) {
                LocalDateTime debut = rs.getTimestamp("debut_jour").toLocalDateTime();
                Duration dur = Duration.between(debut, LocalDateTime.now());
                long mins = Math.max(1, dur.toMinutes());
                long h = mins / 60;
                long m = mins % 60;
                return h + "h " + String.format("%02d", m) + "m";
            }
        } catch (SQLException ignored) {
        }
        return "08:30–18:00";
    }

    private List<CabinetStatsItem> chargerStatsParCabinet(Connection cn) {
        List<CabinetStatsItem> list = new ArrayList<>();
        String sql = """
                SELECT c.id, c.nom,
                       (SELECT COUNT(*) FROM session_utilisateur s
                        JOIN utilisateurs u ON u.id_utilisateur = s.utilisateur_id
                        WHERE s.etat = 'ACTIVE' AND COALESCE(u.cabinet_id, 1) = c.id) AS sessions_actives,
                       (SELECT COUNT(*) FROM utilisateurs u
                        JOIN roles r ON r.id_role = u.id_role AND r.code = 'SECRETAIRE'
                        WHERE u.actif = TRUE AND COALESCE(u.cabinet_id, 1) = c.id) AS nb_secretaires,
                       (SELECT COUNT(*) FROM utilisateurs u
                        JOIN roles r ON r.id_role = u.id_role AND r.code = 'MEDECIN'
                        WHERE u.actif = TRUE AND COALESCE(u.cabinet_id, 1) = c.id) AS nb_medecins,
                       (SELECT COUNT(*) FROM patient p
                        WHERE p.archive = FALSE AND COALESCE(p.cabinet_id, 1) = c.id) AS nb_patients,
                       (SELECT COALESCE(SUM(pa.montant), 0.00)
                        FROM paiement pa
                        JOIN facture f ON f.id = pa.facture_id
                        JOIN situation_financiere sf ON sf.id = f.id_sf
                        JOIN dossier_medical dm ON dm.id = sf.id_dossier
                        JOIN patient p ON p.id = dm.patient_id
                        WHERE COALESCE(p.cabinet_id, 1) = c.id) AS chiffre_affaires
                FROM cabinet_medical c
                ORDER BY c.id ASC
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                java.math.BigDecimal ca = rs.getBigDecimal("chiffre_affaires");
                list.add(new CabinetStatsItem(
                        rs.getLong("id"),
                        rs.getString("nom"),
                        rs.getLong("sessions_actives"),
                        rs.getLong("nb_secretaires"),
                        rs.getLong("nb_medecins"),
                        rs.getLong("nb_patients"),
                        ca != null ? ca : java.math.BigDecimal.ZERO
                ));
            }
        } catch (SQLException ex) {
            java.util.logging.Logger.getLogger(JdbcDashboardRepository.class.getName())
                    .log(java.util.logging.Level.WARNING, "Échec chargement indicateurs par cabinet", ex);
        }
        return list;
    }

    private java.math.BigDecimal calculerRecettePeriode(
            Connection cn, Long medecinId, LocalDateTime debut, LocalDateTime fin) {
        String sql = medecinId == null
                ? "SELECT COALESCE(SUM(p.montant), 0.00) FROM paiement p WHERE p.date_paiement >= ? AND p.date_paiement < ?"
                : """
                  SELECT COALESCE(SUM(p.montant), 0.00)
                  FROM paiement p
                  JOIN facture f ON f.id = p.facture_id
                  JOIN consultation c ON c.id = f.consultation_id
                  WHERE c.medecin_id = ? AND p.date_paiement >= ? AND p.date_paiement < ?
                  """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            int idx = 1;
            if (medecinId != null) ps.setLong(idx++, medecinId);
            ps.setTimestamp(idx++, Timestamp.valueOf(debut));
            ps.setTimestamp(idx, Timestamp.valueOf(fin));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    var val = rs.getBigDecimal(1);
                    return val != null ? val : java.math.BigDecimal.ZERO;
                }
            }
        } catch (SQLException ignored) {
        }
        return java.math.BigDecimal.ZERO;
    }

    private long compterConsultationsPeriode(
            Connection cn, Long medecinId, LocalDateTime debut, LocalDateTime fin) {
        if (medecinId == null) {
            return queryLongSafe(cn,
                    "SELECT COUNT(*) FROM consultation_module WHERE date_consultation >= ? AND date_consultation < ? AND statut <> 'ANNULEE'",
                    debut, fin)
                    + queryLongSafe(cn,
                    "SELECT COUNT(*) FROM consultation WHERE date_consultation >= ? AND date_consultation < ? AND statut <> 'ANNULEE'",
                    debut, fin);
        }
        return queryLongSafe(cn,
                "SELECT COUNT(*) FROM consultation_module WHERE medecin_id = ? AND date_consultation >= ? AND date_consultation < ? AND statut <> 'ANNULEE'",
                medecinId, debut, fin)
                + queryLongSafe(cn,
                "SELECT COUNT(*) FROM consultation WHERE medecin_id = ? AND date_consultation >= ? AND date_consultation < ? AND statut <> 'ANNULEE'",
                medecinId, debut, fin);
    }

    private List<ActiviteItem> chargerActivitesRecentes(Connection cn) {
        List<ActiviteItem> list = new ArrayList<>();
        String sql = """
                SELECT a.action, a.ressource, a.detail, a.horodatage,
                       CONCAT(COALESCE(u.prenom,''), ' ', COALESCE(u.nom,'')) AS acteur
                FROM journal_audit a
                LEFT JOIN utilisateurs u ON u.id_utilisateur = a.utilisateur_id
                ORDER BY a.horodatage DESC
                LIMIT 5
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String action = rs.getString("action");
                String ressource = rs.getString("ressource");
                String detail = rs.getString("detail");
                String acteur = rs.getString("acteur");
                Timestamp ts = rs.getTimestamp("horodatage");
                String titre = (action == null ? "Action" : action)
                        + (ressource == null || ressource.isBlank() ? "" : " · " + ressource);
                String sous = (detail != null && !detail.isBlank())
                        ? detail
                        : (acteur == null || acteur.isBlank() ? "Système" : "par " + acteur.trim());
                list.add(new ActiviteItem(
                        titre,
                        tronquer(sous, 58),
                        ts == null ? "—" : tempsRelatif(ts.toLocalDateTime()),
                        ressource == null ? "SYSTEME" : ressource.toUpperCase(Locale.ROOT)
                ));
            }
        } catch (SQLException ignored) {
            // Ignore
        }
        return list;
    }

    private String chargerDerniereSauvegarde(Connection cn) {
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT date_creation FROM sauvegarde ORDER BY date_creation DESC LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                Timestamp ts = rs.getTimestamp(1);
                if (ts != null) {
                    LocalDateTime dt = ts.toLocalDateTime();
                    if (dt.toLocalDate().equals(LocalDate.now())) {
                        return "Aujourd'hui - " + dt.format(FMT_HEURE);
                    }
                    return dt.format(FMT_DATE_HEURE);
                }
            }
        } catch (SQLException ignored) {
            // Ignore
        }
        return "Aucune sauvegarde";
    }

    private List<RdvItem> chargerProchainsRdv(Connection cn, Long medecinId, int limit) {
        List<RdvItem> result = new ArrayList<>();
        String sql = medecinId == null
                ? """
                  SELECT r.id, r.debut, r.motif, r.statut, p.prenom, p.nom
                  FROM rdv r
                  JOIN dossier_medical d ON d.id = r.dossier_id
                  JOIN patient p ON p.id = d.patient_id
                  WHERE r.debut >= ? AND r.statut NOT IN ('ANNULE','ANNULEE')
                  ORDER BY r.debut ASC
                  LIMIT ?
                  """
                : """
                  SELECT r.id, r.debut, r.motif, r.statut, p.prenom, p.nom
                  FROM rdv r
                  JOIN dossier_medical d ON d.id = r.dossier_id
                  JOIN patient p ON p.id = d.patient_id
                  WHERE r.medecin_id = ? AND r.debut >= ? AND r.statut NOT IN ('ANNULE','ANNULEE')
                  ORDER BY r.debut ASC
                  LIMIT ?
                  """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            int idx = 1;
            if (medecinId != null) {
                ps.setLong(idx++, medecinId);
            }
            ps.setTimestamp(idx++, Timestamp.valueOf(LocalDate.now().atStartOfDay()));
            ps.setInt(idx, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDateTime debut = rs.getTimestamp("debut").toLocalDateTime();
                    String nom = (rs.getString("prenom") + " " + rs.getString("nom")).trim();
                    String motif = rs.getString("motif");
                    result.add(new RdvItem(
                            rs.getLong("id"),
                            debut.format(FMT_HEURE),
                            debut,
                            nom,
                            (motif == null || motif.isBlank()) ? "Consultation dentaire" : motif,
                            rs.getString("statut")
                    ));
                }
            }
        } catch (SQLException ignored) {
            // Ignore
        }
        return result;
    }

    private List<RdvItem> chargerRdvPeriode(Connection cn, LocalDateTime debut, LocalDateTime fin) {
        List<RdvItem> result = new ArrayList<>();
        String sql = """
                SELECT r.id, r.debut, r.motif, r.statut, p.prenom, p.nom
                FROM rdv r
                JOIN dossier_medical d ON d.id = r.dossier_id
                JOIN patient p ON p.id = d.patient_id
                WHERE r.debut >= ? AND r.debut < ? AND r.statut NOT IN ('ANNULE','ANNULEE')
                ORDER BY r.debut ASC
                LIMIT 40
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(debut));
            ps.setTimestamp(2, Timestamp.valueOf(fin));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LocalDateTime d = rs.getTimestamp("debut").toLocalDateTime();
                    String nom = (rs.getString("prenom") + " " + rs.getString("nom")).trim();
                    String motif = rs.getString("motif");
                    result.add(new RdvItem(
                            rs.getLong("id"),
                            d.format(FMT_HEURE),
                            d,
                            nom,
                            (motif == null || motif.isBlank()) ? "Consultation" : motif,
                            rs.getString("statut")
                    ));
                }
            }
        } catch (SQLException ignored) {
            // Ignore
        }
        return result;
    }

    private List<PatientRecentItem> chargerPatientsRecents(Connection cn, int limit) {
        List<PatientRecentItem> result = new ArrayList<>();
        String sql = """
                SELECT p.id, p.prenom, p.nom, p.date_naissance, p.date_creation,
                       (SELECT MAX(r.debut) FROM rdv r
                        JOIN dossier_medical d ON d.id = r.dossier_id
                        WHERE d.patient_id = p.id) AS dernier_rdv,
                       (SELECT r.motif FROM rdv r
                        JOIN dossier_medical d ON d.id = r.dossier_id
                        WHERE d.patient_id = p.id
                        ORDER BY r.debut DESC LIMIT 1) AS dernier_motif
                FROM patient p
                WHERE p.archive = FALSE
                ORDER BY COALESCE(dernier_rdv, p.date_creation) DESC
                LIMIT ?
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String nom = (rs.getString("prenom") + " " + rs.getString("nom")).trim();
                    java.sql.Date dob = rs.getDate("date_naissance");
                    int age = dob == null ? 0 : Period.between(dob.toLocalDate(), LocalDate.now()).getYears();
                    Timestamp dernier = rs.getTimestamp("dernier_rdv");
                    if (dernier == null) {
                        dernier = rs.getTimestamp("date_creation");
                    }
                    String visite = formatDateVisite(dernier == null ? null : dernier.toLocalDateTime().toLocalDate());
                    String motif = rs.getString("dernier_motif");
                    String tag = (motif == null || motif.isBlank()) ? "Consultation" : tronquer(motif, 18);
                    result.add(new PatientRecentItem(rs.getLong("id"), nom, Math.max(0, age), visite, tag));
                }
            }
        } catch (SQLException ignored) {
            // Ignore
        }
        return result;
    }

    private Map<String, Integer> chargerRepartitionConsultations(Connection cn, Long medecinId) {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = medecinId == null
                ? """
                  SELECT a.categorie, COUNT(*) AS nb
                  FROM consultation_module_intervention i
                  JOIN consultation_module_acte a ON a.id = i.id_acte
                  GROUP BY a.categorie
                  ORDER BY nb DESC
                  LIMIT 4
                  """
                : """
                  SELECT a.categorie, COUNT(*) AS nb
                  FROM consultation_module_intervention i
                  JOIN consultation_module c ON c.id = i.id_consultation
                  JOIN consultation_module_acte a ON a.id = i.id_acte
                  WHERE c.medecin_id = ?
                  GROUP BY a.categorie
                  ORDER BY nb DESC
                  LIMIT 4
                  """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            if (medecinId != null) {
                ps.setLong(1, medecinId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String cat = rs.getString("categorie");
                    int nb = rs.getInt("nb");
                    if (nb > 0) {
                        map.put(cat == null || cat.isBlank() ? "Autres soins" : cat, nb);
                    }
                }
            }
        } catch (SQLException ignored) {
            // Fallback
        }
        if (map.isEmpty()) {
            String fallback = medecinId == null
                    ? "SELECT statut, COUNT(*) AS nb FROM consultation_module GROUP BY statut"
                    : "SELECT statut, COUNT(*) AS nb FROM consultation_module WHERE medecin_id = ? GROUP BY statut";
            try (PreparedStatement ps = cn.prepareStatement(fallback)) {
                if (medecinId != null) {
                    ps.setLong(1, medecinId);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int nb = rs.getInt("nb");
                        if (nb > 0) {
                            map.put(libelleStatut(rs.getString("statut")), nb);
                        }
                    }
                }
            } catch (SQLException ignored) {
                // Ignore
            }
        }
        return map;
    }

    private long queryLong(Connection cn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    private long queryLongSafe(Connection cn, String sql, Object... params) {
        try {
            return queryLong(cn, sql, params);
        } catch (SQLException ex) {
            return 0L;
        }
    }

    private void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            if (p instanceof LocalDateTime ldt) {
                ps.setTimestamp(i + 1, Timestamp.valueOf(ldt));
            } else if (p instanceof Long l) {
                ps.setLong(i + 1, l);
            } else if (p instanceof java.sql.Date d) {
                ps.setDate(i + 1, d);
            } else {
                ps.setObject(i + 1, p);
            }
        }
    }

    private static String formatVariation(long actuel, long precedent) {
        if (precedent <= 0) {
            return actuel > 0 ? "+" + actuel : "+0%";
        }
        long pct = Math.round(((actuel - precedent) * 100.0) / precedent);
        return (pct >= 0 ? "+" : "") + pct + "%";
    }

    private static String formatDelta(long delta) {
        return (delta >= 0 ? "+" : "") + delta;
    }

    private static String formatDateVisite(LocalDate d) {
        if (d == null) {
            return "Nouveau";
        }
        LocalDate today = LocalDate.now();
        if (d.equals(today)) {
            return "Aujourd'hui";
        }
        if (d.equals(today.minusDays(1))) {
            return "Hier";
        }
        return d.format(FMT_DATE);
    }

    private static String tempsRelatif(LocalDateTime dt) {
        Duration d = Duration.between(dt, LocalDateTime.now());
        long mins = Math.max(0, d.toMinutes());
        if (mins < 1) {
            return "À l'instant";
        }
        if (mins < 60) {
            return "Il y a " + mins + " min";
        }
        long heures = d.toHours();
        if (heures < 24) {
            return "Il y a " + heures + " h";
        }
        return dt.format(FMT_DATE);
    }

    private static String libelleStatut(String statut) {
        if (statut == null) {
            return "Autres soins";
        }
        return switch (statut) {
            case "TERMINEE" -> "Consultations terminées";
            case "EN_COURS" -> "Consultations en cours";
            case "SUSPENDUE" -> "Consultations suspendues";
            default -> statut;
        };
    }

    private static String capitaliser(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static String tronquer(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
