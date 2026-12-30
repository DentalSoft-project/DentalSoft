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
import javafx.scene.shape.SVGPath;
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
 * - Icônes vectorielles SVGPath (zéro carré emoji manquant sous Windows)
 * - Bandeau « Actuellement en consultation » + carte « Temps d'attente ≈ X min »
 * - Tableau animé « Liste d'attente » (Position, N° RDV, Patient, Motif, Salle, Heure, Statut)
 * - Colonne droite : carte Navy « Patients en attente », « Prochain rendez-vous », Donut « Répartition des motifs »
 * - Barre inférieure : « Appeler le prochain › », « Suivant », « Mettre en pause », « Actualiser »
 */
public class FileAttentePanel extends JPanel {

    private static final DateTimeFormatter HEURE_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final Color[] DONUT_COLORS = {
            Color.web("#0F3559"), Color.web("#14B8A6"), Color.web("#60A5FA"), Color.web("#CBD5E1")
    };

    // Chemins vectoriels SVGPath (rendu net sur Windows sans dépendre des polices emoji)
    private static final String SVG_TOOTH =
            "M7,2 C4.2,2 2,4.3 2,7.2 C2,10.2 3.3,12.2 4.1,15.5 C4.8,18.4 5.5,21.5 7.3,21.5 "
            + "C8.7,21.5 9.2,19.4 10,17.2 C10.4,16 11.6,16 12,17.2 C12.8,19.4 13.3,21.5 14.7,21.5 "
            + "C16.5,21.5 17.2,18.4 17.9,15.5 C18.7,12.2 20,10.2 20,7.2 C20,4.3 17.8,2 15,2 "
            + "C13.4,2 12.2,2.7 11,3.5 C9.8,2.7 8.6,2 7,2 Z";
    private static final String SVG_PEOPLE =
            "M16,11 C17.66,11 19,9.66 19,8 C19,6.34 17.66,5 16,5 C14.34,5 13,6.34 13,8 C13,9.66 14.34,11 16,11 Z "
            + "M8,11 C9.66,11 11,9.66 11,8 C11,6.34 9.66,5 8,5 C6.34,5 5,6.34 5,8 C5,9.66 6.34,11 8,11 Z "
            + "M8,13 C5.67,13 1,14.17 1,16.5 L1,19 L15,19 L15,16.5 C15,14.17 10.33,13 8,13 Z "
            + "M16,13 C15.71,13 15.38,13.02 15.03,13.05 C16.19,13.89 17,15.02 17,16.5 L17,19 L23,19 L23,16.5 C23,14.17 18.33,13 16,13 Z";
    private static final String SVG_CALENDAR =
            "M19,4 H18 V2 H16 V4 H8 V2 H6 V4 H5 C3.9,4 3,4.9 3,6 V20 C3,21.1 3.9,22 5,22 H19 C20.1,22 21,21.1 21,20 V6 C21,4.9 20.1,4 19,4 Z "
            + "M19,20 H5 V9 H19 V20 Z";
    private static final String SVG_CLOCK =
            "M12,2 C6.5,2 2,6.5 2,12 C2,17.5 6.5,22 12,22 C17.5,22 22,17.5 22,12 C22,6.5 17.5,2 12,2 Z "
            + "M12,20 C7.6,20 4,16.4 4,12 C4,7.6 7.6,4 12,4 C16.4,4 20,7.6 20,12 C20,16.4 16.4,20 12,20 Z "
            + "M12.5,7 H11 V13 L16.2,16.2 L17,14.9 L12.5,12.2 V7 Z";
    private static final String SVG_MEGAPHONE =
            "M18,3 V19 L9,15 H5 C3.9,15 3,14.1 3,13 V9 C3,7.9 3.9,7 5,7 H9 L18,3 Z "
            + "M20,8.5 C21.2,9.3 22,10.6 22,12 C22,13.4 21.2,14.7 20,15.5 V8.5 Z";
    private static final String SVG_PIE =
            "M11,2 V22 C5.9,21.5 2,17.2 2,12 C2,6.8 5.9,2.5 11,2 Z "
            + "M13,2.05 V11 H21.95 C21.48,6.25 17.75,2.52 13,2.05 Z "
            + "M13,13 V21.95 C17.75,21.48 21.48,17.75 21.95,13 H13 Z";

