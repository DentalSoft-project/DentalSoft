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
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.util.Duration;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.dto.FileAttenteItemDTO;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.controllers.FileAttenteController;
import ma.dentalsoft.ui.i18n.I18nManager;
import ma.dentalsoft.ui.theme.UserAppearancePrefs;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Salle d'attente / File d'attente interactive en JavaFX intégrée via JFXPanel,
 * fidèle à la maquette « Tableau de file d'attente dentaire » (§1, §3) :
 * - Bandeau « Actuellement en consultation » + carte « Temps d'attente ≈ X min »
 * - Tableau animé « Liste d'attente » (Position, N° RDV, Patient, Motif, Heure, Statut)
 * - Colonne droite : carte Navy « Patients en attente », « Prochain rendez-vous », Donut « Répartition des motifs »
 * - Barre inférieure : « Appeler le prochain > », « Suivant », « Mettre en pause », « Actualiser »
 */
public class FileAttentePanel extends JPanel {

    private static final DateTimeFormatter HEURE_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final Color[] DONUT_COLORS = {
            Color.web("#0F3559"), Color.web("#14B8A6"), Color.web("#60A5FA"), Color.web("#CBD5E1")
    };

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

    // Hero card ("Actuellement en consultation")
    private HBox heroCard;
    private Label lblHeroAvatar;
    private Label lblHeroBadge;
    private Label lblHeroName;
    private Label lblHeroMeta;
    private Label lblHeroMotif;

    // Wait time card
    private Label lblWaitMinutes;
    private ProgressBar waitProgress;

    // Left table ("Liste d'attente")
    private TextField txtSearch;
    private ComboBox<String> comboFiltreStatut;
    private ComboBox<String> comboSalleDefaut;
    private VBox rowsContainer;
    private Label lblTotalFile;

    // Right column KPIs
    private Label lblNbEnAttente;
    private Label lblNextTime;
    private Label lblNextPatient;
    private Label lblNextMotif;
    private StackPane donutContainer;
    private VBox donutLegend;

    // Bottom buttons
    private Button btnAppelerProchain;
    private Button btnSuivant;
    private Button btnPause;
    private Label toastLabel;

    private List<FileAttenteItemDTO> allItems = List.of();
    private Long selectedRdvId;
    private final Map<Long, String> lastStatutByRdv = new HashMap<>();
    private Timeline clockTimeline;
    private Timeline autoRefreshTimeline;
    private volatile boolean scenePrete;
    private volatile boolean enPause;
    private final Runnable themeListener;

    public FileAttentePanel(FileAttenteController controller, SessionManager session) {
        this.controller = Objects.requireNonNull(controller, "controller");
        this.session = Objects.requireNonNull(session, "session");
        setLayout(new BorderLayout());
        add(fxPanel, BorderLayout.CENTER);

        this.themeListener = this::appliquerThemeEtLangueFx;
        UserAppearancePrefs.addListener(this.themeListener);
        I18nManager.addListener(this.themeListener);

        Platform.setImplicitExit(false);
        Platform.runLater(this::initialiserSceneFx);
    }

