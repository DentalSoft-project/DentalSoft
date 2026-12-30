package ma.dentalsoft.ui.views;

import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.embed.swing.JFXPanel;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import jfxtras.scene.control.agenda.Agenda;
import jfxtras.scene.control.agenda.AgendaSkinSwitcher;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.CreneauDisponibleDTO;
import ma.dentalsoft.dto.JourIndisponibleDTO;
import ma.dentalsoft.dto.MedecinOptionDTO;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.controllers.AgendaController;
import ma.dentalsoft.ui.controllers.IndisponibiliteController;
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
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutionException;

/**
 * Écran Agenda du cabinet intégrant AgendaFX (JFXtras Agenda dans Swing via JFXPanel).
 * Affiche les rendez-vous par statut, les jours indisponibles et permet la création,
 * le déplacement par glisser-déposer et la gestion des statuts ou consultations.
 */
public class AgendaPanel extends JPanel {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter HEURE_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private final AgendaController controller;
    private final IndisponibiliteController indisponibiliteController;
    private final SessionManager session;
    private final Long medecinInitial;

    private final DefaultComboBoxModel<MedecinOptionDTO> modeleMedecins = new DefaultComboBoxModel<>();
    private final JComboBox<MedecinOptionDTO> cmbMedecin = new JComboBox<>(modeleMedecins);
    private final JTextField txtDate = new JTextField(9);
    private final JButton btnPrecedent = ButtonFactory.create("< Sem.", ButtonStyles.OUTLINED);
    private final JButton btnAujourdhui = ButtonFactory.create("Aujourd'hui", ButtonStyles.OUTLINED);
    private final JButton btnSuivant = ButtonFactory.create("Sem. >", ButtonStyles.OUTLINED);
    private final JButton btnAller = ButtonFactory.create("Afficher", ButtonStyles.OUTLINED);
    private final JButton btnNouveauRdv = ButtonFactory.create("Nouveau RDV", ButtonStyles.PRIMARY);
    private final JButton btnBloquerJour = ButtonFactory.create("Bloquer ce jour", ButtonStyles.OUTLINED);
    private final JButton btnIndisponibilites = ButtonFactory.create("Indisponibilités", ButtonStyles.OUTLINED);
    private final JButton btnRafraichir = ButtonFactory.create("Rafraîchir", ButtonStyles.SECONDARY);
    private final JLabel lblInfo = new JLabel("Initialisation d'AgendaFX…");
    private final JLabel lblCreneaux = new JLabel(" ");

    private final JFXPanel jfxPanel = new JFXPanel();
    private Agenda agendaFx;
    private Agenda.AppointmentGroup grpPlanifie;
    private Agenda.AppointmentGroup grpConfirme;
    private Agenda.AppointmentGroup grpAttente;
    private Agenda.AppointmentGroup grpAnnule;
    private Agenda.AppointmentGroup grpIndisponible;

    private final Map<Agenda.Appointment, RendezVousRow> rendezVousParItem = new HashMap<>();
    private final Set<Agenda.Appointment> indisponiblesItems = new HashSet<>();
    private LocalDate dateReference = LocalDate.now();
    private LocalDate periodeDebut = dateReference.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    private LocalDate periodeFin = periodeDebut.plusDays(6);
    private boolean selectionMedecinActive;
    private boolean conserverDateReference;

    public AgendaPanel(AgendaController controller, Long medecinId) {
        this(controller, new IndisponibiliteController(controller.getService()),
                SessionManager.getInstance(), medecinId);
    }

    public AgendaPanel(
            AgendaController controller,
            IndisponibiliteController indisponibiliteController,
            SessionManager session,
            Long medecinId) {
        this.controller = Objects.requireNonNull(controller, "controller");
        this.indisponibiliteController = indisponibiliteController;
        this.session = Objects.requireNonNull(session, "session");
        this.medecinInitial = medecinId;

        Platform.setImplicitExit(false);
        initComponents();
        initAgendaFx();
        chargerMedecins();
    }

