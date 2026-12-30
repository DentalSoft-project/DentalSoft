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
    private final JButton btnPrecedent = new ma.dentalsoft.ui.components.PillButton("‹ Sem.", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
    private final JButton btnAujourdhui = new ma.dentalsoft.ui.components.PillButton("Aujourd'hui", ma.dentalsoft.ui.components.PillButton.Style.NAVY_PRIMARY);
    private final JButton btnSuivant = new ma.dentalsoft.ui.components.PillButton("Sem. ›", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
    private final JButton btnAller = new ma.dentalsoft.ui.components.PillButton("Aller", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
    private final JButton btnNouveauRdv = new ma.dentalsoft.ui.components.PillButton("+ Nouveau RDV", ma.dentalsoft.ui.components.PillButton.Style.TEAL_PRIMARY);
    private final JButton btnBloquerJour = new ma.dentalsoft.ui.components.PillButton("Bloquer jour", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
    private final JButton btnIndisponibilites = new ma.dentalsoft.ui.components.PillButton("Indisponibilités", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
    private final JButton btnRafraichir = new ma.dentalsoft.ui.components.PillButton("Actualiser", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
    private final JLabel lblInfo = new JLabel("Initialisation de l'agenda…");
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
        setLayout(new BorderLayout(0, 10));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(14, 18, 12, 18));

        btnNouveauRdv.setEnabled(session.peut(Permission.RDV_CREER));
        btnBloquerJour.setEnabled(session.peut(Permission.AGENDA_CREER));
        btnIndisponibilites.setEnabled(session.peut(Permission.AGENDA_CONSULTER));

        JPanel entete = ma.dentalsoft.ui.components.ScrollablePagePanel.creerEntetePage(
                "Agenda médical",
                "Planification, créneaux libres et suivi des rendez-vous",
                btnNouveauRdv,
                btnRafraichir);

        CardPanel barreOutils = new CardPanel(new ma.dentalsoft.ui.components.WrapLayout(FlowLayout.LEFT, 8, 5), 10, 8);
        JLabel lblMed = new JLabel("Médecin :");
        lblMed.setFont(UiTypography.label());
        lblMed.setForeground(UiColors.SECONDARY);
        cmbMedecin.setPreferredSize(new Dimension(190, 36));
        JLabel lblDate = new JLabel("Date :");
        lblDate.setFont(UiTypography.label());
        lblDate.setForeground(UiColors.SECONDARY);
        txtDate.setText(dateReference.format(DATE_FORMAT));
        txtDate.setPreferredSize(new Dimension(112, 36));
        barreOutils.add(lblMed);
        barreOutils.add(cmbMedecin);
        barreOutils.add(lblDate);
        barreOutils.add(txtDate);
        barreOutils.add(btnAller);
        barreOutils.add(btnPrecedent);
        barreOutils.add(btnAujourdhui);
        barreOutils.add(btnSuivant);
        barreOutils.add(btnBloquerJour);
        barreOutils.add(btnIndisponibilites);

        JPanel nord = new JPanel(new BorderLayout(0, 8));
        nord.setOpaque(false);
        nord.add(entete, BorderLayout.NORTH);
        nord.add(barreOutils, BorderLayout.CENTER);
        add(nord, BorderLayout.NORTH);

        CardPanel carteAgenda = new CardPanel(new BorderLayout(), 6, 6);
        carteAgenda.add(jfxPanel, BorderLayout.CENTER);
        add(carteAgenda, BorderLayout.CENTER);

        JPanel barreInfo = new JPanel(new BorderLayout(12, 0));
        barreInfo.setOpaque(false);
        lblInfo.setFont(UiTypography.caption());
        lblInfo.setForeground(UiColors.PRIMARY);
        lblCreneaux.setFont(UiTypography.caption());
        lblCreneaux.setForeground(UiColors.SECONDARY);
        barreInfo.add(lblInfo, BorderLayout.CENTER);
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
        btnAujourdhui.addActionListener(e -> allerADate(LocalDate.now()));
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
                        dateReference = debut;
                        txtDate.setText(dateReference.format(DATE_FORMAT));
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

            javafx.scene.control.Button btnVueSemaine = new javafx.scene.control.Button("Semaine");
            javafx.scene.control.Button btnVueJour = new javafx.scene.control.Button("Jour");
            Runnable majStyleVue = () -> {
                boolean isDay = agendaFx.getSkin() instanceof jfxtras.internal.scene.control.skin.agenda.AgendaDaySkin;
                String actif = "-fx-background-color: #0F3559; -fx-text-fill: white; -fx-font-weight: bold; "
                        + "-fx-background-radius: 999; -fx-padding: 5 14 5 14; -fx-cursor: hand; -fx-font-size: 11.5px;";
                String inactif = "-fx-background-color: #E6EEF6; -fx-text-fill: #0F3559; -fx-font-weight: bold; "
                        + "-fx-background-radius: 999; -fx-padding: 5 14 5 14; -fx-cursor: hand; -fx-font-size: 11.5px;";
                btnVueSemaine.setStyle(isDay ? inactif : actif);
                btnVueJour.setStyle(isDay ? actif : inactif);
            };
            btnVueSemaine.setOnAction(e -> {
                agendaFx.setSkin(new jfxtras.internal.scene.control.skin.agenda.AgendaWeekSkin(agendaFx));
                majStyleVue.run();
                appliquerHauteurHoraire(agendaFx.getSkin());
            });
            btnVueJour.setOnAction(e -> {
                agendaFx.setSkin(new jfxtras.internal.scene.control.skin.agenda.AgendaDaySkin(agendaFx));
                majStyleVue.run();
                appliquerHauteurHoraire(agendaFx.getSkin());
            });
            majStyleVue.run();

            HBox vueToggle = new HBox(6, btnVueSemaine, btnVueJour);
            vueToggle.setAlignment(Pos.CENTER_LEFT);

            javafx.scene.layout.FlowPane barreFx = new javafx.scene.layout.FlowPane(10, 6);
            barreFx.setAlignment(Pos.CENTER_LEFT);
            barreFx.setPadding(new Insets(8, 12, 8, 12));
            barreFx.setStyle("-fx-background-color: #EDF3FA; -fx-border-color: #DCE8F4; -fx-border-width: 0 0 1 0;");
            barreFx.getChildren().addAll(
                    vueToggle,
                    badgeLegende("●  Planifié", "#DBEAFE", "#1D4ED8"),
                    badgeLegende("✓  Confirmé", "#CCFBF1", "#0F766E"),
                    badgeLegende("●  En attente", "#FEF3C7", "#B45309"),
                    badgeLegende("✕  Annulé", "#E2E8F0", "#475569"),
                    badgeLegende("■  Indisponible", "#FEE2E2", "#B91C1C")
            );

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
                        barreFx.setStyle("-fx-background-color: #1B2330; -fx-border-color: #2E3C52; -fx-border-width: 0 0 1 0;");
                    } else {
                        barreFx.setStyle("-fx-background-color: #EDF3FA; -fx-border-color: #DCE8F4; -fx-border-width: 0 0 1 0;");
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
     * Laisse JFXtras gérer nativement la grille 24h (zéro décalage / zéro zone grise),
     * adapte l'affichage des cartes RDV courtes (<= 30 min : « HH:mm · Patient » sur une ligne)
     * et installe une infobulle complète au survol de chaque rendez-vous.
     */
    private void appliquerHauteurHoraire(javafx.scene.control.Skin<?> skin) {
        if (agendaFx == null) {
            return;
        }
        Platform.runLater(() -> {
            enrichirCartesRendezVous();
            centrerSurJourneeOuvree();
        });
    }

    private void enrichirCartesRendezVous() {
        if (agendaFx == null) {
            return;
        }
        for (Node node : agendaFx.lookupAll(".Appointment")) {
            if (!(node instanceof javafx.scene.layout.Region pane)) {
                continue;
            }
            javafx.scene.text.Text timeText = null;
            javafx.scene.text.Text summaryText = null;
            for (Node child : pane.getChildrenUnmodifiable()) {
                if (child instanceof javafx.scene.text.Text t) {
                    if (t.getStyleClass().contains("AppointmentTimeLabel")) {
                        timeText = t;
                    } else if (t.getStyleClass().contains("AppointmentLabel")) {
                        summaryText = t;
                    }
                }
            }
            if (timeText == null || summaryText == null) {
                continue;
            }
            final javafx.scene.text.Text tNode = timeText;
            final javafx.scene.text.Text sNode = summaryText;
            String origTime = (String) pane.getProperties().computeIfAbsent(
                    "dentalsoft.origTime", k -> tNode.getText());
            String origSummary = (String) pane.getProperties().computeIfAbsent(
                    "dentalsoft.origSummary", k -> sNode.getText());
            if (origSummary == null || origSummary.isBlank()) {
                continue;
            }
            String tooltipTxt = (origTime == null ? "" : origTime + "\n") + origSummary;
            javafx.scene.control.Tooltip tip = new javafx.scene.control.Tooltip(tooltipTxt);
            tip.setShowDelay(javafx.util.Duration.millis(200));
            javafx.scene.control.Tooltip.install(pane, tip);

            double h = pane.getPrefHeight() > 0 ? pane.getPrefHeight() : pane.getBoundsInLocal().getHeight();
            if (h < 38.0) {
                String debut = origTime != null && origTime.contains("-")
                        ? origTime.substring(0, origTime.indexOf('-')).trim()
                        : (origTime == null ? "" : origTime.trim());
                String premiereLigne = origSummary.contains("\n")
                        ? origSummary.substring(0, origSummary.indexOf('\n')).trim()
                        : origSummary.trim();
                timeText.setText(debut.isEmpty() ? premiereLigne : debut + " · " + premiereLigne);
                summaryText.setVisible(false);
            } else {
                timeText.setText(origTime);
                summaryText.setText(origSummary);
                summaryText.setVisible(true);
            }
        }
    }

    private void centrerSurJourneeOuvree() {
        if (agendaFx == null) {
            return;
        }
        for (Node n : agendaFx.lookupAll(".scroll-pane")) {
            if (n instanceof ScrollPane sp) {
                sp.setVvalue(0.34); // ~08h00 en haut de la zone visible
                break;
            }
        }
    }

    private Label badgeLegende(String texte, String couleurHex, String texteHex) {
        Label badge = new Label(texte);
        badge.setStyle("-fx-background-color: " + couleurHex
                + "; -fx-text-fill: " + texteHex + "; -fx-font-size: 10.5px; -fx-font-weight: bold;"
                + " -fx-padding: 3 8 3 8; -fx-background-radius: 10;");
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
            fenetre.setSize(ma.dentalsoft.ui.theme.UiTheme.fitToScreen(1050, 760));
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
        Platform.runLater(() -> {
            if (agendaFx != null) {
                agendaFx.setDisplayedLocalDateTime(date.atTime(8, 30));
            }
        });
        chargerDonneesAgenda();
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
                String patient = (r.getPrenomPatient() == null ? "" : r.getPrenomPatient().trim() + " ")
                        + (r.getNomPatient() == null ? "" : r.getNomPatient().trim());
                patient = patient.trim();
                String motif = r.getMotif() == null || r.getMotif().isBlank() ? "Consultation" : r.getMotif().trim();
                Agenda.Appointment item = new Agenda.AppointmentImplLocal()
                        .withStartLocalDateTime(r.getDebut())
                        .withEndLocalDateTime(r.getFin())
                        .withSummary(patient + "\n" + motif)
                        .withDescription(r.getDebut().format(HEURE_FORMAT) + "–" + r.getFin().format(HEURE_FORMAT)
                                + " · " + patient + " — " + motif + " (" + r.getStatut() + ")")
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
        if ("CONFIRME".equalsIgnoreCase(statut)
                || "EN_CONSULTATION".equalsIgnoreCase(statut)
                || "APPELE".equalsIgnoreCase(statut)) {
            return grpConfirme;
        }
        if ("EN_ATTENTE".equalsIgnoreCase(statut)
                || "ATTENTE_PAIEMENT".equalsIgnoreCase(statut)) {
            return grpAttente;
        }
        if ("ANNULE".equalsIgnoreCase(statut)
                || "TERMINE".equalsIgnoreCase(statut)
                || "CLOTURE".equalsIgnoreCase(statut)) {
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
        dialogue.setSize(ma.dentalsoft.ui.theme.UiTheme.fitToScreen(680, 460));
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
