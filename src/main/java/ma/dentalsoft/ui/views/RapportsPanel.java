package ma.dentalsoft.ui.views;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.DonutChartPanel;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.DonutSlice;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.IconKind;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.KpiCard;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.LineChartPanel;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.Series;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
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

/**
 * Écran dédié « Rapports & Statistiques » : synthèse financière et clinique par période,
 * graphiques d'évolution, répartition des RDV par statut et export CSV.
 */
public final class RapportsPanel extends JPanel {

    private final JComboBox<String> periodeCombo = new JComboBox<>(
            new String[]{"6 derniers mois", "3 derniers mois", "12 derniers mois"});
    private final KpiCard kpiPatients = new KpiCard(IconKind.PATIENTS, "Patients actifs", "0", "");
    private final KpiCard kpiRdv = new KpiCard(IconKind.CALENDAR, "RDV sur la période", "0", "");
    private final KpiCard kpiConsults = new KpiCard(IconKind.DOCUMENT, "Consultations réalisées", "0", "");
    private final KpiCard kpiRecettes = new KpiCard(IconKind.CHECK, "Recettes encaissées (MAD)", "0", "");
    private final LineChartPanel chartEvolution = new LineChartPanel(true);
    private final DonutChartPanel donutStatuts = new DonutChartPanel("RDV");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"Acte clinique", "Catégorie", "Nb réalisés", "Montant total"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tableActes = new JTable(tableModel);

    public RapportsPanel() {
        initUi();
        charger();
    }

    private void initUi() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel titre = new JLabel("Rapports & Statistiques");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sous = new JLabel("Analyse de l'activité clinique, des rendez-vous et des recettes du cabinet.");
        sous.setFont(UiTypography.body());
        sous.setForeground(UiColors.SECONDARY);

        JPanel titres = new JPanel(new BorderLayout(0, 2));
        titres.setOpaque(false);
        titres.add(titre, BorderLayout.NORTH);
        titres.add(sous, BorderLayout.SOUTH);

        JButton btnExport = ButtonFactory.create("Exporter CSV", ButtonStyles.PRIMARY);
        JButton btnActualiser = ButtonFactory.create("Actualiser", ButtonStyles.SECONDARY);
        periodeCombo.addActionListener(e -> charger());
        btnActualiser.addActionListener(e -> charger());
        btnExport.addActionListener(e -> exporterCsv());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(new JLabel("Période :"));
        actions.add(periodeCombo);
        actions.add(btnExport);
        actions.add(btnActualiser);

        JPanel entete = new JPanel(new BorderLayout(12, 0));
        entete.setOpaque(false);
        entete.add(titres, BorderLayout.WEST);
        entete.add(actions, BorderLayout.EAST);

        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        kpis.add(kpiPatients);
        kpis.add(kpiRdv);
        kpis.add(kpiConsults);
        kpis.add(kpiRecettes);

        JPanel haut = new JPanel(new BorderLayout(0, 14));
        haut.setOpaque(false);
        haut.add(entete, BorderLayout.NORTH);
        haut.add(kpis, BorderLayout.CENTER);
        add(haut, BorderLayout.NORTH);

        CardPanel carteCourbe = new CardPanel(new BorderLayout(0, 8), 16, 14);
        carteCourbe.add(DashboardCharts.sectionHeader(IconKind.CHART, "Évolution mensuelle", null, null), BorderLayout.NORTH);
        carteCourbe.add(chartEvolution, BorderLayout.CENTER);

        CardPanel carteDonut = new CardPanel(new BorderLayout(0, 8), 16, 14);
        carteDonut.add(DashboardCharts.sectionHeader(IconKind.CALENDAR, "Répartition des RDV par statut", null, null), BorderLayout.NORTH);
        carteDonut.add(donutStatuts, BorderLayout.CENTER);

        JPanel milieu = new JPanel(new GridLayout(1, 2, 14, 0));
        milieu.setOpaque(false);
        milieu.add(carteCourbe);
        milieu.add(carteDonut);

        CardPanel carteTable = new CardPanel(new BorderLayout(0, 8), 16, 14);
        carteTable.add(DashboardCharts.sectionHeader(IconKind.REPORT, "Actes cliniques réalisés", null, null), BorderLayout.NORTH);
        TableStyler.applyTo(tableActes);
        carteTable.add(new JScrollPane(tableActes), BorderLayout.CENTER);

        JPanel centre = new JPanel(new GridLayout(2, 1, 0, 14));
        centre.setOpaque(false);
        centre.add(milieu);
        centre.add(carteTable);
        add(centre, BorderLayout.CENTER);
    }

    private int nbMoisSelectionne() {
        return switch (periodeCombo.getSelectedIndex()) {
            case 1 -> 3;
            case 2 -> 12;
            default -> 6;
        };
    }

    private void charger() {
        int nbMois = nbMoisSelectionne();
        new SwingWorker<RapportData, Void>() {
            @Override
            protected RapportData doInBackground() {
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

            @Override
            protected void done() {
                try {
                    RapportData d = get();
                    kpiPatients.setDonnees(d.patients(), "");
                    kpiRdv.setDonnees(d.totalRdv(), "");
                    kpiConsults.setDonnees(d.totalCons(), "");
                    kpiRecettes.setDonnees(d.recettes().longValue(), "");

                    chartEvolution.setData(d.labels(), List.of(
                            new Series("Rendez-vous", DashboardCharts.NAVY, d.sRdv(), true),
                            new Series("Consultations", DashboardCharts.TEAL, d.sCons(), true)
                    ));

                    Color[] pal = {DashboardCharts.NAVY, DashboardCharts.TEAL, DashboardCharts.SKY, DashboardCharts.PURPLE};
                    List<DonutSlice> slices = new ArrayList<>();
                    int i = 0;
                    for (var e : d.statuts().entrySet()) {
                        slices.add(new DonutSlice(e.getKey(), e.getValue(), pal[i++ % pal.length]));
                    }
                    donutStatuts.setSlices(slices);

                    tableModel.setRowCount(0);
                    for (Object[] row : d.lignesActes()) {
                        tableModel.addRow(row);
                    }
                } catch (Exception ignored) {
                    // Ignore
                }
            }
        }.execute();
    }

    private void exporterCsv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("rapport_dentalsoft.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try (PrintWriter pw = new PrintWriter(fc.getSelectedFile(), StandardCharsets.UTF_8)) {
            pw.println("Acte clinique;Categorie;Nombre;Montant total");
            for (int r = 0; r < tableModel.getRowCount(); r++) {
                pw.printf("%s;%s;%s;%s%n",
                        tableModel.getValueAt(r, 0),
                        tableModel.getValueAt(r, 1),
                        tableModel.getValueAt(r, 2),
                        tableModel.getValueAt(r, 3));
            }
            JOptionPane.showMessageDialog(this, "Rapport exporté avec succès.", "Export CSV", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur d'export : " + ex.getMessage(), "Export CSV", JOptionPane.ERROR_MESSAGE);
        }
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

    private record RapportData(
            long patients, long totalRdv, long totalCons, BigDecimal recettes,
            List<String> labels, List<Integer> sRdv, List<Integer> sCons,
            Map<String, Integer> statuts, List<Object[]> lignesActes) {}
}
