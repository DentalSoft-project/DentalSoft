package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.MedecinOptionDTO;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.RendezVousController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/**
 * Panneau de gestion des rendez-vous : liste filtrée par médecin/période,
 * planification, confirmation, arrivée, annulation, bascule vers AgendaFX et démarrage de consultation.
 */
public class RendezVousPanel extends JPanel {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final RendezVousController controller;
    private final SessionManager session;
    private final Long medecinInitial;
    private final Runnable ouvrirAgendaAction;

    private final DefaultComboBoxModel<MedecinOptionDTO> modeleMedecins = new DefaultComboBoxModel<>();
    private final JComboBox<MedecinOptionDTO> cmbMedecin = new JComboBox<>(modeleMedecins);
    private final JComboBox<String> cmbPeriode = new JComboBox<>(
            new String[]{"Tous les RDV", "À venir", "Ce mois", "Cette semaine", "Aujourd'hui"});

    private JTable tableRdv;
    private DefaultTableModel tableModel;
    private JButton btnNouveau;
    private JButton btnRafraichir;
    private JButton btnConfirmer;
    private JButton btnAnnuler;
    private JButton btnMarquerArrivee;
    private JButton btnDemarrerConsultation;
    private JButton btnVoirAgenda;
    private JLabel lblInfo;

    private List<RendezVousRow> rdvList = List.of();
    private boolean selectionMedecinActive;

    public RendezVousPanel(RendezVousController controller, Long medecinId) {
        this(controller, SessionManager.getInstance(), medecinId, null);
    }

    public RendezVousPanel(
            RendezVousController controller,
            SessionManager session,
            Long medecinId,
            Runnable ouvrirAgendaAction) {
        this.controller = Objects.requireNonNull(controller, "controller");
        this.session = Objects.requireNonNull(session, "session");
        this.medecinInitial = medecinId;
        this.ouvrirAgendaAction = ouvrirAgendaAction;
        initComponents();
        chargerMedecins();
    }