    private void initComponents() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel titre = new JLabel("Agenda médical (AgendaFX)");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sousTitre = new JLabel(
                "Vue interactive jour/semaine/mois — glissez sur un créneau pour planifier ou déplacez un RDV.");
        sousTitre.setFont(UiTypography.body());
        sousTitre.setForeground(UiColors.SECONDARY);

        JPanel titres = new JPanel(new GridLayout(2, 1, 0, 2));
        titres.setOpaque(false);
        titres.add(titre);
        titres.add(sousTitre);

        CardPanel barreOutils = new CardPanel(new BorderLayout(0, 10));
        JPanel ligne1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        ligne1.setOpaque(false);
        ligne1.add(new JLabel("Médecin :"));
        cmbMedecin.setPreferredSize(new Dimension(240, 32));
        ligne1.add(cmbMedecin);
        ligne1.add(new JLabel("Date :"));
        txtDate.setText(dateReference.format(DATE_FORMAT));
        ligne1.add(txtDate);
        ligne1.add(btnAller);
        ligne1.add(btnPrecedent);
        ligne1.add(btnAujourdhui);
        ligne1.add(btnSuivant);

        JPanel ligne2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        ligne2.setOpaque(false);
        btnNouveauRdv.setEnabled(session.peut(Permission.RDV_CREER));
        btnBloquerJour.setEnabled(session.peut(Permission.AGENDA_CREER));
        btnIndisponibilites.setEnabled(session.peut(Permission.AGENDA_CONSULTER));

        ligne2.add(btnNouveauRdv);
        ligne2.add(btnBloquerJour);
        ligne2.add(btnIndisponibilites);
        ligne2.add(btnRafraichir);

        barreOutils.add(ligne1, BorderLayout.NORTH);
        barreOutils.add(ligne2, BorderLayout.SOUTH);

        JPanel nord = new JPanel(new BorderLayout(0, 10));
        nord.setOpaque(false);
        nord.add(titres, BorderLayout.NORTH);
        nord.add(barreOutils, BorderLayout.CENTER);
        add(nord, BorderLayout.NORTH);

        CardPanel carteAgenda = new CardPanel(new BorderLayout(), 10, 12);
        jfxPanel.setPreferredSize(new Dimension(950, 560));
        carteAgenda.add(jfxPanel, BorderLayout.CENTER);
        add(carteAgenda, BorderLayout.CENTER);

        JPanel barreInfo = new JPanel(new BorderLayout(12, 0));
        barreInfo.setOpaque(false);
        lblInfo.setFont(UiTypography.caption());
        lblInfo.setForeground(UiColors.PRIMARY);
        lblCreneaux.setFont(UiTypography.caption());
        lblCreneaux.setForeground(UiColors.SECONDARY);
        barreInfo.add(lblInfo, BorderLayout.WEST);
        barreInfo.add(lblCreneaux, BorderLayout.EAST);
        add(barreInfo, BorderLayout.SOUTH);