    private final FileAttenteController controller;
    private final SessionManager session;
    private final java.util.function.Consumer<FileAttenteItemDTO> onEncaisser;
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
        this(controller, session, null);
    }

    public FileAttentePanel(
            FileAttenteController controller,
            SessionManager session,
            java.util.function.Consumer<FileAttenteItemDTO> onEncaisser) {
        this.controller = Objects.requireNonNull(controller, "controller");
        this.session = Objects.requireNonNull(session, "session");
        this.onEncaisser = onEncaisser;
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
        mainLayout.setPadding(new Insets(12, 18, 12, 18));
        mainLayout.setMinWidth(900);
        mainLayout.setMinHeight(560);
        mainLayout.getStyleClass().add("queue-root");

        // --- TOP : En-tête + Ligne Hero & Temps d'attente ---
        VBox topSection = new VBox(10);
        topSection.getChildren().addAll(creerEnTete(), creerLigneHero());
        mainLayout.setTop(topSection);

        // --- CENTER : Liste d'attente (gauche) + KPIs droite ---
        HBox centerSplit = new HBox(12);
        centerSplit.setPadding(new Insets(10, 0, 8, 0));

        VBox leftCard = creerCarteListeAttente();
        VBox rightColumn = creerColonneDroite();
        HBox.setHgrow(leftCard, Priority.ALWAYS);
        leftCard.setMinWidth(0);
        rightColumn.setPrefWidth(250);
        rightColumn.setMinWidth(235);
        rightColumn.setMaxWidth(268);

        centerSplit.getChildren().addAll(leftCard, rightColumn);
        mainLayout.setCenter(centerSplit);

        // --- BOTTOM : Barre d'actions pilules + slogan ---
        mainLayout.setBottom(creerBarreActions());

        // --- ScrollPane adaptatif aligné TOP_LEFT (jamais coupé sous la sidebar ni à droite) ---
        ScrollPane outerScroll = new ScrollPane(mainLayout);
        outerScroll.setFitToWidth(true);
        outerScroll.setFitToHeight(true);
        outerScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        outerScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        outerScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-padding: 0;");

        // --- Toast superposé ---
        toastLabel = skipI18n(new Label());
        toastLabel.getStyleClass().add("toast-banner");
        toastLabel.setVisible(false);
        toastLabel.setManaged(false);

        rootStack = new StackPane(outerScroll, toastLabel);
        StackPane.setAlignment(outerScroll, Pos.TOP_LEFT);
        StackPane.setAlignment(toastLabel, Pos.TOP_RIGHT);
        StackPane.setMargin(toastLabel, new Insets(14, 22, 0, 0));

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

        VBox titles = new VBox(1);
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
        HBox row = new HBox(14);

        // Carte gauche : Actuellement en consultation / appelé
        heroCard = new HBox(16);
        heroCard.setAlignment(Pos.CENTER_LEFT);
        heroCard.getStyleClass().add("hero-card");
        HBox.setHgrow(heroCard, Priority.ALWAYS);

        StackPane avatarWrap = new StackPane();
        Circle avatarCircle = new Circle(30, Color.web("#1F4E79"));
        avatarCircle.setStroke(Color.web("#14B8A6"));
        avatarCircle.setStrokeWidth(2.8);
        lblHeroAvatar = skipI18n(new Label("--"));
        lblHeroAvatar.setStyle("-fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: bold;");
        Label checkDot = skipI18n(new Label("✓"));
        checkDot.setStyle("-fx-background-color: #10B981; -fx-text-fill: white; -fx-font-size: 10px; "
                + "-fx-font-weight: bold; -fx-background-radius: 999; -fx-min-width: 19; -fx-min-height: 19; -fx-alignment: center;");
        StackPane.setAlignment(checkDot, Pos.BOTTOM_RIGHT);
        avatarWrap.getChildren().addAll(avatarCircle, lblHeroAvatar, checkDot);

        VBox heroInfo = new VBox(4);
        lblHeroBadge = skipI18n(new Label("▶  Actuellement en consultation"));
        lblHeroBadge.getStyleClass().add("hero-badge");
        lblHeroName = skipI18n(new Label("Chargement..."));
        lblHeroName.getStyleClass().add("hero-patient-name");
        lblHeroMeta = skipI18n(new Label("RDV —  |  --:--  |  Salle 1"));
        lblHeroMeta.getStyleClass().add("hero-meta");
        heroInfo.getChildren().addAll(lblHeroBadge, lblHeroName, lblHeroMeta);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Region sep = new Region();
        sep.setPrefWidth(1);
        sep.setMaxHeight(52);
        sep.setStyle("-fx-background-color: #D5E4F0;");

        StackPane toothCircle = new StackPane();
        Circle bgTooth = new Circle(25, Color.web("#E0F7FA"));
        bgTooth.setStroke(Color.web("#38BDF8"));
        bgTooth.setStrokeWidth(1.5);
        toothCircle.getChildren().addAll(bgTooth, svgIcon(SVG_TOOTH, 1.15, "#0284C7"));

        VBox motifBox = new VBox(2);
        Label lblMotifTitle = new Label("Motif");
        lblMotifTitle.getStyleClass().add("hero-motif-label");
        lblHeroMotif = skipI18n(new Label("—"));
        lblHeroMotif.getStyleClass().add("hero-motif-value");
        motifBox.getChildren().addAll(lblMotifTitle, lblHeroMotif);

        heroCard.getChildren().addAll(avatarWrap, heroInfo, spacer, sep, toothCircle, motifBox);

        // Carte droite : Temps d'attente ≈ X min
        VBox waitCard = new VBox(8);
        waitCard.getStyleClass().add("wait-card");
        waitCard.setPrefWidth(250);
        waitCard.setMinWidth(235);
        waitCard.setMaxWidth(268);
        waitCard.setAlignment(Pos.CENTER_LEFT);

        HBox waitTop = new HBox(12);
        waitTop.setAlignment(Pos.CENTER_LEFT);
        StackPane clockBadge = new StackPane();
        Circle clockBg = new Circle(22, Color.web("#D5F3F6"));
        clockBadge.getChildren().addAll(clockBg, svgIcon(SVG_CLOCK, 1.0, "#0F4C81"));

        VBox waitTexts = new VBox(1);
        Label lblWaitTitle = new Label("Temps d'attente");
        lblWaitTitle.getStyleClass().add("hero-motif-label");
        lblWaitMinutes = skipI18n(new Label("≈ 0 min"));
        lblWaitMinutes.getStyleClass().add("wait-big-value");
        waitTexts.getChildren().addAll(lblWaitTitle, lblWaitMinutes);
        waitTop.getChildren().addAll(clockBadge, waitTexts);

        waitProgress = new ProgressBar(0.35);
        waitProgress.setMaxWidth(Double.MAX_VALUE);
        waitProgress.setPrefHeight(7);
        waitProgress.getStyleClass().add("wait-progress");

        waitCard.getChildren().addAll(waitTop, waitProgress);

        row.getChildren().addAll(heroCard, waitCard);
        return row;
    }

    private VBox creerCarteListeAttente() {
        VBox card = new VBox(8);
        card.getStyleClass().add("white-card");

        // Header : Titre + Recherche + Filtre statut
        HBox topBar = new HBox(10);
        topBar.setAlignment(Pos.CENTER_LEFT);
        HBox titleBox = new HBox(8, svgIcon(SVG_PEOPLE, 0.9, "#0F3559"), new Label("Liste d'attente"));
        titleBox.setAlignment(Pos.CENTER_LEFT);
        titleBox.getChildren().get(1).getStyleClass().add("section-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        txtSearch = new TextField();
        txtSearch.setPromptText("Rechercher un patient...");
        txtSearch.getStyleClass().add("search-input");
        txtSearch.setPrefWidth(155);
        txtSearch.textProperty().addListener((o, ov, nv) -> afficherListeFiltree());

        comboFiltreStatut = new ComboBox<>();
        comboFiltreStatut.getItems().addAll("Tous", "En attente", "Appelé", "En consultation", "Attente paiement", "Planifié", "Clôturé");
        comboFiltreStatut.setValue("Tous");
        comboFiltreStatut.setOnAction(e -> afficherListeFiltree());

        topBar.getChildren().addAll(titleBox, spacer, txtSearch, comboFiltreStatut);

        // En-tête de colonnes (largeurs compactes pour tenir sans couper)
        HBox colHeader = new HBox(6);
        colHeader.setAlignment(Pos.CENTER_LEFT);
        colHeader.getStyleClass().add("table-header-row");
        colHeader.getChildren().addAll(
                colLabel("Pos.", 42),
                colLabel("N° RDV", 54),
                colLabelGrow("Nom du patient", 105),
                colLabelGrow("Motif & Salle", 130),
                colLabel("Heure", 50),
                colLabel("Statut", 98),
                colLabel("Action", 88)
        );

        rowsContainer = new VBox(5);
        rowsContainer.setPadding(new Insets(2, 2, 4, 2));
        ScrollPane scroll = new ScrollPane(rowsContainer);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        lblTotalFile = skipI18n(new Label("Total : 0 patients dans la file"));
        lblTotalFile.getStyleClass().add("queue-subtitle");

        card.getChildren().addAll(topBar, colHeader, scroll, lblTotalFile);
        return card;
    }

    private VBox creerColonneDroite() {
        VBox col = new VBox(12);

        // 1. Carte Navy : X Patients en attente
        HBox navyCard = new HBox(14);
        navyCard.setAlignment(Pos.CENTER_LEFT);
        navyCard.getStyleClass().add("navy-kpi-card");

        VBox navyTexts = new VBox(1);
        lblNbEnAttente = skipI18n(new Label("0"));
        lblNbEnAttente.getStyleClass().add("navy-kpi-value");
        Label lblWaitSub = new Label("Patients en attente");
        lblWaitSub.getStyleClass().add("navy-kpi-label");
        navyTexts.getChildren().addAll(lblNbEnAttente, lblWaitSub);

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Node toothWatermark = svgIcon(SVG_TOOTH, 1.35, "#7DD3FC");
        toothWatermark.setOpacity(0.45);
        navyCard.getChildren().addAll(svgIcon(SVG_PEOPLE, 1.25, "#FFFFFF"), navyTexts, sp, toothWatermark);

        // 2. Carte Prochain rendez-vous
        VBox nextCard = new VBox(8);
        nextCard.getStyleClass().add("white-card");
        HBox nextHeader = new HBox(8, svgIcon(SVG_CALENDAR, 0.8, "#0F3559"), new Label("Prochain rendez-vous"));
        nextHeader.setAlignment(Pos.CENTER_LEFT);
        nextHeader.getChildren().get(1).getStyleClass().add("section-title");

        HBox nextBody = new HBox(10);
        nextBody.setAlignment(Pos.CENTER_LEFT);
        lblNextTime = skipI18n(new Label("--:--"));
        lblNextTime.getStyleClass().add("next-time-pill");
        lblNextTime.setMinWidth(Region.USE_PREF_SIZE);
        VBox nextInfo = new VBox(2);
        lblNextPatient = skipI18n(new Label("Aucun"));
        lblNextPatient.getStyleClass().add("row-text-bold");
        lblNextMotif = skipI18n(new Label("—"));
        lblNextMotif.getStyleClass().add("queue-subtitle");
        nextInfo.getChildren().addAll(lblNextPatient, lblNextMotif);
        HBox.setHgrow(nextInfo, Priority.ALWAYS);
        Label chevron = skipI18n(new Label("›"));
        chevron.setStyle("-fx-font-size: 20px; -fx-text-fill: #64748B;");
        nextBody.getChildren().addAll(lblNextTime, nextInfo, chevron);
        nextCard.getChildren().addAll(nextHeader, nextBody);

        // 3. Carte Répartition des motifs (Donut Chart JavaFX)
        VBox donutCard = new VBox(8);
        donutCard.getStyleClass().add("white-card");
        VBox.setVgrow(donutCard, Priority.ALWAYS);
        HBox donutHeader = new HBox(8, svgIcon(SVG_PIE, 0.8, "#0F3559"), new Label("Répartition des motifs"));
        donutHeader.setAlignment(Pos.CENTER_LEFT);
        donutHeader.getChildren().get(1).getStyleClass().add("section-title");

        HBox donutBody = new HBox(12);
        donutBody.setAlignment(Pos.CENTER_LEFT);
        donutContainer = new StackPane();
        donutContainer.setMinSize(96, 96);
        donutContainer.setPrefSize(96, 96);
        donutLegend = new VBox(6);
        donutLegend.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(donutLegend, Priority.ALWAYS);
        donutBody.getChildren().addAll(donutContainer, donutLegend);
        donutCard.getChildren().addAll(donutHeader, donutBody);

        col.getChildren().addAll(navyCard, nextCard, donutCard);
        return col;
    }

    private HBox creerBarreActions() {
        HBox bar = new HBox(10);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(2, 0, 0, 0));

        btnAppelerProchain = new Button("Appeler le prochain  ›", svgIcon(SVG_MEGAPHONE, 0.8, "#FFFFFF"));
        btnAppelerProchain.setGraphicTextGap(8);
        btnAppelerProchain.getStyleClass().add("btn-call-next");
        btnAppelerProchain.setOnAction(e -> actionAppelerProchain());

        btnSuivant = new Button("»  Suivant");
        btnSuivant.getStyleClass().add("btn-pill-secondary");
        btnSuivant.setOnAction(e -> actionSuivant());

        btnPause = new Button("||  Mettre en pause");
        btnPause.getStyleClass().add("btn-pill-secondary");
        btnPause.setOnAction(e -> {
            enPause = !enPause;
            btnPause.setText(enPause ? "▶  Reprendre" : "||  Mettre en pause");
            afficherToast(enPause ? "Actualisation automatique mise en pause." : "Actualisation automatique reprise.");
        });

        Button btnRefresh = new Button("↻  Actualiser");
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
                    : "●  Prochain en attente"));
            lblHeroName.setText(hero.patientNomComplet());
            String heure = hero.debut() != null ? hero.debut().format(HEURE_FMT) : "--:--";
            lblHeroMeta.setText(String.format("RDV #%04d   |   %s   |   %s",
                    hero.rdvId(), heure, hero.salleAffichage()));
            lblHeroMotif.setText((hero.motif() == null || hero.motif().isBlank()) ? "Consultation" : hero.motif());
        } else {
            lblHeroAvatar.setText("DS");
            lblHeroBadge.setText("▶  Salle d'attente prête");
            lblHeroName.setText("Aucun patient en cours");
            lblHeroMeta.setText("Aucun rendez-vous actif pour le moment");
            lblHeroMotif.setText("—");
        }

        // 2. Compteur "Patients en attente" (EN_ATTENTE + APPELE + PLANIFIE + CONFIRME)
        long nbAttente = allItems.stream()
                .filter(i -> "EN_ATTENTE".equals(i.statut()) || "APPELE".equals(i.statut())
                        || "PLANIFIE".equals(i.statut()) || "CONFIRME".equals(i.statut()))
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
        waitProgress.setProgress(count == 0 ? 0.12 : Math.min(1.0, avg / 30.0));
    }

    private void mettreAJourDonutMotifs() {
        donutContainer.getChildren().clear();
        donutLegend.getChildren().clear();

        Map<String, Integer> counts = new LinkedHashMap<>();
        for (FileAttenteItemDTO it : allItems) {
            String m = (it.motif() == null || it.motif().isBlank()) ? "Consultation" : it.motif().trim();
            if (m.length() > 14) m = m.substring(0, 13) + "…";
            counts.merge(m, 1, Integer::sum);
        }

        Group arcs = new Group();
        int total = Math.max(1, allItems.size());
        double startAngle = 90;
        int idx = 0;
        for (var entry : counts.entrySet()) {
            if (idx >= 4) break;
            double sweep = (entry.getValue() * 360.0) / total;
            Arc arc = new Arc(48, 48, 38, 38, startAngle, -sweep);
            arc.setType(ArcType.OPEN);
            arc.setFill(Color.TRANSPARENT);
            arc.setStroke(DONUT_COLORS[idx % DONUT_COLORS.length]);
            arc.setStrokeWidth(12);
            arcs.getChildren().add(arc);
            startAngle -= sweep;

            int pct = (int) Math.round((entry.getValue() * 100.0) / total);
            HBox legRow = new HBox(6);
            legRow.setAlignment(Pos.CENTER_LEFT);
            Circle dot = new Circle(4.5, DONUT_COLORS[idx % DONUT_COLORS.length]);
            Label lblName = skipI18n(new Label(entry.getKey()));
            lblName.getStyleClass().add("row-text");
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label lblPct = skipI18n(new Label(pct + "%"));
            lblPct.getStyleClass().add("row-text-bold");
            lblPct.setMinWidth(Region.USE_PREF_SIZE);
            legRow.getChildren().addAll(dot, lblName, sp, lblPct);
            donutLegend.getChildren().add(legRow);
            idx++;
        }

        if (counts.isEmpty()) {
            Circle emptyRing = new Circle(48, 48, 38, Color.TRANSPARENT);
            emptyRing.setStroke(Color.web("#E2E8F0"));
            emptyRing.setStrokeWidth(12);
            arcs.getChildren().add(emptyRing);
        }
        donutContainer.getChildren().addAll(arcs, svgIcon(SVG_TOOTH, 0.95, "#0F3559"));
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
        HBox row = new HBox(6);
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
        Label posLbl = skipI18n(new Label(String.valueOf(position)));
        posLbl.getStyleClass().add("pos-circle");
        if (position == 1) posLbl.getStyleClass().add("pos-circle-first");
        HBox posWrap = new HBox(posLbl);
        posWrap.setAlignment(Pos.CENTER_LEFT);
        posWrap.setMinWidth(42);
        posWrap.setPrefWidth(42);

        // 2. N° RDV
        Label rdvNum = skipI18n(new Label(String.format("#%04d", item.rdvId())));
        rdvNum.getStyleClass().add("row-text");
        rdvNum.setMinWidth(54);
        rdvNum.setPrefWidth(54);

        // 3. Nom du patient
        Label patName = skipI18n(new Label(item.patientNomComplet()));
        patName.getStyleClass().add("row-text-bold");
        patName.setMinWidth(105);
        HBox.setHgrow(patName, Priority.ALWAYS);

        // 4. Motif + Salle (sans troncature du badge Salle)
        HBox motifWrap = new HBox(6);
        motifWrap.setAlignment(Pos.CENTER_LEFT);
        motifWrap.setMinWidth(130);
        HBox.setHgrow(motifWrap, Priority.ALWAYS);
        Label motifLbl = skipI18n(new Label((item.motif() == null || item.motif().isBlank()) ? "Consultation" : item.motif()));
        motifLbl.getStyleClass().add("row-text");
        Label salleChip = skipI18n(new Label(item.salleAffichage()));
        salleChip.getStyleClass().add("room-chip");
        salleChip.setMinWidth(Region.USE_PREF_SIZE);
        motifWrap.getChildren().addAll(svgIcon(SVG_TOOTH, 0.68, "#0EA5E9"), motifLbl, salleChip);

        // 5. Heure du RDV
        Label heureLbl = skipI18n(new Label(item.debut() != null ? item.debut().format(HEURE_FMT) : "--:--"));
        heureLbl.getStyleClass().add("row-text-bold");
        heureLbl.setMinWidth(50);
        heureLbl.setPrefWidth(50);

        // 6. Badge statut
        Label statusPill = new Label(badgeStatut(item.statut()));
        statusPill.getStyleClass().addAll("status-pill", "status-" + item.statut());
        statusPill.setMinWidth(Region.USE_PREF_SIZE);
        HBox statusWrap = new HBox(statusPill);
        statusWrap.setAlignment(Pos.CENTER_LEFT);
        statusWrap.setMinWidth(98);
        statusWrap.setPrefWidth(98);

        // 7. Action contextuelle
        HBox actionWrap = new HBox();
        actionWrap.setAlignment(Pos.CENTER_RIGHT);
        actionWrap.setMinWidth(88);
        actionWrap.setPrefWidth(88);
        boolean estMedecin = session.aLeRole(Role.MEDECIN);

        if ("PLANIFIE".equals(item.statut()) || "CONFIRME".equals(item.statut())) {
            Button b = new Button("Confirmer");
            b.getStyleClass().add("btn-row-action");
            b.setOnMouseClicked(javafx.event.Event::consume);
            b.setOnAction(e -> {
                e.consume();
                executerAction(
                        () -> controller.confirmerPresence(item.rdvId(), comboSalleDefaut.getValue()),
                        "Présence confirmée — " + item.medecinNomComplet() + " notifié.");
            });
            actionWrap.getChildren().add(b);
        } else if ("EN_ATTENTE".equals(item.statut()) && estMedecin) {
            Button b = new Button("Appeler");
            b.getStyleClass().add("btn-row-action");
            b.setOnMouseClicked(javafx.event.Event::consume);
            b.setOnAction(e -> {
                e.consume();
                executerAction(
                        () -> controller.appelerPatient(item.rdvId()),
                        item.patientNomComplet() + " appelé — secrétaires notifiées.");
            });
            actionWrap.getChildren().add(b);
        } else if (("APPELE".equals(item.statut()) || "EN_CONSULTATION".equals(item.statut())) && estMedecin) {
            Button b = new Button("Ouvrir");
            b.getStyleClass().add("btn-row-action");
            b.setOnMouseClicked(javafx.event.Event::consume);
            b.setOnAction(e -> {
                e.consume();
                ouvrirConsultationDepuisFile(item);
            });
            actionWrap.getChildren().add(b);
        } else if ("ATTENTE_PAIEMENT".equals(item.statut()) && !estMedecin) {
            Button b = new Button("Encaisser");
            b.getStyleClass().add("btn-row-action");
            b.setOnMouseClicked(javafx.event.Event::consume);
            b.setOnAction(e -> {
                e.consume();
                if (onEncaisser != null) {
                    SwingUtilities.invokeLater(() -> onEncaisser.accept(item));
                } else {
                    executerAction(
                            () -> controller.cloturerPassage(item.rdvId()),
                            "Passage de " + item.patientNomComplet() + " clôturé.");
                }
            });
            actionWrap.getChildren().add(b);
        } else {
            Label chev = skipI18n(new Label("›"));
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
            if (cible != null) {
                executerAction(() -> controller.appelerPatient(cible.rdvId()),
                        cible.patientNomComplet() + " appelé — secrétaires notifiées !");
                return;
            }
            FileAttenteItemDTO planifie = allItems.stream()
                    .filter(i -> "PLANIFIE".equals(i.statut()) || "CONFIRME".equals(i.statut()))
                    .findFirst().orElse(null);
            if (planifie != null) {
                executerAction(() -> controller.confirmerPresence(planifie.rdvId(), comboSalleDefaut.getValue()),
                        planifie.patientNomComplet() + " entré en salle d'attente — cliquez de nouveau pour appeler.");
                return;
            }
            afficherToast("Aucun patient en attente à appeler.");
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
            actionAppelerProchain();
            return;
        }
        boolean estMedecin = session.aLeRole(Role.MEDECIN);
        if ("PLANIFIE".equals(cible.statut()) || "CONFIRME".equals(cible.statut())) {
            executerAction(() -> controller.confirmerPresence(cible.rdvId(), comboSalleDefaut.getValue()),
                    "Présence confirmée — " + cible.medecinNomComplet() + " notifié.");
        } else if (estMedecin && "EN_ATTENTE".equals(cible.statut())) {
            executerAction(() -> controller.appelerPatient(cible.rdvId()),
                    cible.patientNomComplet() + " appelé — secrétaires notifiées.");
        } else if (estMedecin && ("APPELE".equals(cible.statut()) || "EN_CONSULTATION".equals(cible.statut()))) {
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
                        frame.setSize(ma.dentalsoft.ui.theme.UiTheme.fitToScreen(1080, 760));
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

    private static Node svgIcon(String pathData, double scale, String hexColor) {
        SVGPath svg = new SVGPath();
        svg.setContent(pathData);
        svg.setFill(Color.web(hexColor));
        svg.setScaleX(scale);
        svg.setScaleY(scale);
        Group g = new Group(svg);
        StackPane wrap = new StackPane(g);
        wrap.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        wrap.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        return wrap;
    }

    private static <T extends Node> T skipI18n(T node) {
        node.getProperties().put("dentalsoft.i18n.skip", Boolean.TRUE);
        return node;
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
            case "ATTENTE_PAIEMENT" -> "Attente paiement";
            case "CLOTURE", "TERMINE" -> "Clôturé";
            default -> statut;
        };
    }

    private static String badgeStatut(String statut) {
        return switch (statut) {
            case "PLANIFIE", "CONFIRME" -> "●  Planifié";
            case "EN_ATTENTE" -> "●  En attente";
            case "APPELE" -> "▶  Appelé";
            case "EN_CONSULTATION" -> "●  En cours";
            case "ATTENTE_PAIEMENT" -> "●  Paiement";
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