    private void initComponents() {
        setLayout(new BorderLayout(0, 12));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 14, 20));

        JPanel titres = ma.dentalsoft.ui.components.ScrollablePagePanel.creerEntetePage(
                "Gestion des rendez-vous",
                "Planification, confirmation, arrivée patient et suivi des créneaux.");

        CardPanel barreOutils = new CardPanel(new BorderLayout(0, 8), 12, 10);
        JPanel filtres = new JPanel(new ma.dentalsoft.ui.components.WrapLayout(FlowLayout.LEFT, 8, 4));
        filtres.setOpaque(false);
        filtres.add(new JLabel("Médecin :"));
        cmbMedecin.setPreferredSize(new Dimension(210, 36));
        filtres.add(cmbMedecin);
        filtres.add(new JLabel("Période :"));
        filtres.add(cmbPeriode);
        btnRafraichir = ButtonFactory.create("Rafraîchir", ButtonStyles.SECONDARY);
        filtres.add(btnRafraichir);

        lblInfo = new JLabel("Chargement…");
        lblInfo.setFont(UiTypography.caption());
        lblInfo.setForeground(UiColors.SECONDARY);
        filtres.add(lblInfo);

        JPanel actions = new JPanel(new ma.dentalsoft.ui.components.WrapLayout(FlowLayout.LEFT, 8, 4));
        actions.setOpaque(false);
        btnNouveau = ButtonFactory.create("Nouveau RDV", ButtonStyles.PRIMARY);
        btnConfirmer = ButtonFactory.create("Confirmer", ButtonStyles.OUTLINED);
        btnMarquerArrivee = ButtonFactory.create("Marquer arrivée", ButtonStyles.OUTLINED);
        btnAnnuler = ButtonFactory.create("Annuler", ButtonStyles.DANGER);
        btnDemarrerConsultation = ButtonFactory.create("Démarrer consultation", ButtonStyles.PRIMARY);
        btnVoirAgenda = ButtonFactory.create("AgendaFX", ButtonStyles.OUTLINED);

        btnNouveau.setEnabled(session.peut(Permission.RDV_CREER));
        btnConfirmer.setEnabled(false);
        btnMarquerArrivee.setEnabled(false);
        btnAnnuler.setEnabled(false);
        btnDemarrerConsultation.setVisible(
                session.peut(Permission.CONSULTATIONS_CREER) && session.aLeRole(Role.MEDECIN));
        btnDemarrerConsultation.setEnabled(false);
        btnVoirAgenda.setVisible(ouvrirAgendaAction != null && session.peut(Permission.AGENDA_CONSULTER));

        actions.add(btnNouveau);
        actions.add(btnConfirmer);
        actions.add(btnMarquerArrivee);
        actions.add(btnAnnuler);
        actions.add(btnDemarrerConsultation);
        actions.add(btnVoirAgenda);

        barreOutils.add(filtres, BorderLayout.NORTH);
        barreOutils.add(actions, BorderLayout.SOUTH);

        JPanel nord = new JPanel(new BorderLayout(0, 10));
        nord.setOpaque(false);
        nord.add(titres, BorderLayout.NORTH);
        nord.add(barreOutils, BorderLayout.CENTER);
        add(nord, BorderLayout.NORTH);

        String[] colonnes = {"ID", "Patient", "Médecin", "Début", "Fin", "Motif", "Statut"};
        tableModel = new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tableRdv = new JTable(tableModel);
        tableRdv.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableStyler.applyTo(tableRdv);
        tableRdv.setRowHeight(34);

        JScrollPane scrollRdv = new JScrollPane(tableRdv);
        scrollRdv.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        scrollRdv.getViewport().setBackground(UiColors.SURFACE);
        ma.dentalsoft.ui.components.ScrollablePagePanel.configurerTableResponsive(tableRdv, scrollRdv, 780);

        CardPanel carteTableau = new CardPanel(new BorderLayout(), 10, 10);
        carteTableau.add(scrollRdv, BorderLayout.CENTER);
        add(carteTableau, BorderLayout.CENTER);

        cmbMedecin.addActionListener(e -> {
            if (selectionMedecinActive) {
                chargerDonnees();
            }
        });
        cmbPeriode.addActionListener(e -> chargerDonnees());
        tableRdv.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualiserBoutonsSelection();
            }
        });

        btnNouveau.addActionListener(e -> ouvrirNouveauRdv());
        btnRafraichir.addActionListener(e -> chargerDonnees());
        btnConfirmer.addActionListener(e -> executerSurSelection("CONFIRME", false));
        btnMarquerArrivee.addActionListener(e -> executerSurSelection(null, true));
        btnAnnuler.addActionListener(e -> annulerSelection());
        btnDemarrerConsultation.addActionListener(e -> demarrerConsultationSelectionnee());
        if (ouvrirAgendaAction != null) {
            btnVoirAgenda.addActionListener(e -> ouvrirAgendaAction.run());
        }
    }

    private void chargerMedecins() {
        new SwingWorker<List<MedecinOptionDTO>, Void>() {
            @Override
            protected List<MedecinOptionDTO> doInBackground() throws Exception {
                return controller.listerMedecinsActifs();
            }

            @Override
            protected void done() {
                try {
                    List<MedecinOptionDTO> medecins = get();
                    selectionMedecinActive = false;
                    modeleMedecins.removeAllElements();
                    Long cibleId = medecinInitial;
                    if (cibleId == null && session.aLeRole(Role.MEDECIN) && session.getUtilisateur() != null) {
                        cibleId = session.getUtilisateur().getIdUtilisateur();
                    }
                    for (MedecinOptionDTO m : medecins) {
                        modeleMedecins.addElement(m);
                        if (cibleId != null && cibleId.equals(m.id())) {
                            modeleMedecins.setSelectedItem(m);
                        }
                    }
                    selectionMedecinActive = true;
                    chargerDonnees();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    lblInfo.setText("Impossible de charger les médecins.");
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private RendezVousRow rdvSelectionne() {
        int row = tableRdv.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int modelRow = tableRdv.convertRowIndexToModel(row);
        return modelRow >= 0 && modelRow < rdvList.size() ? rdvList.get(modelRow) : null;
    }

    private void actualiserBoutonsSelection() {
        RendezVousRow rdv = rdvSelectionne();
        boolean selection = rdv != null;
        boolean modifiable = selection && session.peut(Permission.RDV_MODIFIER) && !"ANNULE".equals(rdv.getStatut());
        btnConfirmer.setEnabled(modifiable && !"CONFIRME".equals(rdv.getStatut()));
        btnMarquerArrivee.setEnabled(modifiable);
        btnAnnuler.setEnabled(modifiable);
        btnDemarrerConsultation.setEnabled(
                selection
                        && session.peut(Permission.CONSULTATIONS_CREER)
                        && session.aLeRole(Role.MEDECIN)
                        && rdv.getDossierId() != null
                        && !"ANNULE".equals(rdv.getStatut()));
    }

    private void ouvrirNouveauRdv() {
        MedecinOptionDTO medecin = (MedecinOptionDTO) cmbMedecin.getSelectedItem();
        Long medecinId = medecin != null ? medecin.id() : medecinInitial;
        RendezVousDialog dialog = new RendezVousDialog(
                SwingUtilities.getWindowAncestor(this),
                controller.getService(),
                medecinId,
                null,
                null,
                null);
        dialog.setVisible(true);
        if (dialog.isEnregistre()) {
            var cree = dialog.getRendezVousCree();
            if (cree != null) {
                selectionMedecinActive = false;
                for (int i = 0; i < modeleMedecins.getSize(); i++) {
                    MedecinOptionDTO opt = modeleMedecins.getElementAt(i);
                    if (Objects.equals(opt.id(), cree.getMedecinId())) {
                        modeleMedecins.setSelectedItem(opt);
                        break;
                    }
                }
                selectionMedecinActive = true;
                if (!"Tous les RDV".equals(cmbPeriode.getSelectedItem())) {
                    cmbPeriode.setSelectedItem("Tous les RDV");
                    return;
                }
            }
            chargerDonnees();
        }
    }

    private void annulerSelection() {
        RendezVousRow rdv = rdvSelectionne();
        if (rdv == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Voulez-vous vraiment annuler ce RDV ?", "Confirmation", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            executerSurSelection("ANNULE", false);
        }
    }

    private void executerSurSelection(String nouveauStatut, boolean marquerArrivee) {
        RendezVousRow rdv = rdvSelectionne();
        if (rdv == null) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un RDV.", "Attention", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                if (marquerArrivee) {
                    controller.marquerArrivee(rdv.getId());
                } else {
                    controller.changerStatut(rdv.getId(), nouveauStatut);
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    chargerDonnees();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private void demarrerConsultationSelectionnee() {
        RendezVousRow rdv = rdvSelectionne();
        Utilisateur utilisateur = session.getUtilisateur();
        if (rdv == null || utilisateur == null || rdv.getDossierId() == null) {
            return;
        }
        try {
            ConsultationPanel panel = new ConsultationPanel(
                    rdv.getDossierId(), utilisateur.getIdUtilisateur(), rdv.getId());
            JFrame fenetre = new JFrame("DentalSoft — Consultation (RDV #" + rdv.getId() + ")");
            fenetre.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            fenetre.setSize(ma.dentalsoft.ui.theme.UiTheme.fitToScreen(1050, 760));
            fenetre.setLocationRelativeTo(this);
            fenetre.setContentPane(panel);
            fenetre.setVisible(true);
        } catch (SQLException | RuntimeException ex) {
            afficherErreur(ex);
        }
    }

    public void rafraichir() {
        chargerDonnees();
    }

    private void chargerDonnees() {
        if (!session.estValide()) {
            return;
        }
        MedecinOptionDTO medecin = (MedecinOptionDTO) cmbMedecin.getSelectedItem();
        if (medecin == null) {
            tableModel.setRowCount(0);
            rdvList = List.of();
            lblInfo.setText("Aucun médecin sélectionné.");
            actualiserBoutonsSelection();
            return;
        }

        LocalDate aujourdHui = LocalDate.now();
        String filtre = (String) cmbPeriode.getSelectedItem();
        LocalDate debut;
        LocalDate fin;
        if ("Aujourd'hui".equals(filtre)) {
            debut = aujourdHui;
            fin = aujourdHui;
        } else if ("Cette semaine".equals(filtre)) {
            debut = aujourdHui.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            fin = debut.plusDays(6);
        } else if ("Ce mois".equals(filtre)) {
            debut = aujourdHui.withDayOfMonth(1);
            fin = debut.plusMonths(1).minusDays(1);
        } else if ("À venir".equals(filtre)) {
            debut = aujourdHui;
            fin = aujourdHui.plusYears(2);
        } else {
            debut = LocalDate.of(2000, 1, 1);
            fin = LocalDate.of(2100, 12, 31);
        }

        lblInfo.setText("Chargement…");
        btnRafraichir.setEnabled(false);
        Long medecinId = medecin.id();

        new SwingWorker<List<RendezVousRow>, Void>() {
            @Override
            protected List<RendezVousRow> doInBackground() throws Exception {
                return controller.chargerRendezVous(medecinId, debut, fin);
            }

            @Override
            protected void done() {
                btnRafraichir.setEnabled(true);
                try {
                    rdvList = get();
                    tableModel.setRowCount(0);
                    for (RendezVousRow r : rdvList) {
                        tableModel.addRow(new Object[]{
                                r.getId(),
                                r.getNomPatient() + " " + r.getPrenomPatient(),
                                r.getNomMedecin(),
                                r.getDebut().format(DATE_FORMAT),
                                r.getFin().format(DATE_FORMAT),
                                r.getMotif() == null ? "—" : r.getMotif(),
                                r.getStatut()
                        });
                    }
                    lblInfo.setText(rdvList.size() + " RDV(s) trouvé(s).");
                    actualiserBoutonsSelection();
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
        if (!session.estValide() || !isShowing()) {
            return;
        }
        String message = cause == null || cause.getMessage() == null || cause.getMessage().isBlank()
                ? "Une erreur est survenue."
                : cause.getMessage();
        JOptionPane.showMessageDialog(this, message, "Erreur RDV", JOptionPane.ERROR_MESSAGE);
    }
}
