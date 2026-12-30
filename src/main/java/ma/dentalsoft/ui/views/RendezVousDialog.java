package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.CreneauDisponibleDTO;
import ma.dentalsoft.dto.MedecinOptionDTO;
import ma.dentalsoft.dto.PatientDossierDTO;
import ma.dentalsoft.service.api.RendezVousService;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.forms.FormFieldPanel;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/**
 * Boîte de dialogue pour planifier un nouveau rendez-vous avec choix réel du médecin,
 * du patient (et son dossier médical) et aide sur les créneaux disponibles.
 */
public class RendezVousDialog extends JDialog {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter HEURE_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private final RendezVousService service;
    private final Long medecinIdPreselect;
    private final Long dossierIdPreselect;

    private final DefaultComboBoxModel<MedecinOptionDTO> modeleMedecins = new DefaultComboBoxModel<>();
    private final DefaultComboBoxModel<PatientDossierDTO> modelePatients = new DefaultComboBoxModel<>();
    private final DefaultComboBoxModel<CreneauOption> modeleCreneaux = new DefaultComboBoxModel<>();

    private final JComboBox<MedecinOptionDTO> cmbMedecin = new JComboBox<>(modeleMedecins);
    private final JComboBox<PatientDossierDTO> cmbPatient = new JComboBox<>(modelePatients);
    private final JComboBox<CreneauOption> cmbCreneaux = new JComboBox<>(modeleCreneaux);
    private final JTextField txtDateDebut = new JTextField();
    private final JTextField txtHeureDebut = new JTextField();
    private final JTextField txtHeureFin = new JTextField();
    private final JTextField txtMotif = new JTextField();

    private final JButton btnChargerCreneaux = ButtonFactory.create("Créneaux libres", ButtonStyles.OUTLINED);
    private final JButton btnEnregistrer = ButtonFactory.create("Enregistrer", ButtonStyles.PRIMARY);
    private final JButton btnAnnuler = ButtonFactory.create("Annuler", ButtonStyles.OUTLINED);
    private final JLabel lblStatut = new JLabel(" ");

    private boolean enregistre;
    private RendezVous rendezVousCree;

    private record CreneauOption(CreneauDisponibleDTO dto) {
        @Override
        public String toString() {
            if (dto == null) {
                return "— Choisir un créneau libre —";
            }
            return dto.getDebut().toLocalTime().format(HEURE_FORMAT)
                    + " - " + dto.getFin().toLocalTime().format(HEURE_FORMAT);
        }
    }

    public RendezVousDialog(JFrame parent, RendezVousService service, Long medecinId, Long dossierId) {
        this((Window) parent, service, medecinId, dossierId, null, null);
    }

    public RendezVousDialog(
            Window owner,
            RendezVousService service,
            Long medecinIdPreselect,
            Long dossierIdPreselect,
            LocalDateTime debutPreselect,
            LocalDateTime finPreselect) {
        super(owner, "Nouveau Rendez-vous", ModalityType.APPLICATION_MODAL);
        this.service = Objects.requireNonNull(service, "service");
        this.medecinIdPreselect = medecinIdPreselect;
        this.dossierIdPreselect = dossierIdPreselect;

        initComponents(debutPreselect, finPreselect);
        setSize(ma.dentalsoft.ui.theme.UiTheme.fitToScreen(580, 520));
        setMinimumSize(new java.awt.Dimension(520, 460));
        setLocationRelativeTo(owner);
        chargerReferentiels();
    }

    public boolean isEnregistre() {
        return enregistre;
    }

    public RendezVous getRendezVousCree() {
        return rendezVousCree;
    }

