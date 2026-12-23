package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.dto.ChargeDTO;
import ma.dentalsoft.dto.SituationFinanciereDTO;
import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.ChargeController;
import ma.dentalsoft.ui.controllers.SituationFinanciereController;
import ma.dentalsoft.ui.controllers.StatistiqueController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.DonutChartPanel;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.DonutSlice;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * Onglets complémentaires de l'écran Caisse & Facturation (M6) :
 * - Charges du cabinet (filtrage par période, total, ajout d'une charge)
 * - Situation financière par dossier patient (crédit/reste dû, statut, réinitialisation)
 * - Répartition financière sur une période (Recettes vs Charges vs Solde net + Donut)
 */
final class FinanceTabsPanel {

    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private FinanceTabsPanel() {}

    // =========================================================================
    // ONGLET 2 : CHARGES DU CABINET
    // =========================================================================

    static JPanel creerOngletCharges(SessionManager session, ChargeController chargeController) {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(UiColors.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        JComboBox<String> cmbPeriode = new JComboBox<>(
                new String[]{"Toutes les charges", "Ce mois", "3 derniers mois", "Cette année"});
        JLabel lblTotal = new JLabel("Total période : 0,00 MAD");
        lblTotal.setFont(UiTypography.bold(13));
        lblTotal.setForeground(UiColors.PRIMARY);

        JButton btnNouvelle = ButtonFactory.create("+ Nouvelle charge", ButtonStyles.PRIMARY);
        btnNouvelle.setEnabled(session.peut(Permission.CHARGES_CREER));
        JButton btnActualiser = ButtonFactory.create("Rafraîchir", ButtonStyles.SECONDARY);

        JPanel barre = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        barre.setOpaque(false);
        barre.add(new JLabel("Période :"));
        barre.add(cmbPeriode);
        barre.add(btnNouvelle);
        barre.add(btnActualiser);

        CardPanel haut = new CardPanel(new BorderLayout(12, 0), 12, 12);
        haut.add(barre, BorderLayout.WEST);
        haut.add(lblTotal, BorderLayout.EAST);
        root.add(haut, BorderLayout.NORTH);

        DefaultTableModel model = modeleNonEditable("ID", "Date", "Titre", "Description", "Montant");
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableStyler.applyTo(table);
        CardPanel carte = new CardPanel(new BorderLayout(), 12, 12);
        carte.add(new JScrollPane(table), BorderLayout.CENTER);
        root.add(carte, BorderLayout.CENTER);

        Runnable charger = () -> new SwingWorker<List<ChargeDTO>, Void>() {
            @Override
            protected List<ChargeDTO> doInBackground() throws Exception {
                LocalDate today = LocalDate.now();
                return switch (cmbPeriode.getSelectedIndex()) {
                    case 1 -> chargeController.listerChargesParPeriode(today.withDayOfMonth(1), today);
                    case 2 -> chargeController.listerChargesParPeriode(today.minusMonths(3), today);
                    case 3 -> chargeController.listerChargesParPeriode(today.withDayOfYear(1), today);
                    default -> chargeController.listerToutesCharges();
                };
            }

            @Override
            protected void done() {
                try {
                    List<ChargeDTO> charges = get();
                    model.setRowCount(0);
                    BigDecimal total = BigDecimal.ZERO;
                    for (ChargeDTO c : charges) {
                        if (c.montant() != null) {
                            total = total.add(c.montant());
                        }
                        model.addRow(new Object[]{
                                c.id(),
                                c.dateCharge() == null ? "—" : c.dateCharge().format(FMT_DATE_HEURE),
                                c.titre(),
                                c.description() == null ? "—" : c.description(),
                                DisplayFormats.formatAmount(c.montant())
                        });
                    }
                    lblTotal.setText("Total période : " + DisplayFormats.formatAmount(total)
                            + " (" + charges.size() + " charge(s))");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    lblTotal.setText("Chargement impossible : "
                            + (ex.getCause() == null ? "" : ex.getCause().getMessage()));
                }
            }
        }.execute();

        cmbPeriode.addActionListener(e -> charger.run());
        btnActualiser.addActionListener(e -> charger.run());
        btnNouvelle.addActionListener(e -> {
            JTextField txtTitre = new JTextField(22);
            JTextField txtDesc = new JTextField(22);
            JTextField txtMontant = new JTextField(12);
            JTextField txtDate = new JTextField(LocalDate.now().format(FMT_DATE), 12);

            JPanel form = new JPanel(new GridBagLayout());
            GridBagConstraints g = new GridBagConstraints();
            g.insets = new Insets(4, 4, 4, 4);
            g.fill = GridBagConstraints.HORIZONTAL;
            g.gridx = 0; g.gridy = 0; form.add(new JLabel("Titre * :"), g);
            g.gridx = 1; form.add(txtTitre, g);
            g.gridx = 0; g.gridy = 1; form.add(new JLabel("Description :"), g);
            g.gridx = 1; form.add(txtDesc, g);
            g.gridx = 0; g.gridy = 2; form.add(new JLabel("Montant (MAD) * :"), g);
            g.gridx = 1; form.add(txtMontant, g);
            g.gridx = 0; g.gridy = 3; form.add(new JLabel("Date (jj/mm/aaaa) :"), g);
            g.gridx = 1; form.add(txtDate, g);

            if (JOptionPane.showConfirmDialog(root, form, "Enregistrer une charge",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
                return;
            }
            try {
                String titre = txtTitre.getText().trim();
                BigDecimal montant = new BigDecimal(txtMontant.getText().trim().replace(",", "."));
                LocalDate date = LocalDate.parse(txtDate.getText().trim(), FMT_DATE);
                chargeController.enregistrerCharge(titre, txtDesc.getText().trim(), montant, date.atTime(10, 0));
                charger.run();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(root, "Erreur : " + ex.getMessage(),
                        "Charge", JOptionPane.ERROR_MESSAGE);
            }
        });

        charger.run();
        return root;
    }

    // =========================================================================
    // ONGLET 3 : SITUATION FINANCIÈRE PATIENTS
    // =========================================================================

    static JPanel creerOngletSituationFinanciere(
            SessionManager session, SituationFinanciereController sfController) {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(UiColors.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        JLabel lblResume = new JLabel("Chargement des situations financières…");
        lblResume.setFont(UiTypography.bold(12));
        lblResume.setForeground(UiColors.PRIMARY);
        JButton btnActualiser = ButtonFactory.create("Rafraîchir", ButtonStyles.SECONDARY);
        JButton btnReinit = ButtonFactory.create("Réinitialiser sélection", ButtonStyles.DANGER);
        btnReinit.setEnabled(false);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(btnReinit);
        actions.add(btnActualiser);

        CardPanel haut = new CardPanel(new BorderLayout(12, 0), 12, 12);
        haut.add(lblResume, BorderLayout.WEST);
        haut.add(actions, BorderLayout.EAST);
        root.add(haut, BorderLayout.NORTH);

        DefaultTableModel model = modeleNonEditable(
                "ID", "Dossier #", "Total actes", "Total payé", "Crédit / Reste dû", "Statut", "Promo");
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableStyler.applyTo(table);
        CardPanel carte = new CardPanel(new BorderLayout(), 12, 12);
        carte.add(new JScrollPane(table), BorderLayout.CENTER);
        root.add(carte, BorderLayout.CENTER);

        final List<SituationFinanciereDTO> liste = new ArrayList<>();
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int r = table.getSelectedRow();
                btnReinit.setEnabled(r >= 0 && r < liste.size() && session.peut(Permission.CAISSE_MODIFIER));
            }
        });

        Runnable charger = () -> new SwingWorker<List<SituationFinanciereDTO>, Void>() {
            @Override
            protected List<SituationFinanciereDTO> doInBackground() throws Exception {
                return sfController.listerSituationsFinancieres();
            }

            @Override
            protected void done() {
                try {
                    List<SituationFinanciereDTO> res = get();
                    liste.clear();
                    liste.addAll(res);
                    model.setRowCount(0);
                    BigDecimal totalCredit = BigDecimal.ZERO;
                    for (SituationFinanciereDTO s : res) {
                        if (s.credit() != null) {
                            totalCredit = totalCredit.add(s.credit());
                        }
                        model.addRow(new Object[]{
                                s.id(),
                                s.dossierId(),
                                DisplayFormats.formatAmount(s.totalActes()),
                                DisplayFormats.formatAmount(s.totalPaye()),
                                DisplayFormats.formatAmount(s.credit()),
                                s.statut() == null ? "—" : s.statut(),
                                s.enPromo() == null ? "NON" : s.enPromo()
                        });
                    }
                    lblResume.setText(res.size() + " dossier(s) · Total crédits / restes dus : "
                            + DisplayFormats.formatAmount(totalCredit));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    lblResume.setText("Erreur : " + (ex.getCause() == null ? "" : ex.getCause().getMessage()));
                }
            }
        }.execute();

        btnActualiser.addActionListener(e -> charger.run());
        btnReinit.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0 || row >= liste.size()) {
                return;
            }
            SituationFinanciereDTO sf = liste.get(row);
            if (JOptionPane.showConfirmDialog(root,
                    "Réinitialiser la situation financière du dossier #" + sf.dossierId() + " ?",
                    "Confirmation", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return;
            }
            try {
                sfController.reinitialiserSituationFinanciere(sf.id());
                charger.run();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(root, "Erreur : " + ex.getMessage(),
                        "Situation financière", JOptionPane.ERROR_MESSAGE);
            }
        });

        charger.run();
        return root;
    }

    // =========================================================================
    // ONGLET 4 : RÉPARTITION FINANCIÈRE SUR LA PÉRIODE
    // =========================================================================

    static JPanel creerOngletRepartitionPeriode(
            SessionManager session, StatistiqueController statController) {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(UiColors.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        JComboBox<String> cmbPreset = new JComboBox<>(
                new String[]{"Ce mois", "Aujourd'hui", "Cette semaine", "Cette année", "Personnalisée"});
        JTextField txtDebut = new JTextField(LocalDate.now().withDayOfMonth(1).format(FMT_DATE), 9);
        JTextField txtFin = new JTextField(LocalDate.now().format(FMT_DATE), 9);
        JButton btnCalculer = ButtonFactory.create("Calculer", ButtonStyles.PRIMARY);

        JPanel barre = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        barre.setOpaque(false);
        barre.add(new JLabel("Période :"));
        barre.add(cmbPreset);
        barre.add(new JLabel("Du :"));
        barre.add(txtDebut);
        barre.add(new JLabel("Au :"));
        barre.add(txtFin);
        barre.add(btnCalculer);
        CardPanel carteFiltre = new CardPanel(new BorderLayout(), 12, 12);
        carteFiltre.add(barre, BorderLayout.CENTER);
        root.add(carteFiltre, BorderLayout.NORTH);

        JLabel lblRecettes = new JLabel("0,00 MAD");
        JLabel lblCharges = new JLabel("—");
        JLabel lblSolde = new JLabel("—");
        JLabel lblImpayes = new JLabel("0,00 MAD");

        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 0));
        kpis.setOpaque(false);
        kpis.add(carteKpi("Recettes encaissées", lblRecettes));
        kpis.add(carteKpi("Charges sur la période", lblCharges));
        kpis.add(carteKpi("Solde net (Recettes - Charges)", lblSolde));
        kpis.add(carteKpi("Impayés cumulés", lblImpayes));

        DonutChartPanel donut = new DonutChartPanel("MAD");
        CardPanel carteDonut = new CardPanel(new BorderLayout(0, 10), 18, 14);
        carteDonut.add(DashboardCharts.sectionHeader(
                DashboardCharts.IconKind.CHART, "Répartition financière sur la période", null, null), BorderLayout.NORTH);
        carteDonut.add(donut, BorderLayout.CENTER);

        JPanel centre = new JPanel(new BorderLayout(0, 14));
        centre.setOpaque(false);
        centre.add(kpis, BorderLayout.NORTH);
        centre.add(carteDonut, BorderLayout.CENTER);
        root.add(centre, BorderLayout.CENTER);

        Runnable calculer = () -> {
            LocalDate d1;
            LocalDate d2;
            try {
                d1 = LocalDate.parse(txtDebut.getText().trim(), FMT_DATE);
                d2 = LocalDate.parse(txtFin.getText().trim(), FMT_DATE);
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(root, "Format de date invalide (jj/mm/aaaa).",
                        "Période", JOptionPane.WARNING_MESSAGE);
                return;
            }
            new SwingWorker<StatistiqueDTO, Void>() {
                @Override
                protected StatistiqueDTO doInBackground() throws Exception {
                    return statController.obtenirStatistiques(d1, d2);
                }

                @Override
                protected void done() {
                    try {
                        StatistiqueDTO st = get();
                        lblRecettes.setText(DisplayFormats.formatAmount(st.totalRecettes()));
                        lblCharges.setText(st.totalCharges() == null
                                ? "Réservé Médecin" : DisplayFormats.formatAmount(st.totalCharges()));
                        lblSolde.setText(st.solde() == null
                                ? "Réservé Médecin" : DisplayFormats.formatAmount(st.solde()));
                        lblImpayes.setText(st.nombreFacturesImpayees() + " ("
                                + DisplayFormats.formatAmount(st.montantImpayes()) + ")");

                        List<DonutSlice> slices = new ArrayList<>();
                        int rec = st.totalRecettes() == null ? 0 : st.totalRecettes().intValue();
                        int chg = st.totalCharges() == null ? 0 : st.totalCharges().intValue();
                        int imp = st.montantImpayes() == null ? 0 : st.montantImpayes().intValue();
                        slices.add(new DonutSlice("Recettes encaissées", Math.max(0, rec), DashboardCharts.TEAL));
                        if (st.totalCharges() != null) {
                            slices.add(new DonutSlice("Charges", Math.max(0, chg), DashboardCharts.NAVY));
                        }
                        slices.add(new DonutSlice("Impayés", Math.max(0, imp), DashboardCharts.PURPLE));
                        donut.setSlices(slices);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    } catch (ExecutionException ex) {
                        JOptionPane.showMessageDialog(root,
                                ex.getCause() == null ? "Erreur" : ex.getCause().getMessage(),
                                "Répartition période", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }.execute();
        };

        cmbPreset.addActionListener(e -> {
            LocalDate today = LocalDate.now();
            switch (cmbPreset.getSelectedIndex()) {
                case 0 -> {
                    txtDebut.setText(today.withDayOfMonth(1).format(FMT_DATE));
                    txtFin.setText(today.format(FMT_DATE));
                }
                case 1 -> {
                    txtDebut.setText(today.format(FMT_DATE));
                    txtFin.setText(today.format(FMT_DATE));
                }
                case 2 -> {
                    LocalDate lun = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                    txtDebut.setText(lun.format(FMT_DATE));
                    txtFin.setText(lun.plusDays(6).format(FMT_DATE));
                }
                case 3 -> {
                    txtDebut.setText(today.withDayOfYear(1).format(FMT_DATE));
                    txtFin.setText(today.format(FMT_DATE));
                }
                default -> { return; }
            }
            calculer.run();
        });
        btnCalculer.addActionListener(e -> calculer.run());
        calculer.run();
        return root;
    }

    private static CardPanel carteKpi(String titre, JLabel valeur) {
        CardPanel c = new CardPanel(new BorderLayout(0, 4), 14, 12);
        JLabel t = new JLabel(titre);
        t.setFont(UiTypography.caption());
        t.setForeground(UiColors.SECONDARY);
        valeur.setFont(UiTypography.sectionTitle());
        valeur.setForeground(UiColors.PRIMARY);
        c.add(t, BorderLayout.NORTH);
        c.add(valeur, BorderLayout.CENTER);
        return c;
    }

    private static DefaultTableModel modeleNonEditable(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
