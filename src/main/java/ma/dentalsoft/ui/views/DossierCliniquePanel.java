package ma.dentalsoft.ui.views;

import com.formdev.flatlaf.FlatClientProperties;
import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.DossierMedical;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.PatientRow;
import ma.dentalsoft.service.DossierMedicalService;
import ma.dentalsoft.service.api.ConsultationService;
import ma.dentalsoft.service.impl.ConsultationServiceImpl;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.PatientController;
import ma.dentalsoft.ui.models.PatientTableModel;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

/**
 * Écran « Dossier clinique » réservé au Médecin (DOSSIER_CLINIQUE_CONSULTER / MODIFIER) :
 * permet de sélectionner un patient, consulter/modifier ses notes cliniques confidentielles
 * et parcourir l'historique de ses consultations.
 */
public class DossierCliniquePanel extends JPanel {

    private static final int TAILLE_PAGE = 50;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final SessionManager session;
    private final PatientController patientController;
    private final Supplier<DossierMedicalService> dossierServiceProvider;

    private final PatientTableModel modelePatients = new PatientTableModel();
    private final JTable tablePatients = new JTable(modelePatients);
    private final JTextField txtRecherche = new JTextField();
    private final JLabel lblInfoPatients = new JLabel("Chargement des patients…");

    private final JLabel lblEnTeteDossier = new JLabel("Sélectionnez un patient dans la liste");
    private final JTextArea txtNotesCliniques = new JTextArea(8, 36);
    private final JButton btnEnregistrerNotes = ButtonFactory.create("Enregistrer les notes", ButtonStyles.PRIMARY);
    private final JButton btnNouvelleConsultation = ButtonFactory.create("+ Nouvelle consultation", ButtonStyles.PRIMARY);
    private final JButton btnOuvrirConsultation = ButtonFactory.create("Ouvrir la consultation", ButtonStyles.OUTLINED);
    private JTable tableConsultations;
    private DefaultTableModel consultationsModel;

    private PatientRow patientCourant;
    private DossierMedical dossierCourant;

    public DossierCliniquePanel(SessionManager session, PatientController patientController) {
        this(session, patientController,
                () -> ApplicationContext.getInstance().getDossierMedicalService());
    }

    public DossierCliniquePanel(
            SessionManager session,
            PatientController patientController,
            Supplier<DossierMedicalService> dossierServiceProvider) {
        this.session = Objects.requireNonNull(session, "session");
        this.patientController = Objects.requireNonNull(patientController, "patientController");
        this.dossierServiceProvider = Objects.requireNonNull(dossierServiceProvider, "dossierServiceProvider");

        initComponents();
        chargerPatients();
    }

    private void initComponents() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel titre = new JLabel("Dossier clinique confidentiel");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sousTitre = new JLabel(
                "Notes médicales confidentielles du dossier patient et historique des consultations.");
        sousTitre.setFont(UiTypography.body());
        sousTitre.setForeground(UiColors.SECONDARY);
        JPanel titres = new JPanel(new GridLayout(2, 1, 0, 2));
        titres.setOpaque(false);
        titres.add(titre);
        titres.add(sousTitre);
        add(titres, BorderLayout.NORTH);

        CardPanel carteGauche = new CardPanel(new BorderLayout(0, 10));
        JPanel barreRecherche = new JPanel(new BorderLayout(8, 0));
        barreRecherche.setOpaque(false);
        txtRecherche.putClientProperty(
                FlatClientProperties.PLACEHOLDER_TEXT, "Nom, prénom, téléphone ou CIN");
        JButton btnRechercher = ButtonFactory.create("Rechercher", ButtonStyles.OUTLINED);
        barreRecherche.add(txtRecherche, BorderLayout.CENTER);
        barreRecherche.add(btnRechercher, BorderLayout.EAST);

        tablePatients.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableStyler.applyTo(tablePatients);
        lblInfoPatients.setFont(UiTypography.caption());
        lblInfoPatients.setForeground(UiColors.SECONDARY);

        carteGauche.add(barreRecherche, BorderLayout.NORTH);
        carteGauche.add(new JScrollPane(tablePatients), BorderLayout.CENTER);
        carteGauche.add(lblInfoPatients, BorderLayout.SOUTH);

        CardPanel carteDroite = new CardPanel(new BorderLayout(0, 12));
        lblEnTeteDossier.setFont(UiTypography.sectionTitle());
        lblEnTeteDossier.setForeground(UiColors.PRIMARY);

        txtNotesCliniques.setLineWrap(true);
        txtNotesCliniques.setWrapStyleWord(true);
        txtNotesCliniques.setEditable(false);

        JPanel blocNotes = new JPanel(new BorderLayout(0, 8));
        blocNotes.setOpaque(false);
        JLabel lblNotes = new JLabel("Observations et notes cliniques confidentielles :");
        lblNotes.setFont(UiTypography.bold(12));
        lblNotes.setForeground(UiColors.SECONDARY);
        blocNotes.add(lblNotes, BorderLayout.NORTH);
        blocNotes.add(new JScrollPane(txtNotesCliniques), BorderLayout.CENTER);