        cmbMedecin.addActionListener(e -> {
            if (selectionMedecinActive) {
                chargerDonneesAgenda();
            }
        });
        btnAller.addActionListener(e -> naviguerVersDateSaisie());
        txtDate.addActionListener(e -> naviguerVersDateSaisie());
        btnPrecedent.addActionListener(e -> deplacerFenetreTemps(-7));
        btnAujourdhui.addActionListener(e -> allerAujourdhuiEtProchainRdv());
        btnSuivant.addActionListener(e -> deplacerFenetreTemps(7));
        btnNouveauRdv.addActionListener(e -> ouvrirCreationRdv(
                LocalDateTime.of(dateReference, java.time.LocalTime.of(9, 0)),
                LocalDateTime.of(dateReference, java.time.LocalTime.of(9, 30))));
        btnBloquerJour.addActionListener(e -> bloquerDateCourante());
        btnIndisponibilites.addActionListener(e -> ouvrirDialogueIndisponibilites());
        btnRafraichir.addActionListener(e -> chargerDonneesAgenda());
    }

    private void initAgendaFx() {
        Platform.runLater(() -> {
            agendaFx = new Agenda();
            agendaFx.setLocale(Locale.FRANCE);
            agendaFx.setDisplayedLocalDateTime(dateReference.atTime(8, 30));
            boolean peutModifier = session.peut(Permission.RDV_MODIFIER);
            agendaFx.setAllowDragging(peutModifier);
            agendaFx.setAllowResize(peutModifier);

            grpPlanifie = new Agenda.AppointmentGroupImpl().withDescription("Planifié").withStyleClass("group15");
            grpConfirme = new Agenda.AppointmentGroupImpl().withDescription("Confirmé").withStyleClass("group7");
            grpAttente = new Agenda.AppointmentGroupImpl().withDescription("En attente").withStyleClass("group5");
            grpAnnule = new Agenda.AppointmentGroupImpl().withDescription("Annulé").withStyleClass("group18");
            grpIndisponible = new Agenda.AppointmentGroupImpl().withDescription("Indisponible").withStyleClass("group2");

            agendaFx.appointmentGroups().setAll(
                    grpPlanifie, grpConfirme, grpAttente, grpAnnule, grpIndisponible);

            agendaFx.setLocalDateTimeRangeCallback(range -> {
                if (range != null) {
                    LocalDate debut = range.getStartLocalDateTime().toLocalDate();
                    LocalDate fin = range.getEndLocalDateTime().toLocalDate();
                    LocalDate finNormalisee = fin.isBefore(debut) ? debut : fin;
                    SwingUtilities.invokeLater(() -> {
                        if (debut.equals(periodeDebut) && finNormalisee.equals(periodeFin)) {
                            return;
                        }
                        periodeDebut = debut;
                        periodeFin = finNormalisee;
                        if (conserverDateReference) {
                            conserverDateReference = false;
                            txtDate.setText(dateReference.format(DATE_FORMAT));
                        } else if (dateReference.isBefore(debut) || dateReference.isAfter(finNormalisee)) {
                            dateReference = debut;
                            txtDate.setText(dateReference.format(DATE_FORMAT));
                        }
                        chargerDonneesAgenda();
                    });
                }
                return null;
            });

            agendaFx.setNewAppointmentCallback(range -> {
                if (range != null && session.peut(Permission.RDV_CREER)) {
                    SwingUtilities.invokeLater(() -> ouvrirCreationRdv(
                            range.getStartLocalDateTime(), range.getEndLocalDateTime()));
                }
                return null;
            });

            agendaFx.setAppointmentChangedCallback(appointment -> {
                if (indisponiblesItems.contains(appointment)) {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(this,
                                "Un jour d'indisponibilité ne peut pas être déplacé.",
                                "Indisponibilité", JOptionPane.WARNING_MESSAGE);
                        chargerDonneesAgenda();
                    });
                    return null;
                }
                RendezVousRow row = rendezVousParItem.get(appointment);
                if (row != null) {
                    LocalDateTime nouveauDebut = appointment.getStartLocalDateTime();
                    LocalDateTime nouvelleFin = appointment.getEndLocalDateTime();
                    SwingUtilities.invokeLater(() -> deplacerRdvDepuisAgenda(row, nouveauDebut, nouvelleFin));
                }
                return null;
            });

            agendaFx.setEditAppointmentCallback(appointment -> {
                gererSelectionRdv(appointment);
                return null;
            });
            agendaFx.setActionCallback(appointment -> {
                gererSelectionRdv(appointment);
                return null;
            });

            AgendaSkinSwitcher switcher = new AgendaSkinSwitcher(agendaFx);
            HBox legende = creerLegendeFx();
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            HBox barreFx = new HBox(12, switcher, spacer, legende);
            barreFx.setAlignment(Pos.CENTER_LEFT);
            barreFx.setPadding(new Insets(8, 10, 8, 10));
            barreFx.setStyle("-fx-background-color: #F4F7FA; -fx-border-color: #DCE3EB; -fx-border-width: 0 0 1 0;");

            BorderPane conteneur = new BorderPane();
            conteneur.setTop(barreFx);
            conteneur.setCenter(agendaFx);

            Scene scene = new Scene(conteneur);
            var cssUrl = AgendaPanel.class.getResource("/styles/agenda-custom.css");
            if (cssUrl != null) {
                scene.getStylesheets().add(cssUrl.toExternalForm());
            }
            var darkCssUrl = AgendaPanel.class.getResource("/styles/agenda-dark.css");
            Runnable syncThemeAndRtl = () -> Platform.runLater(() -> {
                var u = session.getUtilisateur();
                boolean sombre = ma.dentalsoft.ui.theme.UserAppearancePrefs.getThemeMode(
                        u != null ? u.getLogin() : null)
                        == ma.dentalsoft.ui.theme.UserAppearancePrefs.ThemeMode.SOMBRE;
                if (darkCssUrl != null) {
                    String darkUri = darkCssUrl.toExternalForm();
                    scene.getStylesheets().remove(darkUri);
                    if (sombre) {
                        scene.getStylesheets().add(darkUri);
                        barreFx.setStyle("-fx-background-color: #252C38; -fx-border-color: #334155; -fx-border-width: 0 0 1 0;");
                    } else {
                        barreFx.setStyle("-fx-background-color: #F4F7FA; -fx-border-color: #DCE3EB; -fx-border-width: 0 0 1 0;");
                    }
                }
                ma.dentalsoft.ui.i18n.I18nManager.translateFxTree(conteneur);
            });
            ma.dentalsoft.ui.theme.UserAppearancePrefs.addListener(syncThemeAndRtl);
            ma.dentalsoft.ui.i18n.I18nManager.addListener(syncThemeAndRtl);
            syncThemeAndRtl.run();

            jfxPanel.setScene(scene);
            agendaFx.skinProperty().addListener((obs, oldSkin, newSkin) -> appliquerHauteurHoraire(newSkin));
            Platform.runLater(() -> appliquerHauteurHoraire(agendaFx.getSkin()));
            SwingUtilities.invokeLater(this::chargerDonneesAgenda);
        });
    }

    /**
     * Agrandit nativement la hauteur horaire interne de JFXtras Agenda (110 px / heure,
     * soit 55 px pour un RDV de 30 min) afin que l'horaire, le nom du patient et le motif
     * soient entièrement lisibles dans chaque case, tout en gardant un défilement fluide.
     */
    private void appliquerHauteurHoraire(javafx.scene.control.Skin<?> skin) {
        if (skin == null) {
            return;
        }
        try {
            Class<?> cls = skin.getClass();
            java.lang.reflect.Field fLayout = null;
            while (cls != null && fLayout == null) {
                try {
                    fLayout = cls.getDeclaredField("layoutHelp");
                } catch (NoSuchFieldException ignored) {
                    cls = cls.getSuperclass();
                }
            }
            if (fLayout == null) {
                return;
            }
            fLayout.setAccessible(true);
            Object layoutHelp = fLayout.get(skin);
            if (layoutHelp == null) {
                return;
            }
            java.lang.reflect.Field fHour = layoutHelp.getClass().getDeclaredField("hourHeighProperty");
            fHour.setAccessible(true);
            javafx.beans.property.DoubleProperty hourProp =
                    (javafx.beans.property.DoubleProperty) fHour.get(layoutHelp);
            final double minHourHeight = 110.0;
            hourProp.addListener((o, oldV, newV) -> {
                if (newV != null && newV.doubleValue() < minHourHeight) {
                    hourProp.set(minHourHeight);
                }
            });
            if (hourProp.get() < minHourHeight) {
                hourProp.set(minHourHeight);
            }
        } catch (ReflectiveOperationException ignored) {
            // Autre skin (ex. vue mois) sans layoutHelp 24h
        }
    }

    private HBox creerLegendeFx() {
        HBox box = new HBox(8);
        box.setAlignment(Pos.CENTER_RIGHT);
        box.getChildren().addAll(
                badgeLegende("Planifié", "#4986E7"),
                badgeLegende("Confirmé", "#16A765"),
                badgeLegende("En attente", "#FFAD46"),
                badgeLegende("Annulé", "#C2C2C2"),
                badgeLegende("Indisponible", "#F83A22")
        );
        return box;
    }

    private Label badgeLegende(String texte, String couleurHex) {
        Label badge = new Label(texte);
        badge.setStyle("-fx-background-color: " + couleurHex
                + "; -fx-text-fill: #102030; -fx-font-size: 11px; -fx-font-weight: bold;"
                + " -fx-padding: 3 8 3 8; -fx-background-radius: 4;");
        return badge;
    }

    private void gererSelectionRdv(Agenda.Appointment appointment) {
        if (indisponiblesItems.contains(appointment)) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                    this, appointment.getSummary(), "Jour indisponible", JOptionPane.INFORMATION_MESSAGE));
            return;
        }
        RendezVousRow row = rendezVousParItem.get(appointment);
        if (row != null) {
            SwingUtilities.invokeLater(() -> afficherActionsRdv(row));
        }
    }

    private void afficherActionsRdv(RendezVousRow row) {
        List<String> options = new ArrayList<>();
        if (session.peut(Permission.RDV_MODIFIER)) {
            options.add("Confirmer le RDV");
            options.add("Marquer arrivée");
            options.add("Annuler le RDV");
        }
        if (session.peut(Permission.CONSULTATIONS_CREER)
                && session.aLeRole(Role.MEDECIN)
                && row.getDossierId() != null
                && !"ANNULE".equals(row.getStatut())) {
            options.add("Démarrer consultation");
        }
        if (options.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    row.getNomPatient() + " " + row.getPrenomPatient()
                            + "\nStatut : " + row.getStatut()
                            + "\nMotif : " + (row.getMotif() == null ? "—" : row.getMotif()),
                    "Détail du rendez-vous", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        Object choix = JOptionPane.showInputDialog(
                this,
                "RDV #" + row.getId() + " — " + row.getNomPatient() + " " + row.getPrenomPatient()
                        + " (" + row.getDebut().format(HEURE_FORMAT) + " - " + row.getFin().format(HEURE_FORMAT)
                        + ")\nStatut actuel : " + row.getStatut(),
                "Actions sur le rendez-vous",
                JOptionPane.QUESTION_MESSAGE,
                null,
                options.toArray(String[]::new),
                options.get(0));
        if (choix == null) {
            return;
        }

        String action = choix.toString();
        if ("Démarrer consultation".equals(action)) {
            ouvrirConsultationPourRdv(row);
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                switch (action) {
                    case "Confirmer le RDV" -> controller.changerStatut(row.getId(), "CONFIRME");
                    case "Marquer arrivée" -> controller.marquerArrivee(row.getId());
                    case "Annuler le RDV" -> controller.changerStatut(row.getId(), "ANNULE");
                    default -> { }
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    chargerDonneesAgenda();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private void ouvrirConsultationPourRdv(RendezVousRow row) {
        Utilisateur utilisateur = session.getUtilisateur();
        if (utilisateur == null || row.getDossierId() == null) {
            return;
        }
        try {
            ConsultationPanel panel = new ConsultationPanel(
                    row.getDossierId(), utilisateur.getIdUtilisateur(), row.getId());
            JFrame fenetre = new JFrame("DentalSoft — Consultation (RDV #" + row.getId() + ")");
            fenetre.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            fenetre.setSize(1050, 760);
            fenetre.setLocationRelativeTo(this);
            fenetre.setContentPane(panel);
            fenetre.setVisible(true);
        } catch (SQLException | RuntimeException ex) {
            afficherErreur(ex);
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
                    chargerDonneesAgenda();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    lblInfo.setText("Impossible de charger les médecins.");
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private MedecinOptionDTO medecinSelectionne() {
        return (MedecinOptionDTO) cmbMedecin.getSelectedItem();
    }

    private void naviguerVersDateSaisie() {
        try {
            LocalDate date = LocalDate.parse(txtDate.getText().trim(), DATE_FORMAT);
            allerADate(date);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Format de date invalide (jj/mm/aaaa).",
                    "Date invalide", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void deplacerFenetreTemps(int jours) {
        allerADate(dateReference.plusDays(jours));
    }

    private void allerADate(LocalDate date) {
        dateReference = date;
        txtDate.setText(date.format(DATE_FORMAT));
        periodeDebut = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        periodeFin = periodeDebut.plusDays(6);
        conserverDateReference = true;
        Platform.runLater(() -> {
            if (agendaFx != null) {
                agendaFx.setDisplayedLocalDateTime(date.atTime(8, 30));
            }
        });
        chargerDonneesAgenda();
    }

    private void allerAujourdhuiEtProchainRdv() {
        LocalDate aujourdHui = LocalDate.now();
        dateReference = aujourdHui;
        txtDate.setText(aujourdHui.format(DATE_FORMAT));
        conserverDateReference = true;

        MedecinOptionDTO medecin = medecinSelectionne();
        if (medecin == null) {
            allerADate(aujourdHui);
            return;
        }
        Long medecinId = medecin.id();
        LocalDateTime maintenant = LocalDateTime.now();

        new SwingWorker<RendezVousRow, Void>() {
            @Override
            protected RendezVousRow doInBackground() throws Exception {
                List<RendezVousRow> futurs = controller.chargerRendezVous(
                        medecinId, aujourdHui, aujourdHui.plusDays(90));
                RendezVousRow prochain = null;
                for (RendezVousRow r : futurs) {
                    if (r.getDebut() == null) {
                        continue;
                    }
                    String statut = r.getStatut() == null ? "" : r.getStatut().toUpperCase(Locale.ROOT);
                    if (statut.startsWith("ANNUL")) {
                        continue;
                    }
                    if (!r.getDebut().isBefore(maintenant)) {
                        if (prochain == null || r.getDebut().isBefore(prochain.getDebut())) {
                            prochain = r;
                        }
                    }
                }
                return prochain;
            }

            @Override
            protected void done() {
                LocalDateTime cible = LocalDateTime.now();
                try {
                    RendezVousRow prochain = get();
                    if (prochain != null && prochain.getDebut() != null) {
                        cible = prochain.getDebut();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                }
                LocalDate dateCible = cible.toLocalDate();
                LocalDateTime momentCible = cible;
                // Toujours afficher la date d'aujourd'hui dans le champ Date.
                dateReference = aujourdHui;
                txtDate.setText(aujourdHui.format(DATE_FORMAT));
                periodeDebut = dateCible.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                periodeFin = periodeDebut.plusDays(6);
                conserverDateReference = true;
                Platform.runLater(() -> {
                    if (agendaFx != null) {
                        agendaFx.setDisplayedLocalDateTime(momentCible);
                        defilerVersHeure(momentCible);
                    }
                });
                chargerDonneesAgenda();
            }
        }.execute();
    }

    private void defilerVersHeure(LocalDateTime moment) {
        if (agendaFx == null || moment == null) {
            return;
        }
        double heure = moment.getHour() + moment.getMinute() / 60.0;
        // Centre légèrement avant l'heure cible pour voir le créneau en contexte.
        double ratio = Math.max(0.0, Math.min(1.0, (heure - 1.0) / 22.0));
        Platform.runLater(() -> {
            javafx.scene.Node node = agendaFx.lookup(".scroll-pane");
            if (node instanceof javafx.scene.control.ScrollPane scrollPane) {
                scrollPane.setVvalue(ratio);
            }
        });
    }

    public void chargerDonneesAgenda() {
        if (!session.estValide()) {
            return;
        }
        MedecinOptionDTO medecin = medecinSelectionne();
        if (medecin == null) {
            lblInfo.setText("Aucun médecin sélectionné.");
            return;
        }
        Long medecinId = medecin.id();
        LocalDate debut = periodeDebut;
        LocalDate fin = periodeFin;
        LocalDate jourCible = dateReference;

        new SwingWorker<AgendaData, Void>() {
            @Override
            protected AgendaData doInBackground() throws Exception {
                List<RendezVousRow> rdvs = controller.chargerRendezVous(
                        medecinId, debut.minusDays(1), fin.plusDays(1));
                List<CreneauDisponibleDTO> creneaux = controller.chargerCreneauxDisponibles(medecinId, jourCible);
                List<JourIndisponibleDTO> indispos = new ArrayList<>();
                YearMonth ym = YearMonth.from(debut);
                YearMonth ymFin = YearMonth.from(fin);
                while (!ym.isAfter(ymFin)) {
                    indispos.addAll(controller.chargerJoursIndisponibles(medecinId, ym.getYear(), ym.getMonthValue()));
                    ym = ym.plusMonths(1);
                }
                return new AgendaData(rdvs, indispos, creneaux);
            }

            @Override
            protected void done() {
                try {
                    AgendaData data = get();
                    appliquerDonneesSurAgendaFx(data.rdvs(), data.indisponibles());
                    lblInfo.setText(data.rdvs().size() + " RDV(s) · "
                            + data.indisponibles().size() + " jour(s) indisponible(s) du "
                            + debut.format(DATE_FORMAT) + " au " + fin.format(DATE_FORMAT));
                    lblCreneaux.setText(data.creneaux().isEmpty()
                            ? "Aucun créneau libre le " + jourCible.format(DATE_FORMAT)
                            : data.creneaux().size() + " créneau(x) libre(s) le " + jourCible.format(DATE_FORMAT));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    lblInfo.setText("Erreur lors du chargement de l'agenda.");
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private record AgendaData(
            List<RendezVousRow> rdvs,
            List<JourIndisponibleDTO> indisponibles,
            List<CreneauDisponibleDTO> creneaux
    ) {
    }

    private void appliquerDonneesSurAgendaFx(
            List<RendezVousRow> rdvs, List<JourIndisponibleDTO> indisponibles) {
        Platform.runLater(() -> {
            if (agendaFx == null) {
                return;
            }
            rendezVousParItem.clear();
            indisponiblesItems.clear();
            List<Agenda.Appointment> items = new ArrayList<>();

            for (JourIndisponibleDTO j : indisponibles) {
                String motif = j.getMotif() == null || j.getMotif().isBlank() ? "Indisponible" : j.getMotif();
                Agenda.Appointment item = new Agenda.AppointmentImplLocal()
                        .withStartLocalDateTime(j.getDateJour().atStartOfDay())
                        .withEndLocalDateTime(j.getDateJour().atTime(23, 59))
                        .withWholeDay(true)
                        .withDraggable(false)
                        .withSummary("INDISPONIBLE — " + motif)
                        .withDescription(motif)
                        .withAppointmentGroup(grpIndisponible);
                indisponiblesItems.add(item);
                items.add(item);
            }

            for (RendezVousRow r : rdvs) {
                String patient = r.getNomPatient() + " " + r.getPrenomPatient();
                String motif = r.getMotif() == null || r.getMotif().isBlank() ? "Consultation" : r.getMotif();
                Agenda.Appointment item = new Agenda.AppointmentImplLocal()
                        .withStartLocalDateTime(r.getDebut())
                        .withEndLocalDateTime(r.getFin())
                        .withSummary(patient + "\n" + motif)
                        .withDescription("Statut : " + r.getStatut())
                        .withDraggable(!"ANNULE".equals(r.getStatut()) && session.peut(Permission.RDV_MODIFIER))
                        .withAppointmentGroup(groupePourStatut(r.getStatut()));
                rendezVousParItem.put(item, r);
                items.add(item);
            }

            agendaFx.appointments().setAll(items);
            agendaFx.refresh();
            appliquerHauteurHoraire(agendaFx.getSkin());
        });
    }

    private Agenda.AppointmentGroup groupePourStatut(String statut) {
        if ("CONFIRME".equalsIgnoreCase(statut)) {
            return grpConfirme;
        }
        if ("EN_ATTENTE".equalsIgnoreCase(statut)) {
            return grpAttente;
        }
        if ("ANNULE".equalsIgnoreCase(statut) || "TERMINE".equalsIgnoreCase(statut)) {
            return grpAnnule;
        }
        return grpPlanifie;
    }

    private void deplacerRdvDepuisAgenda(
            RendezVousRow row, LocalDateTime nouveauDebut, LocalDateTime nouvelleFin) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                controller.deplacerRendezVous(row.getId(), nouveauDebut, nouvelleFin);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    chargerDonneesAgenda();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                    chargerDonneesAgenda();
                }
            }
        }.execute();
    }

    private void ouvrirCreationRdv(LocalDateTime debut, LocalDateTime fin) {
        MedecinOptionDTO medecin = medecinSelectionne();
        Long medecinId = medecin != null ? medecin.id() : medecinInitial;
        Window owner = SwingUtilities.getWindowAncestor(this);
        RendezVousDialog dialog = new RendezVousDialog(
                owner, controller.getService(), medecinId, null, debut, fin);
        dialog.setVisible(true);
        if (dialog.isEnregistre()) {
            var cree = dialog.getRendezVousCree();
            if (cree != null && cree.getDebut() != null) {
                LocalDate d = cree.getDebut().toLocalDate();
                if (d.isBefore(periodeDebut) || d.isAfter(periodeFin)) {
                    allerADate(d);
                    return;
                }
            }
            chargerDonneesAgenda();
        }
    }

    private void bloquerDateCourante() {
        MedecinOptionDTO medecin = medecinSelectionne();
        if (medecin == null) {
            return;
        }
        LocalDate date;
        try {
            date = LocalDate.parse(txtDate.getText().trim(), DATE_FORMAT);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Date invalide (jj/mm/aaaa).",
                    "Erreur", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String motif = JOptionPane.showInputDialog(
                this, "Motif d'indisponibilité pour le " + date.format(DATE_FORMAT) + " :", "Congé");
        if (motif == null) {
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                controller.ajouterJourIndisponible(medecin.id(), date, motif);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    chargerDonneesAgenda();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private void ouvrirDialogueIndisponibilites() {
        MedecinOptionDTO medecin = medecinSelectionne();
        if (medecin == null || indisponibiliteController == null) {
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialogue = new JDialog(
                owner, "Jours indisponibles — " + medecin.nomComplet(),
                JDialog.ModalityType.APPLICATION_MODAL);
        dialogue.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialogue.setSize(680, 460);
        dialogue.setLocationRelativeTo(this);
        dialogue.setContentPane(new IndisponibilitePanel(
                indisponibiliteController, medecin.id(), this::chargerDonneesAgenda));
        dialogue.setVisible(true);
    }

    private void afficherErreur(Throwable cause) {
        if (!session.estValide() || !isShowing()) {
            return;
        }
        String message = cause == null || cause.getMessage() == null || cause.getMessage().isBlank()
                ? "Une erreur est survenue."
                : cause.getMessage();
        JOptionPane.showMessageDialog(this, message, "Erreur Agenda", JOptionPane.ERROR_MESSAGE);
    }
}
