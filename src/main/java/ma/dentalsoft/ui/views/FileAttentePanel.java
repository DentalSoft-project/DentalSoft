package ma.dentalsoft.ui.views;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.dto.FileAttenteItemDTO;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.controllers.FileAttenteController;
import ma.dentalsoft.ui.theme.UserAppearancePrefs;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Salle d'attente / File d'attente interactive en JavaFX intégrée via JFXPanel (§1, §3).
 * - Animations fluides (200–400 ms) : arrivée en glissant, pulsation du patient appelé,
 *   transition de statut, toast de notification et chrono d'attente en direct.
 * - Zéro SQL dans l'UI : passe par FileAttenteController sur un thread de fond.
 */
public class FileAttentePanel extends JPanel {

    private static final DateTimeFormatter HEURE_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final FileAttenteController controller;
    private final SessionManager session;
    private final JFXPanel fxPanel = new JFXPanel();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "dentalsoft-file-attente-bg");
        t.setDaemon(true);
        return t;
    });

    private StackPane rootStack;
    private BorderPane mainLayout;
    private VBox cardsContainer;
    private Label lblKpiPlanifies;
    private Label lblKpiAttente;
    private Label lblKpiAppeles;
    private Label lblKpiConsult;
    private Label lblKpiClotures;
    private ComboBox<String> comboSalleDefaut;
    private Label toastLabel;

    private final Map<Long, String> lastStatutByRdv = new HashMap<>();
    private final Map<Long, Label> timerLabels = new HashMap<>();
    private final Map<Long, LocalDateTime> arriveeByRdv = new HashMap<>();

    private Timeline clockTimeline;
    private Timeline autoRefreshTimeline;
    private volatile boolean scenePrete;
    private final Runnable themeListener;

    public FileAttentePanel(FileAttenteController controller, SessionManager session) {
        this.controller = Objects.requireNonNull(controller, "controller");
        this.session = Objects.requireNonNull(session, "session");
        setLayout(new BorderLayout());
        add(fxPanel, BorderLayout.CENTER);

        this.themeListener = this::appliquerThemeFx;
        UserAppearancePrefs.addListener(this.themeListener);
        ma.dentalsoft.ui.i18n.I18nManager.addListener(this.themeListener);

        Platform.setImplicitExit(false);
        Platform.runLater(this::initialiserSceneFx);
    }

    private void initialiserSceneFx() {
        mainLayout = new BorderPane();
        mainLayout.setPadding(new Insets(18, 22, 18, 22));
        mainLayout.getStyleClass().add("queue-root");

        // En-tête + KPIs
        VBox topBox = new VBox(14);
        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        VBox titles = new VBox(3);
        Label title = new Label("Salle d'attente & File du jour");
        title.getStyleClass().add("queue-title");
        Label subtitle = new Label("Suivi en temps réel : Planifié → En attente → Appelé → En consultation → Clôturé");
        subtitle.getStyleClass().add("queue-subtitle");
        titles.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label lblSalle = new Label("Salle :");
        lblSalle.getStyleClass().add("patient-meta");
        comboSalleDefaut = new ComboBox<>();
        comboSalleDefaut.getItems().addAll("Salle 1", "Salle 2", "Salle 3", "Salle Radio");
        comboSalleDefaut.setValue("Salle 1");

        Button btnRefresh = new Button("Actualiser");
        btnRefresh.getStyleClass().add("btn-secondary");
        btnRefresh.setOnAction(e -> rafraichir());

        headerRow.getChildren().addAll(titles, spacer, lblSalle, comboSalleDefaut, btnRefresh);

        // Bandeau KPIs
        HBox kpiRow = new HBox(12);
        lblKpiPlanifies = new Label("0");
        lblKpiAttente = new Label("0");
        lblKpiAppeles = new Label("0");
        lblKpiConsult = new Label("0");
        lblKpiClotures = new Label("0");
        kpiRow.getChildren().addAll(
                creerKpiChip("Planifiés", lblKpiPlanifies),
                creerKpiChip("En attente", lblKpiAttente),
                creerKpiChip("Appelés", lblKpiAppeles),
                creerKpiChip("En consultation", lblKpiConsult),
                creerKpiChip("Clôturés", lblKpiClotures)
        );
        topBox.getChildren().addAll(headerRow, kpiRow);
        mainLayout.setTop(topBox);

        // Liste animée des cartes patients
        cardsContainer = new VBox(12);
        cardsContainer.setPadding(new Insets(14, 4, 18, 4));
        ScrollPane scroll = new ScrollPane(cardsContainer);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        mainLayout.setCenter(scroll);

        // Toast animé en superposition
        toastLabel = new Label();
        toastLabel.getStyleClass().add("toast-banner");
        toastLabel.setVisible(false);
        toastLabel.setManaged(false);

        rootStack = new StackPane(mainLayout, toastLabel);
        StackPane.setAlignment(toastLabel, Pos.TOP_RIGHT);
        StackPane.setMargin(toastLabel, new Insets(18, 24, 0, 0));

        Scene scene = new Scene(rootStack);
        var cssUrl = getClass().getResource("/styles/file-attente.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        fxPanel.setScene(scene);
        scenePrete = true;
        appliquerThemeFx();

        demarrerTimers();
        rafraichir();
    }

    private VBox creerKpiChip(String label, Label valueLabel) {
        VBox chip = new VBox(2);
        chip.getStyleClass().add("kpi-chip");
        valueLabel.getStyleClass().add("kpi-value");
        Label lbl = new Label(label);
        lbl.getStyleClass().add("kpi-label");
        chip.getChildren().addAll(valueLabel, lbl);
        HBox.setHgrow(chip, Priority.ALWAYS);
        return chip;
    }

    private void demarrerTimers() {
        // Chrono temps d'attente en direct (toutes les secondes)
        clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> mettreAJourChronos()));
        clockTimeline.setCycleCount(Timeline.INDEFINITE);
        clockTimeline.play();

        // Auto-rafraîchissement non bloquant toutes les 12 secondes
        autoRefreshTimeline = new Timeline(new KeyFrame(Duration.seconds(12), e -> {
            if (isShowing() && session.estValide()) {
                rafraichir();
            }
        }));
        autoRefreshTimeline.setCycleCount(Timeline.INDEFINITE);
        autoRefreshTimeline.play();
    }

    public void rafraichir() {
        if (!session.estValide()) return;
        executor.submit(() -> {
            try {
                List<FileAttenteItemDTO> items = controller.listerFileDuJour(null);
                Platform.runLater(() -> afficherItems(items));
            } catch (Exception ex) {
                Platform.runLater(() -> afficherToast("Chargement file d'attente : " + ex.getMessage()));
            }
        });
    }

    private void afficherItems(List<FileAttenteItemDTO> items) {
        if (!scenePrete) return;

        long cPlan = 0, cAtt = 0, cApp = 0, cCons = 0, cClot = 0;
        for (FileAttenteItemDTO it : items) {
            switch (it.statut()) {
                case "PLANIFIE", "CONFIRME" -> cPlan++;
                case "EN_ATTENTE" -> cAtt++;
                case "APPELE" -> cApp++;
                case "EN_CONSULTATION" -> cCons++;
                case "CLOTURE", "TERMINE" -> cClot++;
                default -> {}
            }
        }
        lblKpiPlanifies.setText(String.valueOf(cPlan));
        lblKpiAttente.setText(String.valueOf(cAtt));
        lblKpiAppeles.setText(String.valueOf(cApp));
        lblKpiConsult.setText(String.valueOf(cCons));
        lblKpiClotures.setText(String.valueOf(cClot));

        cardsContainer.getChildren().clear();
        timerLabels.clear();
        arriveeByRdv.clear();

        if (items.isEmpty()) {
            Label empty = new Label("Aucun rendez-vous prévu aujourd'hui dans la salle d'attente.");
            empty.getStyleClass().add("queue-subtitle");
            empty.setPadding(new Insets(36, 0, 0, 10));
            cardsContainer.getChildren().add(empty);
            return;
        }

        int index = 0;
        for (FileAttenteItemDTO item : items) {
            HBox card = creerCartePatient(item);
            cardsContainer.getChildren().add(card);

            String prevStatut = lastStatutByRdv.put(item.rdvId(), item.statut());
            boolean nouvellementEntre = prevStatut == null;
            boolean statutChange = prevStatut != null && !prevStatut.equals(item.statut());

            if (nouvellementEntre) {
                animerEntreeCarte(card, index * 35);
            } else if (statutChange) {
                animerChangementStatut(card);
            }
            if ("APPELE".equals(item.statut())) {
                animerPatientAppele(card);
            }
            index++;
        }
        mettreAJourChronos();
        ma.dentalsoft.ui.i18n.I18nManager.translateFxTree(mainLayout);
    }

    private HBox creerCartePatient(FileAttenteItemDTO item) {
        HBox card = new HBox(16);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("patient-card");
        if ("APPELE".equals(item.statut())) {
            card.getStyleClass().add("patient-card-called");
        }

        // Infos patient + RDV
        VBox info = new VBox(4);
        Label nom = new Label(item.patientNomComplet());
        nom.getStyleClass().add("patient-name");

        String horaire = item.debut() != null ? item.debut().format(HEURE_FMT) : "--:--";
        if (item.fin() != null) horaire += " - " + item.fin().format(HEURE_FMT);
        String motif = (item.motif() == null || item.motif().isBlank()) ? "Consultation" : item.motif();
        Label meta = new Label(horaire + "  •  " + item.medecinNomComplet() + "  •  " + motif);
        meta.getStyleClass().add("patient-meta");
        info.getChildren().addAll(nom, meta);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Salle + Chrono d'attente en direct + Badge statut
        Label roomBadge = new Label(item.salleAffichage());
        roomBadge.getStyleClass().add("room-badge");

        Label statusBadge = new Label(libelleStatut(item.statut()));
        statusBadge.getStyleClass().addAll("status-badge", "status-" + item.statut());

        HBox badges = new HBox(8);
        badges.setAlignment(Pos.CENTER_RIGHT);
        if (("EN_ATTENTE".equals(item.statut()) || "APPELE".equals(item.statut())) && item.arriveeAt() != null) {
            Label timer = new Label("00:00");
            timer.getStyleClass().add("wait-timer");
            timerLabels.put(item.rdvId(), timer);
            arriveeByRdv.put(item.rdvId(), item.arriveeAt());
            badges.getChildren().add(timer);
        }
        badges.getChildren().addAll(roomBadge, statusBadge);

        // Boutons d'action selon le rôle et le statut
        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);
        boolean estMedecin = session.aLeRole(Role.MEDECIN);

        if ("PLANIFIE".equals(item.statut()) || "CONFIRME".equals(item.statut())) {
            Button btnConfirmer = new Button("Confirmer présence");
            btnConfirmer.getStyleClass().add("btn-accent");
            btnConfirmer.setOnAction(e -> executerAction(
                    () -> controller.confirmerPresence(item.rdvId(), comboSalleDefaut.getValue()),
                    "Présence confirmée — " + item.medecinNomComplet() + " notifié."));
            actions.getChildren().add(btnConfirmer);
        } else if ("EN_ATTENTE".equals(item.statut()) && estMedecin) {
            Button btnAppeler = new Button("Appeler le patient");
            btnAppeler.getStyleClass().add("btn-primary");
            btnAppeler.setOnAction(e -> executerAction(
                    () -> controller.appelerPatient(item.rdvId()),
                    item.patientNomComplet() + " appelé — secrétaires notifiées."));
            actions.getChildren().add(btnAppeler);
        } else if (("APPELE".equals(item.statut()) || "EN_CONSULTATION".equals(item.statut())) && estMedecin) {
            Button btnOuvrir = new Button("EN_CONSULTATION".equals(item.statut())
                    ? "Reprendre consultation" : "Ouvrir consultation");
            btnOuvrir.getStyleClass().add("btn-primary");
            btnOuvrir.setOnAction(e -> ouvrirConsultationDepuisFile(item));
            actions.getChildren().add(btnOuvrir);
        }

        card.getChildren().addAll(info, spacer, badges, actions);
        return card;
    }

    private void executerAction(ActionRdv action, String messageSucces) {
        executor.submit(() -> {
            try {
                action.executer();
                Platform.runLater(() -> {
                    afficherToast(messageSucces);
                    rafraichir();
                });
            } catch (Exception ex) {
                Platform.runLater(() -> afficherToast("Erreur : " + ex.getMessage()));
            }
        });
    }

    private void ouvrirConsultationDepuisFile(FileAttenteItemDTO item) {
        executor.submit(() -> {
            try {
                if ("APPELE".equals(item.statut())) {
                    controller.demarrerConsultation(item.rdvId());
                }
                Platform.runLater(this::rafraichir);
                SwingUtilities.invokeLater(() -> {
                    try {
                        JFrame frame = new JFrame("DentalSoft — Consultation (" + item.patientNomComplet() + ")");
                        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                        frame.setSize(new Dimension(1080, 760));
                        frame.setLocationRelativeTo(this);
                        frame.setContentPane(new ConsultationPanel(
                                item.dossierId(), item.medecinId(), item.rdvId()));
                        frame.addWindowListener(new java.awt.event.WindowAdapter() {
                            @Override public void windowClosed(java.awt.event.WindowEvent e) { rafraichir(); }
                        });
                        frame.setVisible(true);
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, ex.getMessage(), "Consultation", JOptionPane.ERROR_MESSAGE);
                    }
                });
            } catch (Exception ex) {
                Platform.runLater(() -> afficherToast("Erreur : " + ex.getMessage()));
            }
        });
    }

    private void mettreAJourChronos() {
        LocalDateTime now = LocalDateTime.now();
        for (var entry : timerLabels.entrySet()) {
            LocalDateTime arr = arriveeByRdv.get(entry.getKey());
            if (arr != null) {
                long secs = Math.max(0, java.time.Duration.between(arr, now).getSeconds());
                long mins = secs / 60;
                long rem = secs % 60;
                entry.getValue().setText(String.format("⏱ %02d:%02d", mins, rem));
            }
        }
    }

    /** Animation 1 : glissement depuis la droite + fondu (320 ms, non bloquante). */
    private static void animerEntreeCarte(Node node, int delayMs) {
        node.setOpacity(0);
        node.setTranslateX(28);
        FadeTransition ft = new FadeTransition(Duration.millis(300), node);
        ft.setFromValue(0);
        ft.setToValue(1);
        TranslateTransition tt = new TranslateTransition(Duration.millis(320), node);
        tt.setFromX(28);
        tt.setToX(0);
        tt.setInterpolator(Interpolator.EASE_OUT);
        ParallelTransition pt = new ParallelTransition(ft, tt);
        pt.setDelay(Duration.millis(Math.min(delayMs, 240)));
        pt.play();
    }

    /** Animation 2 : pulsation douce lors d'un changement de statut (260 ms). */
    private static void animerChangementStatut(Node node) {
        ScaleTransition st = new ScaleTransition(Duration.millis(240), node);
        st.setFromX(0.97);
        st.setFromY(0.97);
        st.setToX(1.015);
        st.setToY(1.015);
        st.setAutoReverse(true);
        st.setCycleCount(2);
        st.play();
    }

    /** Animation 3 : mise en évidence du patient appelé (380 ms). */
    private static void animerPatientAppele(Node node) {
        ScaleTransition pulse = new ScaleTransition(Duration.millis(380), node);
        pulse.setFromX(1.0);
        pulse.setFromY(1.0);
        pulse.setToX(1.012);
        pulse.setToY(1.012);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(4);
        pulse.play();
    }

    /** Toast de notification animé (280 ms). */
    private void afficherToast(String message) {
        if (!scenePrete || toastLabel == null) return;
        toastLabel.setText(message);
        toastLabel.setManaged(true);
        toastLabel.setVisible(true);
        toastLabel.setOpacity(0);
        toastLabel.setTranslateY(-14);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(250), toastLabel);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        TranslateTransition slideIn = new TranslateTransition(Duration.millis(260), toastLabel);
        slideIn.setFromY(-14);
        slideIn.setToY(0);

        ParallelTransition in = new ParallelTransition(fadeIn, slideIn);
        in.setOnFinished(e -> {
            PauseTransition pause = new PauseTransition(Duration.seconds(3.2));
            pause.setOnFinished(ev -> {
                FadeTransition fadeOut = new FadeTransition(Duration.millis(280), toastLabel);
                fadeOut.setFromValue(1);
                fadeOut.setToValue(0);
                fadeOut.setOnFinished(fin -> {
                    toastLabel.setVisible(false);
                    toastLabel.setManaged(false);
                });
                fadeOut.play();
            });
            pause.play();
        });
        in.play();
    }

    private void appliquerThemeFx() {
        Platform.runLater(() -> {
            if (!scenePrete || mainLayout == null) return;
            var u = session.getUtilisateur();
            String login = u != null ? u.getLogin() : null;
            boolean sombre = UserAppearancePrefs.getThemeMode(login) == UserAppearancePrefs.ThemeMode.SOMBRE;
            mainLayout.getStyleClass().remove("dark-theme");
            if (sombre) {
                mainLayout.getStyleClass().add("dark-theme");
            }
            ma.dentalsoft.ui.i18n.I18nManager.translateFxTree(mainLayout);
        });
    }

    private static String libelleStatut(String statut) {
        return switch (statut) {
            case "PLANIFIE", "CONFIRME" -> "Planifié";
            case "EN_ATTENTE" -> "En attente";
            case "APPELE" -> "Appelé";
            case "EN_CONSULTATION" -> "En consultation";
            case "CLOTURE", "TERMINE" -> "Clôturé";
            default -> statut;
        };
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        UserAppearancePrefs.removeListener(themeListener);
        ma.dentalsoft.ui.i18n.I18nManager.removeListener(themeListener);
        Platform.runLater(() -> {
            if (clockTimeline != null) clockTimeline.stop();
            if (autoRefreshTimeline != null) autoRefreshTimeline.stop();
        });
    }

    @FunctionalInterface
    private interface ActionRdv {
        void executer() throws Exception;
    }
}