        JPanel actionsNotes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsNotes.setOpaque(false);
        btnEnregistrerNotes.setEnabled(false);
        actionsNotes.add(btnEnregistrerNotes);
        blocNotes.add(actionsNotes, BorderLayout.SOUTH);

        consultationsModel = new DefaultTableModel(
                new String[]{"ID", "Date", "RDV #", "Statut", "Observation"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tableConsultations = new JTable(consultationsModel);
        tableConsultations.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableStyler.applyTo(tableConsultations);

        JPanel blocHistorique = new JPanel(new BorderLayout(0, 6));
        blocHistorique.setOpaque(false);
        JPanel headerHist = new JPanel(new BorderLayout(8, 0));
        headerHist.setOpaque(false);
        JLabel lblHist = new JLabel("Consultations associées au dossier :");
        lblHist.setFont(UiTypography.bold(12));
        lblHist.setForeground(UiColors.SECONDARY);
        JPanel actionsConsult = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actionsConsult.setOpaque(false);
        btnNouvelleConsultation.setEnabled(false);
        btnOuvrirConsultation.setEnabled(false);
        btnNouvelleConsultation.addActionListener(e -> ouvrirNouvelleConsultation());
        btnOuvrirConsultation.addActionListener(e -> ouvrirConsultationSelectionnee());
        actionsConsult.add(btnNouvelleConsultation);
        actionsConsult.add(btnOuvrirConsultation);
        headerHist.add(lblHist, BorderLayout.WEST);
        headerHist.add(actionsConsult, BorderLayout.EAST);
        blocHistorique.add(headerHist, BorderLayout.NORTH);
        blocHistorique.add(new JScrollPane(tableConsultations), BorderLayout.CENTER);

        JSplitPane droiteVerticale = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT, blocNotes, blocHistorique);
        droiteVerticale.setResizeWeight(0.55);
        droiteVerticale.setBorder(BorderFactory.createEmptyBorder());

        carteDroite.add(lblEnTeteDossier, BorderLayout.NORTH);
        carteDroite.add(droiteVerticale, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, carteGauche, carteDroite);
        split.setResizeWeight(0.42);
        split.setBorder(BorderFactory.createEmptyBorder());
        add(split, BorderLayout.CENTER);

        btnRechercher.addActionListener(e -> chargerPatients());
        txtRecherche.addActionListener(e -> chargerPatients());
        tablePatients.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                chargerDossierSelectionne();
            }
        });
        btnEnregistrerNotes.addActionListener(e -> enregistrerNotes());
    }

    private void chargerPatients() {
        lblInfoPatients.setText("Chargement…");
        patientController.rechercher(txtRecherche.getText().trim(), 1, TAILLE_PAGE, page -> {
            modelePatients.setRows(page.getElements());
            lblInfoPatients.setText(page.getTotalElements() + " patient(s)");
        }, erreur -> {
            lblInfoPatients.setText("Impossible de charger les patients.");
            JOptionPane.showMessageDialog(this, erreur, "Dossier clinique", JOptionPane.ERROR_MESSAGE);
        });
    }

    private void chargerDossierSelectionne() {
        int row = tablePatients.getSelectedRow();
        if (row < 0) {
            patientCourant = null;
            dossierCourant = null;
            lblEnTeteDossier.setText("Sélectionnez un patient dans la liste");
            txtNotesCliniques.setText("");
            txtNotesCliniques.setEditable(false);
            btnEnregistrerNotes.setEnabled(false);
            consultationsModel.setRowCount(0);
            return;
        }
        PatientRow patient = modelePatients.getRow(tablePatients.convertRowIndexToModel(row));
        patientCourant = patient;
        lblEnTeteDossier.setText("Chargement du dossier de " + patient.nomComplet() + "…");

        new SwingWorker<DossierSnapshot, Void>() {
            @Override
            protected DossierSnapshot doInBackground() throws Exception {
                Optional<DossierMedical> opt = dossierServiceProvider.get().trouverParPatient(patient.id());
                if (opt.isEmpty()) {
                    return new DossierSnapshot(null, List.of());
                }
                DossierMedical dossier = opt.get();
                List<Consultation> consultations = List.of();
                if (session.peut(Permission.CONSULTATIONS_CONSULTER)) {
                    ConsultationService cs = new ConsultationServiceImpl();
                    consultations = cs.listerConsultationsDossier(dossier.getId());
                }
                return new DossierSnapshot(dossier, consultations);
            }

            @Override
            protected void done() {
                try {
                    DossierSnapshot snap = get();
                    dossierCourant = snap.dossier();
                    if (dossierCourant == null) {
                        lblEnTeteDossier.setText("Aucun dossier médical pour " + patient.nomComplet());
                        txtNotesCliniques.setText("");
                        txtNotesCliniques.setEditable(false);
                        btnEnregistrerNotes.setEnabled(false);
                        consultationsModel.setRowCount(0);
                        return;
                    }
                    lblEnTeteDossier.setText("Dossier #" + dossierCourant.getId()
                            + " — " + patient.nomComplet());
                    txtNotesCliniques.setText(dossierCourant.getObservationsCliniques() == null
                            ? "" : dossierCourant.getObservationsCliniques());
                    boolean modifiable = session.peut(Permission.DOSSIER_CLINIQUE_MODIFIER);
                    txtNotesCliniques.setEditable(modifiable);
                    btnEnregistrerNotes.setEnabled(modifiable);
                    boolean peutConsulter = session.peut(Permission.CONSULTATIONS_CONSULTER);
                    btnNouvelleConsultation.setEnabled(peutConsulter);
                    btnOuvrirConsultation.setEnabled(peutConsulter && !snap.consultations().isEmpty());

                    consultationsModel.setRowCount(0);
                    for (Consultation c : snap.consultations()) {
                        consultationsModel.addRow(new Object[]{
                                c.getId(),
                                c.getDateConsultation() == null ? "—" : c.getDateConsultation().format(DATE_FORMAT),
                                c.getRdvId() == null ? "—" : "#" + c.getRdvId(),
                                c.getStatut(),
                                c.getObservation() == null || c.getObservation().isBlank() ? "—" : c.getObservation()
                        });
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private record DossierSnapshot(
            DossierMedical dossier,
            List<Consultation> consultations
    ) {
    }

    private void enregistrerNotes() {
        if (dossierCourant == null || patientCourant == null) {
            return;
        }
        String notes = txtNotesCliniques.getText();
        Utilisateur u = session.getUtilisateur();
        Long userId = u == null ? null : u.getIdUtilisateur();
        long dossierId = dossierCourant.getId();
        long patientId = patientCourant.id();

        btnEnregistrerNotes.setEnabled(false);
        new SwingWorker<DossierMedical, Void>() {
            @Override
            protected DossierMedical doInBackground() throws Exception {
                return dossierServiceProvider.get().enregistrerNotes(dossierId, patientId, notes, userId);
            }

            @Override
            protected void done() {
                btnEnregistrerNotes.setEnabled(session.peut(Permission.DOSSIER_CLINIQUE_MODIFIER));
                try {
                    dossierCourant = get();
                    JOptionPane.showMessageDialog(DossierCliniquePanel.this,
                            "Notes cliniques enregistrées dans le dossier #" + dossierId + ".",
                            "Dossier clinique", JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private void ouvrirNouvelleConsultation() {
        if (dossierCourant == null) return;
        Utilisateur u = session.getUtilisateur();
        if (u == null) return;
        try {
            javax.swing.JFrame frame = new javax.swing.JFrame(
                    "DentalSoft — Nouvelle consultation (Dossier #" + dossierCourant.getId() + ")");
            frame.setDefaultCloseOperation(javax.swing.JFrame.DISPOSE_ON_CLOSE);
            frame.setSize(new java.awt.Dimension(1080, 760));
            frame.setLocationRelativeTo(this);
            frame.setContentPane(new ConsultationPanel(dossierCourant.getId(), u.getIdUtilisateur(), null));
            frame.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override public void windowClosed(java.awt.event.WindowEvent e) { chargerDossierSelectionne(); }
            });
            frame.setVisible(true);
        } catch (Exception ex) {
            afficherErreur(ex);
        }
    }

    private void ouvrirConsultationSelectionnee() {
        int row = tableConsultations.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une consultation dans l'historique.");
            return;
        }
        Long consultationId = (Long) consultationsModel.getValueAt(tableConsultations.convertRowIndexToModel(row), 0);
        try {
            javax.swing.JFrame frame = new javax.swing.JFrame("DentalSoft — Consultation #" + consultationId);
            frame.setDefaultCloseOperation(javax.swing.JFrame.DISPOSE_ON_CLOSE);
            frame.setSize(new java.awt.Dimension(1080, 760));
            frame.setLocationRelativeTo(this);
            frame.setContentPane(new ConsultationPanel(consultationId));
            frame.addWindowListener(new java.awt.event.WindowAdapter() {
                @Override public void windowClosed(java.awt.event.WindowEvent e) { chargerDossierSelectionne(); }
            });
            frame.setVisible(true);
        } catch (Exception ex) {
            afficherErreur(ex);
        }
    }

    private void afficherErreur(Throwable cause) {
        String message = cause == null || cause.getMessage() == null || cause.getMessage().isBlank()
                ? "Impossible de traiter le dossier clinique."
                : cause.getMessage();
        JOptionPane.showMessageDialog(this, message, "Dossier clinique", JOptionPane.ERROR_MESSAGE);
    }
}
