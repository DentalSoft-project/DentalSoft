package ma.dentalsoft.ui.views;

import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcRapportRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcRapportRepository.RapportData;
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
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Écran dédié « Rapports & Statistiques » sans SQL direct (délègue à {@link JdbcRapportRepository}).
 */
public final class RapportsPanel extends JPanel {

    private final JdbcRapportRepository repository = new JdbcRapportRepository();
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
                return repository.chargerRapport(nbMois);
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
}