    private void initialiserSceneFx() {
        mainLayout = new BorderPane();
        mainLayout.setPadding(new Insets(16, 22, 16, 22));
        mainLayout.getStyleClass().add("queue-root");

        // --- TOP : En-tête + Ligne Hero & Temps d'attente ---
        VBox topSection = new VBox(14);
        topSection.getChildren().addAll(creerEnTete(), creerLigneHero());
        mainLayout.setTop(topSection);

        // --- CENTER : Liste d'attente (gauche) + KPIs droite ---
        HBox centerSplit = new HBox(16);
        centerSplit.setPadding(new Insets(14, 0, 14, 0));

        VBox leftCard = creerCarteListeAttente();
        VBox rightColumn = creerColonneDroite();
        HBox.setHgrow(leftCard, Priority.ALWAYS);
        rightColumn.setPrefWidth(300);
        rightColumn.setMinWidth(270);
        rightColumn.setMaxWidth(330);

        centerSplit.getChildren().addAll(leftCard, rightColumn);
        mainLayout.setCenter(centerSplit);

        // --- BOTTOM : Barre d'actions pilules + slogan ---
        mainLayout.setBottom(creerBarreActions());

        // --- Toast superposé ---
        toastLabel = new Label();
        toastLabel.getStyleClass().add("toast-banner");
        toastLabel.setVisible(false);
        toastLabel.setManaged(false);

        rootStack = new StackPane(mainLayout, toastLabel);
        StackPane.setAlignment(toastLabel, Pos.TOP_RIGHT);
        StackPane.setMargin(toastLabel, new Insets(16, 24, 0, 0));

        Scene scene = new Scene(rootStack);
        var cssUrl = getClass().getResource("/styles/file-attente.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        fxPanel.setScene(scene);
        scenePrete = true;
        appliquerThemeEtLangueFx();

        demarrerTimers();
        rafraichir();
    }

    private HBox creerEnTete() {
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox titles = new VBox(2);
        Label title = new Label("File d'attente");
        title.getStyleClass().add("queue-title");
        Label subtitle = new Label("Gestion en temps réel de la salle d'attente");
        subtitle.getStyleClass().add("queue-subtitle");
        titles.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label lblSalle = new Label("Salle :");
        lblSalle.getStyleClass().add("row-text-bold");
        comboSalleDefaut = new ComboBox<>();
        comboSalleDefaut.getItems().addAll("Salle 1", "Salle 2", "Salle 3", "Salle Radio");
        comboSalleDefaut.setValue("Salle 1");

        header.getChildren().addAll(titles, spacer, lblSalle, comboSalleDefaut);
        return header;
    }

    private HBox creerLigneHero() {
        HBox row = new HBox(16);

        // Carte gauche : Actuellement en consultation / appelé
        heroCard = new HBox(18);
        heroCard.setAlignment(Pos.CENTER_LEFT);
        heroCard.getStyleClass().add("hero-card");
        HBox.setHgrow(heroCard, Priority.ALWAYS);

        StackPane avatarWrap = new StackPane();
        Circle avatarCircle = new Circle(34, Color.web("#1F4E79"));
        avatarCircle.setStroke(Color.web("#14B8A6"));
        avatarCircle.setStrokeWidth(3);
        lblHeroAvatar = new Label("--");
        lblHeroAvatar.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: bold;");
        Label checkDot = new Label("✓");
        checkDot.setStyle("-fx-background-color: #10B981; -fx-text-fill: white; -fx-font-size: 10px; "
                + "-fx-font-weight: bold; -fx-background-radius: 999; -fx-min-width: 20; -fx-min-height: 20; -fx-alignment: center;");
        StackPane.setAlignment(checkDot, Pos.BOTTOM_RIGHT);
        avatarWrap.getChildren().addAll(avatarCircle, lblHeroAvatar, checkDot);

        VBox heroInfo = new VBox(5);
        lblHeroBadge = new Label("▶  Actuellement en consultation");
        lblHeroBadge.getStyleClass().add("hero-badge");
        lblHeroName = new Label("Aucun patient en cours");
        lblHeroName.getStyleClass().add("hero-patient-name");
        lblHeroMeta = new Label("RDV —   |   --:--   |   Salle 1");
        lblHeroMeta.getStyleClass().add("hero-meta");
        heroInfo.getChildren().addAll(lblHeroBadge, lblHeroName, lblHeroMeta);

        Region sep = new Region();
        sep.setPrefWidth(1);
        sep.setMaxHeight(56);
        sep.setStyle("-fx-background-color: #D5E4F0;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        StackPane toothCircle = new StackPane();
        Circle bgTooth = new Circle(28, Color.web("#E0F7FA"));
        bgTooth.setStroke(Color.web("#7DD3FC"));
        bgTooth.setStrokeWidth(1.5);
        Label toothGlyph = new Label("🦷");
        toothGlyph.setStyle("-fx-font-size: 24px;");
        toothCircle.getChildren().addAll(bgTooth, toothGlyph);

        VBox motifBox = new VBox(2);
        Label lblMotifTitle = new Label("Motif");
        lblMotifTitle.getStyleClass().add("hero-motif-label");
        lblHeroMotif = new Label("—");
        lblHeroMotif.getStyleClass().add("hero-motif-value");
        motifBox.getChildren().addAll(lblMotifTitle, lblHeroMotif);

        heroCard.getChildren().addAll(avatarWrap, heroInfo, spacer, sep, toothCircle, motifBox);

        // Carte droite : Temps d'attente ≈ X min
        VBox waitCard = new VBox(10);
        waitCard.getStyleClass().add("wait-card");
        waitCard.setPrefWidth(300);
        waitCard.setMinWidth(270);
        waitCard.setMaxWidth(330);
        waitCard.setAlignment(Pos.CENTER_LEFT);

        HBox waitTop = new HBox(14);
        waitTop.setAlignment(Pos.CENTER_LEFT);
        StackPane clockBadge = new StackPane();
        Circle clockBg = new Circle(24, Color.web("#D5F3F6"));
        Label clockIcon = new Label("⏱");
        clockIcon.setStyle("-fx-font-size: 22px; -fx-text-fill: #0F4C81;");
        clockBadge.getChildren().addAll(clockBg, clockIcon);

        VBox waitTexts = new VBox(1);
        Label lblWaitTitle = new Label("Temps d'attente");
        lblWaitTitle.getStyleClass().add("hero-motif-label");
        lblWaitMinutes = new Label("≈ 0 min");
        lblWaitMinutes.getStyleClass().add("wait-big-value");
        waitTexts.getChildren().addAll(lblWaitTitle, lblWaitMinutes);
        waitTop.getChildren().addAll(clockBadge, waitTexts);

        waitProgress = new ProgressBar(0.35);
        waitProgress.setMaxWidth(Double.MAX_VALUE);
        waitProgress.setPrefHeight(8);
        waitProgress.getStyleClass().add("wait-progress");

        waitCard.getChildren().addAll(waitTop, waitProgress);

        row.getChildren().addAll(heroCard, waitCard);
        return row;
    }

    private VBox creerCarteListeAttente() {
        VBox card = new VBox(10);
        card.getStyleClass().add("white-card");

        // Header : Titre + Recherche + Filtre statut
        HBox topBar = new HBox(10);
        topBar.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("👥  Liste d'attente");
        title.getStyleClass().add("section-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        txtSearch = new TextField();
        txtSearch.setPromptText("Rechercher un patient...");
        txtSearch.getStyleClass().add("search-input");
        txtSearch.setPrefWidth(210);
        txtSearch.textProperty().addListener((o, ov, nv) -> afficherListeFiltree());

        comboFiltreStatut = new ComboBox<>();
        comboFiltreStatut.getItems().addAll("Tous", "En attente", "Appelé", "En consultation", "Planifié", "Clôturé");
        comboFiltreStatut.setValue("Tous");
        comboFiltreStatut.setOnAction(e -> afficherListeFiltree());

        topBar.getChildren().addAll(title, spacer, txtSearch, comboFiltreStatut);

        // En-tête de colonnes
        HBox colHeader = new HBox(10);
        colHeader.setAlignment(Pos.CENTER_LEFT);
        colHeader.getStyleClass().add("table-header-row");
        colHeader.getChildren().addAll(
                colLabel("Position", 62),
                colLabel("N° RDV", 74),
                colLabelGrow("Nom du patient", 150),
                colLabelGrow("Motif", 160),
                colLabel("Heure du RDV", 92),
                colLabel("Statut", 130),
                colLabel("Action", 115)
        );

        rowsContainer = new VBox(6);
        ScrollPane scroll = new ScrollPane(rowsContainer);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        lblTotalFile = new Label("Total : 0 patients dans la file");
        lblTotalFile.getStyleClass().add("queue-subtitle");

        card.getChildren().addAll(topBar, colHeader, scroll, lblTotalFile);
        return card;
    }

    private VBox creerColonneDroite() {
        VBox col = new VBox(14);

        // 1. Carte Navy : X Patients en attente
        HBox navyCard = new HBox(14);
        navyCard.setAlignment(Pos.CENTER_LEFT);
        navyCard.getStyleClass().add("navy-kpi-card");

        Label peopleIcon = new Label("👥");
        peopleIcon.setStyle("-fx-font-size: 28px; -fx-text-fill: white;");
        VBox navyTexts = new VBox(1);
        lblNbEnAttente = new Label("0");
        lblNbEnAttente.getStyleClass().add("navy-kpi-value");
        Label lblWaitSub = new Label("Patients en attente");
        lblWaitSub.getStyleClass().add("navy-kpi-label");
        navyTexts.getChildren().addAll(lblNbEnAttente, lblWaitSub);

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label toothWatermark = new Label("🦷");
        toothWatermark.setStyle("-fx-font-size: 28px; -fx-opacity: 0.45;");
        navyCard.getChildren().addAll(peopleIcon, navyTexts, sp, toothWatermark);

        // 2. Carte Prochain rendez-vous
        VBox nextCard = new VBox(10);
        nextCard.getStyleClass().add("white-card");
        Label lblNextTitle = new Label("📅  Prochain rendez-vous");
        lblNextTitle.getStyleClass().add("section-title");

        HBox nextBody = new HBox(12);
        nextBody.setAlignment(Pos.CENTER_LEFT);
        lblNextTime = new Label("--:--");
        lblNextTime.getStyleClass().add("next-time-pill");
        VBox nextInfo = new VBox(2);
        lblNextPatient = new Label("Aucun");
        lblNextPatient.getStyleClass().add("row-text-bold");
        lblNextMotif = new Label("—");
        lblNextMotif.getStyleClass().add("queue-subtitle");
        nextInfo.getChildren().addAll(lblNextPatient, lblNextMotif);
        HBox.setHgrow(nextInfo, Priority.ALWAYS);
        Label chevron = new Label("›");
        chevron.setStyle("-fx-font-size: 22px; -fx-text-fill: #64748B;");
        nextBody.getChildren().addAll(lblNextTime, nextInfo, chevron);
        nextCard.getChildren().addAll(lblNextTitle, nextBody);

        // 3. Carte Répartition des motifs (Donut Chart JavaFX)
        VBox donutCard = new VBox(10);
        donutCard.getStyleClass().add("white-card");
        VBox.setVgrow(donutCard, Priority.ALWAYS);
        Label lblDonutTitle = new Label("🧩  Répartition des motifs");
        lblDonutTitle.getStyleClass().add("section-title");

        HBox donutBody = new HBox(14);
        donutBody.setAlignment(Pos.CENTER_LEFT);
        donutContainer = new StackPane();
        donutContainer.setMinSize(104, 104);
        donutContainer.setPrefSize(104, 104);
        donutLegend = new VBox(6);
        donutLegend.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(donutLegend, Priority.ALWAYS);
        donutBody.getChildren().addAll(donutContainer, donutLegend);
        donutCard.getChildren().addAll(lblDonutTitle, donutBody);

        col.getChildren().addAll(navyCard, nextCard, donutCard);
        return col;
    }

    private HBox creerBarreActions() {
        HBox bar = new HBox(12);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(4, 0, 0, 0));

        btnAppelerProchain = new Button("📢  Appeler le prochain  ›");
        btnAppelerProchain.getStyleClass().add("btn-call-next");
        btnAppelerProchain.setOnAction(e -> actionAppelerProchain());

        btnSuivant = new Button("⏩  Suivant");
        btnSuivant.getStyleClass().add("btn-pill-secondary");
        btnSuivant.setOnAction(e -> actionSuivant());

        btnPause = new Button("⏸  Mettre en pause");
        btnPause.getStyleClass().add("btn-pill-secondary");
        btnPause.setOnAction(e -> {
            enPause = !enPause;
            btnPause.setText(enPause ? "▶  Reprendre" : "⏸  Mettre en pause");
            afficherToast(enPause ? "Actualisation automatique mise en pause." : "Actualisation automatique reprise.");
        });

        Button btnRefresh = new Button("🔄  Actualiser");
        btnRefresh.getStyleClass().add("btn-pill-secondary");
        btnRefresh.setOnAction(e -> rafraichir());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label slogan = new Label("Un sourire en bonne santé...\nnotre priorité  ♡");
        slogan.getStyleClass().add("slogan-text");
        slogan.setStyle("-fx-text-alignment: right;");

        bar.getChildren().addAll(btnAppelerProchain, btnSuivant, btnPause, btnRefresh, spacer, slogan);
        return bar;
    }

    private void demarrerTimers() {
        clockTimeline = new Timeline(new KeyFrame(Duration.seconds(10), e -> mettreAJourTempsAttente()));
        clockTimeline.setCycleCount(Timeline.INDEFINITE);
        clockTimeline.play();

        autoRefreshTimeline = new Timeline(new KeyFrame(Duration.seconds(12), e -> {
            if (!enPause && isShowing() && session.estValide()) {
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
                Platform.runLater(() -> {
                    allItems = items;
                    mettreAJourSynthese();
                    afficherListeFiltree();
                });
            } catch (Exception ex) {
                Platform.runLater(() -> afficherToast("File d'attente : " + ex.getMessage()));
            }
        });
    }

    private void mettreAJourSynthese() {
        if (!scenePrete) return;

        // 1. Patient actif pour le Hero (EN_CONSULTATION prioritaire, sinon APPELE, sinon EN_ATTENTE)
        FileAttenteItemDTO hero = allItems.stream()
                .filter(i -> "EN_CONSULTATION".equals(i.statut()))
                .findFirst()
                .orElseGet(() -> allItems.stream()
                        .filter(i -> "APPELE".equals(i.statut()))
                        .findFirst()
                        .orElseGet(() -> allItems.stream()
                                .filter(i -> "EN_ATTENTE".equals(i.statut()))
                                .findFirst().orElse(null)));

        if (hero != null) {
            lblHeroAvatar.setText(initiales(hero.patientNomComplet()));
            lblHeroBadge.setText("EN_CONSULTATION".equals(hero.statut())
                    ? "▶  Actuellement en consultation"
                    : ("APPELE".equals(hero.statut()) ? "▶  Patient appelé — " + hero.salleAffichage()
                    : "⏱  Prochain en attente"));
            lblHeroName.setText(hero.patientNomComplet());
            String heure = hero.debut() != null ? hero.debut().format(HEURE_FMT) : "--:--";
            lblHeroMeta.setText(String.format("📅 RDV #%04d   |   ⏱ %s   |   🏥 %s",
                    hero.rdvId(), heure, hero.salleAffichage()));
            lblHeroMotif.setText((hero.motif() == null || hero.motif().isBlank()) ? "Consultation" : hero.motif());
        } else {
            lblHeroAvatar.setText("DS");
            lblHeroBadge.setText("▶  Salle d'attente prête");
            lblHeroName.setText("Aucun patient en cours");
            lblHeroMeta.setText("Aucun rendez-vous actif pour le moment");
            lblHeroMotif.setText("—");
        }

        // 2. Compteur "Patients en attente" (EN_ATTENTE + APPELE + PLANIFIE)
        long nbAttente = allItems.stream()
                .filter(i -> "EN_ATTENTE".equals(i.statut()) || "APPELE".equals(i.statut()) || "PLANIFIE".equals(i.statut()))
                .count();
        lblNbEnAttente.setText(String.valueOf(nbAttente));

        // 3. Prochain rendez-vous
        FileAttenteItemDTO prochain = allItems.stream()
                .filter(i -> "EN_ATTENTE".equals(i.statut()) || "PLANIFIE".equals(i.statut()) || "CONFIRME".equals(i.statut()))
                .findFirst().orElse(null);
        if (prochain != null) {
            lblNextTime.setText(prochain.debut() != null ? prochain.debut().format(HEURE_FMT) : "--:--");
            lblNextPatient.setText(prochain.patientNomComplet());
            lblNextMotif.setText((prochain.motif() == null || prochain.motif().isBlank()) ? "Consultation" : prochain.motif());
        } else {
            lblNextTime.setText("--:--");
            lblNextPatient.setText("Aucun");
            lblNextMotif.setText("File terminée");
        }

        // 4. Temps d'attente moyen + Donut chart des motifs
        mettreAJourTempsAttente();
        mettreAJourDonutMotifs();
    }

    private void mettreAJourTempsAttente() {
        if (!scenePrete || lblWaitMinutes == null) return;
        LocalDateTime now = LocalDateTime.now();
        long totalMin = 0;
        long count = 0;
        for (FileAttenteItemDTO it : allItems) {
            if (("EN_ATTENTE".equals(it.statut()) || "APPELE".equals(it.statut())) && it.arriveeAt() != null) {
                totalMin += Math.max(1, java.time.Duration.between(it.arriveeAt(), now).toMinutes());
                count++;
            }
        }
        long avg = count > 0 ? Math.round(totalMin / (double) count) : 0;
        lblWaitMinutes.setText("≈ " + avg + " min");
        waitProgress.setProgress(count == 0 ? 0.1 : Math.min(1.0, avg / 30.0));
    }

    private void mettreAJourDonutMotifs() {
        donutContainer.getChildren().clear();
        donutLegend.getChildren().clear();

        Map<String, Integer> counts = new LinkedHashMap<>();
        for (FileAttenteItemDTO it : allItems) {
            String m = (it.motif() == null || it.motif().isBlank()) ? "Consultation" : it.motif().trim();
            if (m.length() > 18) m = m.substring(0, 17) + "…";
            counts.merge(m, 1, Integer::sum);
        }

        Group arcs = new Group();
        int total = Math.max(1, allItems.size());
        double startAngle = 90;
        int idx = 0;
        for (var entry : counts.entrySet()) {
            if (idx >= 4) break;
            double sweep = (entry.getValue() * 360.0) / total;
            Arc arc = new Arc(52, 52, 42, 42, startAngle, -sweep);
            arc.setType(ArcType.OPEN);
            arc.setFill(Color.TRANSPARENT);
            arc.setStroke(DONUT_COLORS[idx % DONUT_COLORS.length]);
            arc.setStrokeWidth(13);
            arcs.getChildren().add(arc);
            startAngle -= sweep;

            int pct = (int) Math.round((entry.getValue() * 100.0) / total);
            HBox legRow = new HBox(6);
            legRow.setAlignment(Pos.CENTER_LEFT);
            Circle dot = new Circle(4.5, DONUT_COLORS[idx % DONUT_COLORS.length]);
            Label lblName = new Label(entry.getKey());
            lblName.getStyleClass().add("row-text");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label lblPct = new Label(pct + "%");
            lblPct.getStyleClass().add("row-text-bold");
            legRow.getChildren().addAll(dot, lblName, sp, lblPct);
            donutLegend.getChildren().add(legRow);
            idx++;
        }

        if (counts.isEmpty()) {
            Circle emptyRing = new Circle(52, 52, 42, Color.TRANSPARENT);
            emptyRing.setStroke(Color.web("#E2E8F0"));
            emptyRing.setStrokeWidth(13);
            arcs.getChildren().add(emptyRing);
        }
        Label centerTooth = new Label("🦷");
        centerTooth.setStyle("-fx-font-size: 20px;");
        donutContainer.getChildren().addAll(arcs, centerTooth);
    }

    private void afficherListeFiltree() {
        if (!scenePrete) return;
        String q = txtSearch == null || txtSearch.getText() == null ? "" : txtSearch.getText().trim().toLowerCase(Locale.ROOT);
        String filtre = comboFiltreStatut == null ? "Tous" : comboFiltreStatut.getValue();

        List<FileAttenteItemDTO> filtrees = new ArrayList<>();
        for (FileAttenteItemDTO it : allItems) {
            if (filtre != null && !"Tous".equals(filtre) && !libelleStatut(it.statut()).equalsIgnoreCase(filtre)) {
                continue;
            }
            if (!q.isEmpty()) {
                String haystack = (it.patientNomComplet() + " " + it.motif() + " " + it.rdvId() + " " + it.salleAffichage())
                        .toLowerCase(Locale.ROOT);
                if (!haystack.contains(q)) continue;
            }
            filtrees.add(it);
        }

        rowsContainer.getChildren().clear();
        if (filtrees.isEmpty()) {
            Label empty = new Label("Aucun rendez-vous prévu aujourd'hui dans la salle d'attente.");
            empty.getStyleClass().add("queue-subtitle");
            empty.setPadding(new Insets(24, 0, 0, 12));
            rowsContainer.getChildren().add(empty);
            lblTotalFile.setText("Total : 0 patients dans la file");
            return;
        }

        int pos = 1;
        for (FileAttenteItemDTO item : filtrees) {
            HBox row = creerLigneTableau(item, pos);
            rowsContainer.getChildren().add(row);

            String prev = lastStatutByRdv.put(item.rdvId(), item.statut());
            if (prev == null) {
                animerEntree(row, (pos - 1) * 35);
            } else if (!prev.equals(item.statut())) {
                animerChangementStatut(row);
            }
            if ("APPELE".equals(item.statut())) {
                animerPatientAppele(row);
            }
            pos++;
        }
        lblTotalFile.setText("Total : " + filtrees.size() + " patients dans la file");
        I18nManager.translateFxTree(mainLayout);
    }

    private HBox creerLigneTableau(FileAttenteItemDTO item, int position) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("queue-row");
        if (position == 1 || "APPELE".equals(item.statut()) || "EN_CONSULTATION".equals(item.statut())) {
            row.getStyleClass().add("queue-row-highlight");
        }
        if (Objects.equals(selectedRdvId, item.rdvId())) {
            row.getStyleClass().add("queue-row-selected");
        }
        row.setOnMouseClicked(e -> {
            selectedRdvId = item.rdvId();
            afficherListeFiltree();
        });

        // 1. Position (badge circulaire)
        Label posLbl = new Label(String.valueOf(position));
        posLbl.getStyleClass().add("pos-circle");
        if (position == 1) posLbl.getStyleClass().add("pos-circle-first");
        HBox posWrap = new HBox(posLbl);
        posWrap.setAlignment(Pos.CENTER_LEFT);
        posWrap.setMinWidth(62);
        posWrap.setPrefWidth(62);

        // 2. N° RDV
        Label rdvNum = new Label(String.format("#%04d", item.rdvId()));
        rdvNum.getStyleClass().add("row-text");
        rdvNum.setMinWidth(74);
        rdvNum.setPrefWidth(74);

        // 3. Nom du patient
        Label patName = new Label(item.patientNomComplet());
        patName.getStyleClass().add("row-text-bold");
        patName.setMinWidth(150);
        HBox.setHgrow(patName, Priority.ALWAYS);

        // 4. Motif + Salle
        HBox motifWrap = new HBox(6);
        motifWrap.setAlignment(Pos.CENTER_LEFT);
        motifWrap.setMinWidth(160);
        HBox.setHgrow(motifWrap, Priority.ALWAYS);
        Label motifLbl = new Label("🦷  " + ((item.motif() == null || item.motif().isBlank()) ? "Consultation" : item.motif()));
        motifLbl.getStyleClass().add("row-text");
        Label salleChip = new Label(item.salleAffichage());
        salleChip.getStyleClass().add("room-chip");
        motifWrap.getChildren().addAll(motifLbl, salleChip);

        // 5. Heure du RDV
        Label heureLbl = new Label(item.debut() != null ? item.debut().format(HEURE_FMT) : "--:--");
        heureLbl.getStyleClass().add("row-text-bold");
        heureLbl.setMinWidth(92);
        heureLbl.setPrefWidth(92);

        // 6. Badge statut
        Label statusPill = new Label(badgeStatut(item.statut()));
        statusPill.getStyleClass().addAll("status-pill", "status-" + item.statut());
        HBox statusWrap = new HBox(statusPill);
        statusWrap.setAlignment(Pos.CENTER_LEFT);
        statusWrap.setMinWidth(130);
        statusWrap.setPrefWidth(130);

        // 7. Action contextuelle
        HBox actionWrap = new HBox();
        actionWrap.setAlignment(Pos.CENTER_RIGHT);
        actionWrap.setMinWidth(115);
        actionWrap.setPrefWidth(115);
        boolean estMedecin = session.aLeRole(Role.MEDECIN);

        if ("PLANIFIE".equals(item.statut()) || "CONFIRME".equals(item.statut())) {
            Button b = new Button("Confirmer");
            b.getStyleClass().add("btn-row-action");
            b.setOnAction(e -> executerAction(
                    () -> controller.confirmerPresence(item.rdvId(), comboSalleDefaut.getValue()),
                    "Présence confirmée — " + item.medecinNomComplet() + " notifié."));
            actionWrap.getChildren().add(b);
        } else if ("EN_ATTENTE".equals(item.statut()) && estMedecin) {
            Button b = new Button("Appeler");
            b.getStyleClass().add("btn-row-action");
            b.setOnAction(e -> executerAction(
                    () -> controller.appelerPatient(item.rdvId()),
                    item.patientNomComplet() + " appelé — secrétaires notifiées."));
            actionWrap.getChildren().add(b);
        } else if (("APPELE".equals(item.statut()) || "EN_CONSULTATION".equals(item.statut())) && estMedecin) {
            Button b = new Button("Ouvrir");
            b.getStyleClass().add("btn-row-action");
            b.setOnAction(e -> ouvrirConsultationDepuisFile(item));
            actionWrap.getChildren().add(b);
        } else {
            Label chev = new Label("›");
            chev.setStyle("-fx-font-size: 18px; -fx-text-fill: #94A3B8;");
            actionWrap.getChildren().add(chev);
        }

        row.getChildren().addAll(posWrap, rdvNum, patName, motifWrap, heureLbl, statusWrap, actionWrap);
        return row;
    }

    private void actionAppelerProchain() {
        boolean estMedecin = session.aLeRole(Role.MEDECIN);
        if (estMedecin) {
            FileAttenteItemDTO cible = allItems.stream()
                    .filter(i -> "EN_ATTENTE".equals(i.statut()))
                    .findFirst().orElse(null);
            if (cible == null) {
                afficherToast("Aucun patient en attente à appeler.");
                return;
            }
            executerAction(() -> controller.appelerPatient(cible.rdvId()),
                    cible.patientNomComplet() + " appelé — secrétaires notifiées !");
        } else {
            FileAttenteItemDTO cible = allItems.stream()
                    .filter(i -> "PLANIFIE".equals(i.statut()) || "CONFIRME".equals(i.statut()))
                    .findFirst().orElse(null);
            if (cible == null) {
                afficherToast("Aucun rendez-vous planifié à confirmer.");
                return;
            }
            executerAction(() -> controller.confirmerPresence(cible.rdvId(), comboSalleDefaut.getValue()),
                    cible.patientNomComplet() + " entré en salle d'attente — médecin notifié !");
        }
    }

    private void actionSuivant() {
        FileAttenteItemDTO cible = allItems.stream()
                .filter(i -> Objects.equals(i.rdvId(), selectedRdvId))
                .findFirst()
                .orElseGet(() -> allItems.stream()
                        .filter(i -> "APPELE".equals(i.statut()) || "EN_CONSULTATION".equals(i.statut()))
                        .findFirst().orElse(null));
        if (cible == null) {
            afficherToast("Sélectionnez un patient ou appelez le prochain patient.");
            return;
        }
        if (session.aLeRole(Role.MEDECIN) && ("APPELE".equals(cible.statut()) || "EN_CONSULTATION".equals(cible.statut()))) {
            ouvrirConsultationDepuisFile(cible);
        } else {
            actionAppelerProchain();
        }
    }

    private void executerAction(ActionRdv action, String messageSucces) {
        executor.submit(() -> {
            try {
                action.executer();
                Platform.runLater(() -> {
                    afficherToast(messageSucces);
                    animerChangementStatut(heroCard);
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

    private static Label colLabel(String text, double width) {
        Label l = new Label(text);
        l.getStyleClass().add("table-col-header");
        l.setMinWidth(width);
        l.setPrefWidth(width);
        return l;
    }

    private static Label colLabelGrow(String text, double minWidth) {
        Label l = new Label(text);
        l.getStyleClass().add("table-col-header");
        l.setMinWidth(minWidth);
        HBox.setHgrow(l, Priority.ALWAYS);
        return l;
    }

    private static void animerEntree(Node node, int delayMs) {
        node.setOpacity(0);
        node.setTranslateX(26);
        FadeTransition ft = new FadeTransition(Duration.millis(280), node);
        ft.setFromValue(0);
        ft.setToValue(1);
        TranslateTransition tt = new TranslateTransition(Duration.millis(300), node);
        tt.setFromX(26);
        tt.setToX(0);
        tt.setInterpolator(Interpolator.EASE_OUT);
        ParallelTransition pt = new ParallelTransition(ft, tt);
        pt.setDelay(Duration.millis(Math.min(delayMs, 240)));
        pt.play();
    }

    private static void animerChangementStatut(Node node) {
        if (node == null) return;
        ScaleTransition st = new ScaleTransition(Duration.millis(240), node);
        st.setFromX(0.98);
        st.setFromY(0.98);
        st.setToX(1.015);
        st.setToY(1.015);
        st.setAutoReverse(true);
        st.setCycleCount(2);
        st.play();
    }

    private static void animerPatientAppele(Node node) {
        ScaleTransition pulse = new ScaleTransition(Duration.millis(360), node);
        pulse.setFromX(1.0);
        pulse.setFromY(1.0);
        pulse.setToX(1.012);
        pulse.setToY(1.012);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(4);
        pulse.play();
    }

    private void afficherToast(String message) {
        if (!scenePrete || toastLabel == null) return;
        toastLabel.setText(message);
        toastLabel.setManaged(true);
        toastLabel.setVisible(true);
        toastLabel.setOpacity(0);
        toastLabel.setTranslateY(-14);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(240), toastLabel);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        TranslateTransition slideIn = new TranslateTransition(Duration.millis(250), toastLabel);
        slideIn.setFromY(-14);
        slideIn.setToY(0);

        ParallelTransition in = new ParallelTransition(fadeIn, slideIn);
        in.setOnFinished(e -> {
            PauseTransition pause = new PauseTransition(Duration.seconds(3.2));
            pause.setOnFinished(ev -> {
                FadeTransition fadeOut = new FadeTransition(Duration.millis(260), toastLabel);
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

    private void appliquerThemeEtLangueFx() {
        Platform.runLater(() -> {
            if (!scenePrete || mainLayout == null) return;
            var u = session.getUtilisateur();
            String login = u != null ? u.getLogin() : null;
            boolean sombre = UserAppearancePrefs.getThemeMode(login) == UserAppearancePrefs.ThemeMode.SOMBRE;
            mainLayout.getStyleClass().remove("dark-theme");
            if (sombre) {
                mainLayout.getStyleClass().add("dark-theme");
            }
            I18nManager.translateFxTree(mainLayout);
        });
    }

    private static String initiales(String nom) {
        if (nom == null || nom.isBlank()) return "PT";
        String[] parts = nom.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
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

    private static String badgeStatut(String statut) {
        return switch (statut) {
            case "PLANIFIE", "CONFIRME" -> "📅  Planifié";
            case "EN_ATTENTE" -> "⏱  En attente";
            case "APPELE" -> "▶  Appelé";
            case "EN_CONSULTATION" -> "●  En cours";
            case "CLOTURE", "TERMINE" -> "✓  Clôturé";
            default -> statut;
        };
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        UserAppearancePrefs.removeListener(themeListener);
        I18nManager.removeListener(themeListener);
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
