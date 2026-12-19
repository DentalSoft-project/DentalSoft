package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.dto.JourIndisponibleDTO;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.IndisponibiliteController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.concurrent.ExecutionException;

/**
 * Panneau de gestion des jours d'indisponibilité d'un médecin par mois.
 */
public class IndisponibilitePanel extends JPanel {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter MOIS_FORMAT =
            DateTimeFormatter.ofPattern("MM/uuuu");

    private final IndisponibiliteController controller;
    private final Long medecinId;
    private final Runnable apresChangement;

    private YearMonth moisCourant = YearMonth.now();
    private JTable table;
    private DefaultTableModel tableModel;
    private JButton btnPrecedent;
    private JButton btnSuivant;
    private JButton btnAjouter;
    private JButton btnSupprimer;
    private JLabel lblMois;
    private JLabel lblInfo;

    public IndisponibilitePanel(IndisponibiliteController controller, Long medecinId) {
        this(controller, medecinId, () -> { });
    }

    public IndisponibilitePanel(
            IndisponibiliteController controller, Long medecinId, Runnable apresChangement) {
        this.controller = controller;
        this.medecinId = medecinId;
        this.apresChangement = apresChangement == null ? () -> { } : apresChangement;
        initComponents();
        chargerDonnees();
    }

    private void initComponents() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JPanel panelHaut = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panelHaut.setOpaque(false);

        btnPrecedent = ButtonFactory.create("<", ButtonStyles.OUTLINED);
        lblMois = new JLabel(moisCourant.format(MOIS_FORMAT));
        lblMois.setFont(UiTypography.bold(13));
        lblMois.setForeground(UiColors.PRIMARY);
        btnSuivant = ButtonFactory.create(">", ButtonStyles.OUTLINED);
        btnAjouter = ButtonFactory.create("Ajouter un jour", ButtonStyles.PRIMARY);
        btnSupprimer = ButtonFactory.create("Supprimer", ButtonStyles.DANGER);
        lblInfo = new JLabel("Chargement…");
        lblInfo.setFont(UiTypography.caption());
        lblInfo.setForeground(UiColors.SECONDARY);

        SessionManager session = SessionManager.getInstance();
        btnAjouter.setEnabled(session.peut(Permission.AGENDA_CREER));
        btnSupprimer.setEnabled(session.peut(Permission.AGENDA_SUPPRIMER));

        panelHaut.add(btnPrecedent);
        panelHaut.add(lblMois);
        panelHaut.add(btnSuivant);
        panelHaut.add(Box.createHorizontalStrut(12));
        panelHaut.add(btnAjouter);
        panelHaut.add(btnSupprimer);
        panelHaut.add(Box.createHorizontalStrut(12));
        panelHaut.add(lblInfo);

        String[] colonnes = {"ID", "Date", "Motif"};
        tableModel = new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableStyler.applyTo(table);

        CardPanel carte = new CardPanel(new BorderLayout(0, 10));
        carte.add(panelHaut, BorderLayout.NORTH);
        carte.add(new JScrollPane(table), BorderLayout.CENTER);
        add(carte, BorderLayout.CENTER);

        btnPrecedent.addActionListener(e -> {
            moisCourant = moisCourant.minusMonths(1);
            lblMois.setText(moisCourant.format(MOIS_FORMAT));
            chargerDonnees();
        });
        btnSuivant.addActionListener(e -> {
            moisCourant = moisCourant.plusMonths(1);
            lblMois.setText(moisCourant.format(MOIS_FORMAT));
            chargerDonnees();
        });

        btnAjouter.addActionListener(e -> ajouterJour());
        btnSupprimer.addActionListener(e -> supprimerSelection());
    }

    private void ajouterJour() {
        String dateStr = JOptionPane.showInputDialog(
                this, "Date d'indisponibilité (jj/mm/aaaa) :", LocalDate.now().format(DATE_FORMAT));
        if (dateStr == null || dateStr.isBlank()) {
            return;
        }
        String motif = JOptionPane.showInputDialog(this, "Motif (optionnel) :", "Congé");

        LocalDate date;
        try {
            date = LocalDate.parse(dateStr.trim(), DATE_FORMAT);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Format de date invalide (jj/mm/aaaa).",
                    "Erreur", JOptionPane.WARNING_MESSAGE);
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                controller.ajouter(medecinId, date, motif);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    moisCourant = YearMonth.from(date);
                    lblMois.setText(moisCourant.format(MOIS_FORMAT));
                    chargerDonnees();
                    apresChangement.run();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private void supprimerSelection() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un jour indisponible.",
                    "Attention", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Long id = (Long) tableModel.getValueAt(row, 0);
        int confirm = JOptionPane.showConfirmDialog(
                this, "Supprimer ce jour d'indisponibilité ?", "Confirmation", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                controller.supprimer(id);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    chargerDonnees();
                    apresChangement.run();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private void chargerDonnees() {
        lblInfo.setText("Chargement…");
        new SwingWorker<List<JourIndisponibleDTO>, Void>() {
            @Override
            protected List<JourIndisponibleDTO> doInBackground() throws Exception {
                return controller.listerParMois(medecinId, moisCourant.getYear(), moisCourant.getMonthValue());
            }

            @Override
            protected void done() {
                try {
                    List<JourIndisponibleDTO> jours = get();
                    tableModel.setRowCount(0);
                    for (JourIndisponibleDTO j : jours) {
                        tableModel.addRow(new Object[]{
                                j.getId(),
                                j.getDateJour().format(DATE_FORMAT),
                                j.getMotif() == null ? "—" : j.getMotif()
                        });
                    }
                    lblInfo.setText(jours.isEmpty()
                            ? "Aucun jour bloqué sur ce mois."
                            : jours.size() + " jour(s) bloqué(s).");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    lblInfo.setText("Erreur de chargement.");
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private void afficherErreur(Throwable cause) {
        String message = cause == null || cause.getMessage() == null
                ? "Erreur lors de l'opération."
                : cause.getMessage();
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