    private void initComponents(LocalDateTime debutPreselect, LocalDateTime finPreselect) {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(UiColors.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JLabel titre = new JLabel("Planifier un rendez-vous");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sousTitre = new JLabel("Sélectionnez le médecin, le patient et un créneau disponible.");
        sousTitre.setFont(UiTypography.body());
        sousTitre.setForeground(UiColors.SECONDARY);

        JPanel entete = new JPanel(new GridLayout(2, 1, 0, 2));
        entete.setOpaque(false);
        entete.add(titre);
        entete.add(sousTitre);
        root.add(entete, BorderLayout.NORTH);

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime debutInit;
        if (debutPreselect != null) {
            debutInit = debutPreselect;
        } else {
            LocalDateTime candidate = now.plusHours(1).withMinute(0).withSecond(0).withNano(0);
            if (!candidate.toLocalDate().equals(now.toLocalDate())) {
                candidate = now.plusMinutes(5).withSecond(0).withNano(0);
                if (!candidate.toLocalDate().equals(now.toLocalDate())) {
                    candidate = LocalDateTime.of(now.toLocalDate(), LocalTime.of(23, 55));
                }
            }
            debutInit = candidate;
        }
        LocalDateTime finInit = finPreselect != null && finPreselect.isAfter(debutInit)
                ? finPreselect
                : debutInit.plusMinutes(30);
        if (debutPreselect == null && !finInit.toLocalDate().equals(debutInit.toLocalDate())) {
            finInit = LocalDateTime.of(debutInit.toLocalDate(), LocalTime.of(23, 59));
        }

        txtDateDebut.setText(debutInit.toLocalDate().format(DATE_FORMAT));
        txtHeureDebut.setText(debutInit.toLocalTime().format(HEURE_FORMAT));
        txtHeureFin.setText(finInit.toLocalTime().format(HEURE_FORMAT));

        CardPanel carte = new CardPanel(new BorderLayout(0, 10));
        JPanel grille = new JPanel(new GridLayout(0, 2, 12, 10));
        grille.setOpaque(false);
        grille.add(new FormFieldPanel("Médecin", cmbMedecin, true));
        grille.add(new FormFieldPanel("Patient", cmbPatient, true));
        grille.add(new FormFieldPanel("Date (jj/mm/aaaa)", txtDateDebut, true));

        JPanel creneauPane = new JPanel(new BorderLayout(6, 0));
        creneauPane.setOpaque(false);
        creneauPane.add(cmbCreneaux, BorderLayout.CENTER);
        creneauPane.add(btnChargerCreneaux, BorderLayout.EAST);
        grille.add(new FormFieldPanel("Aide créneaux disponibles", creneauPane, false));

        grille.add(new FormFieldPanel("Heure début (HH:mm)", txtHeureDebut, true));
        grille.add(new FormFieldPanel("Heure fin (HH:mm)", txtHeureFin, true));

        JPanel formBas = new JPanel(new BorderLayout(0, 8));
        formBas.setOpaque(false);
        formBas.add(new FormFieldPanel("Motif de consultation", txtMotif, false), BorderLayout.CENTER);
        lblStatut.setFont(UiTypography.caption());
        lblStatut.setForeground(UiColors.SECONDARY);
        formBas.add(lblStatut, BorderLayout.SOUTH);

        carte.add(grille, BorderLayout.CENTER);
        carte.add(formBas, BorderLayout.SOUTH);
        root.add(carte, BorderLayout.CENTER);

        JPanel panelBoutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        panelBoutons.setOpaque(false);
        panelBoutons.add(btnAnnuler);
        panelBoutons.add(btnEnregistrer);
        root.add(panelBoutons, BorderLayout.SOUTH);
        setContentPane(root);

        cmbCreneaux.addActionListener(e -> {
            CreneauOption option = (CreneauOption) cmbCreneaux.getSelectedItem();
            if (option != null && option.dto() != null) {
                txtHeureDebut.setText(option.dto().getDebut().toLocalTime().format(HEURE_FORMAT));
                txtHeureFin.setText(option.dto().getFin().toLocalTime().format(HEURE_FORMAT));
            }
        });
        btnChargerCreneaux.addActionListener(e -> chargerCreneauxDisponibles());
        btnEnregistrer.addActionListener(e -> enregistrer());
        btnAnnuler.addActionListener(e -> dispose());
    }

    private void chargerReferentiels() {
        btnEnregistrer.setEnabled(false);
        lblStatut.setText("Chargement des médecins et patients…");
        new SwingWorker<ReferentielsData, Void>() {
            @Override
            protected ReferentielsData doInBackground() throws Exception {
                return new ReferentielsData(
                        service.listerMedecinsActifs(),
                        service.listerPatientsAvecDossier()
                );
            }

            @Override
            protected void done() {
                try {
                    ReferentielsData data = get();
                    modeleMedecins.removeAllElements();
                    for (MedecinOptionDTO m : data.medecins()) {
                        modeleMedecins.addElement(m);
                        if (medecinIdPreselect != null && medecinIdPreselect.equals(m.id())) {
                            modeleMedecins.setSelectedItem(m);
                        }
                    }

                    modelePatients.removeAllElements();
                    for (PatientDossierDTO p : data.patients()) {
                        modelePatients.addElement(p);
                        if (dossierIdPreselect != null && dossierIdPreselect.equals(p.dossierId())) {
                            modelePatients.setSelectedItem(p);
                        }
                    }

                    boolean pret = modeleMedecins.getSize() > 0 && modelePatients.getSize() > 0;
                    btnEnregistrer.setEnabled(pret);
                    lblStatut.setText(pret
                            ? "Prêt pour la planification."
                            : "Aucun médecin ou patient actif disponible.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    lblStatut.setText("Impossible de charger les données.");
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private record ReferentielsData(
            List<MedecinOptionDTO> medecins,
            List<PatientDossierDTO> patients
    ) {
    }

    private void chargerCreneauxDisponibles() {
        MedecinOptionDTO medecin = (MedecinOptionDTO) cmbMedecin.getSelectedItem();
        if (medecin == null) {
            return;
        }
        LocalDate date;
        try {
            date = LocalDate.parse(txtDateDebut.getText().trim(), DATE_FORMAT);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Format de date invalide (jj/mm/aaaa).",
                    "Date invalide", JOptionPane.WARNING_MESSAGE);
            return;
        }

        btnChargerCreneaux.setEnabled(false);
        lblStatut.setText("Recherche des créneaux disponibles…");
        new SwingWorker<List<CreneauDisponibleDTO>, Void>() {
            @Override
            protected List<CreneauDisponibleDTO> doInBackground() throws Exception {
                return service.getCreneauxDisponibles(medecin.id(), date);
            }

            @Override
            protected void done() {
                btnChargerCreneaux.setEnabled(true);
                try {
                    List<CreneauDisponibleDTO> creneaux = get();
                    modeleCreneaux.removeAllElements();
                    modeleCreneaux.addElement(new CreneauOption(null));
                    for (CreneauDisponibleDTO c : creneaux) {
                        modeleCreneaux.addElement(new CreneauOption(c));
                    }
                    if (!creneaux.isEmpty()) {
                        CreneauDisponibleDTO premier = creneaux.get(0);
                        cmbCreneaux.setSelectedIndex(1);
                        txtHeureDebut.setText(premier.getDebut().toLocalTime().format(HEURE_FORMAT));
                        txtHeureFin.setText(premier.getFin().toLocalTime().format(HEURE_FORMAT));
                    }
                    lblStatut.setText(creneaux.isEmpty()
                            ? "Aucun créneau libre ce jour (jour indisponible ou complet)."
                            : creneaux.size() + " créneau(x) libre(s) trouvé(s). Premier créneau sélectionné.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private void enregistrer() {
        MedecinOptionDTO medecin = (MedecinOptionDTO) cmbMedecin.getSelectedItem();
        PatientDossierDTO patient = (PatientDossierDTO) cmbPatient.getSelectedItem();
        if (medecin == null || patient == null) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un médecin et un patient.",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        LocalDateTime debut;
        LocalDateTime fin;
        try {
            LocalDate date = LocalDate.parse(txtDateDebut.getText().trim(), DATE_FORMAT);
            LocalTime heureDebut = LocalTime.parse(txtHeureDebut.getText().trim(), HEURE_FORMAT);
            LocalTime heureFin = LocalTime.parse(txtHeureFin.getText().trim(), HEURE_FORMAT);
            debut = LocalDateTime.of(date, heureDebut);
            fin = LocalDateTime.of(date, heureFin);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this,
                    "Date ou heure invalide (utilisez jj/mm/aaaa et HH:mm).",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        RendezVous rdv = new RendezVous();
        rdv.setDossierId(patient.dossierId());
        rdv.setMedecinId(medecin.id());
        rdv.setDebut(debut);
        rdv.setFin(fin);
        rdv.setMotif(txtMotif.getText().trim());
        rdv.setStatut("PLANIFIE");

        Utilisateur utilisateur = SessionManager.getInstance().getUtilisateur();
        Long utilisateurId = utilisateur == null ? null : utilisateur.getIdUtilisateur();

        btnEnregistrer.setEnabled(false);
        lblStatut.setText("Enregistrement du rendez-vous…");
        new SwingWorker<RendezVous, Void>() {
            @Override
            protected RendezVous doInBackground() throws Exception {
                return service.planifier(rdv, utilisateurId);
            }

            @Override
            protected void done() {
                btnEnregistrer.setEnabled(true);
                try {
                    rendezVousCree = get();
                    enregistre = true;
                    JOptionPane.showMessageDialog(RendezVousDialog.this,
                            "Rendez-vous créé avec succès.", "Succès", JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    lblStatut.setText("Échec de l'enregistrement.");
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private void afficherErreur(Throwable cause) {
        String message = cause == null || cause.getMessage() == null || cause.getMessage().isBlank()
                ? "Impossible de traiter la demande."
                : cause.getMessage();
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
