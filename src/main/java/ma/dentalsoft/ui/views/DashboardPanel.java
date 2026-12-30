package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.NotificationDTO;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.controllers.DashboardController;
import ma.dentalsoft.ui.controllers.NotificationController;
import ma.dentalsoft.ui.controllers.StatistiqueController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.CircleIcon;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.DonutChartPanel;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.DonutSlice;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.DotIcon;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.IconKind;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.KpiCard;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.LineChartPanel;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.Series;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.WeeklyMiniCalendarPanel;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.ActiviteItem;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.AdminDashboardData;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.MedecinDashboardData;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.PatientRecentItem;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.RdvItem;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.SecretaireDashboardData;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Tableau de bord adaptatif aligné sur les 3 maquettes DentalSoft :
 * - Administrateur (Statistiques générales, Activité récente, Répartition par rôle, Gestion du système, Actions rapides)
 * - Médecin (Activité du mois, Prochains RDV, Mes patients récents, Répartition des consultations)
 * - Secrétaire (Calendrier hebdomadaire, Prochains RDV, Actions rapides, Derniers patients)
 */
public class DashboardPanel extends JPanel {

    private final SessionManager session;
    private final NotificationController notificationController;
    private final Consumer<String> navigationCallback;
    private final DashboardController dashboardController = new DashboardController();

    private JButton btnRafraichir;
    private JButton btnNotifs;
    private List<NotificationDTO> notifications = List.of();

    // Admin widgets
    private KpiCard admKpiPatients;
    private KpiCard admKpiRdv;
    private KpiCard admKpiMedecins;
    private KpiCard admKpiConsults;
    private JComboBox<String> admPeriodeCombo;
    private javax.swing.table.DefaultTableModel admCabinetsModel;
    private LineChartPanel admStatsChart;
    private JPanel admActiviteList;
    private DonutChartPanel admRolesDonut;
    private JLabel admDbBadge;
    private JLabel admBackupBadge;

    // Médecin widgets
    private KpiCard medKpiPatients;
    private KpiCard medKpiActes;
    private KpiCard medKpiConsults;
    private KpiCard medKpiRdv;
    private KpiCard medKpiOrdonnances;
    private LineChartPanel medActiviteChart;
    private JPanel medProchainsRdvList;
    private JPanel medPatientsRecentsList;
    private DonutChartPanel medConsultDonut;

    // Secrétaire widgets
    private KpiCard secKpiRdv;
    private KpiCard secKpiPatients;
    private KpiCard secKpiConsults;
    private KpiCard secKpiOrdonnances;
    private KpiCard secKpiHeures;
    private WeeklyMiniCalendarPanel secMiniCal;
    private JPanel secProchainsRdvList;
    private JPanel secDerniersPatientsList;

    public DashboardPanel(
            SessionManager session,
            StatistiqueController statistiqueController,
            NotificationController notificationController,
            Consumer<String> navigationCallback) {
        this.session = Objects.requireNonNull(session, "session");
        this.notificationController = notificationController;
        this.navigationCallback = navigationCallback;

        setLayout(new BorderLayout());
        setBackground(UiColors.BACKGROUND);

        JPanel body = new ScrollableDashboardBody(new BorderLayout(0, 16));
        body.setBackground(UiColors.BACKGROUND);
        body.setBorder(BorderFactory.createEmptyBorder(18, 22, 22, 22));

        body.add(creerEntete(), BorderLayout.NORTH);
        if (session.aLeRole(Role.ADMIN)) {
            body.add(construireVueAdmin(), BorderLayout.CENTER);
        } else if (session.aLeRole(Role.MEDECIN)) {
            body.add(construireVueMedecin(), BorderLayout.CENTER);
        } else {
            body.add(construireVueSecretaire(), BorderLayout.CENTER);
        }

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiColors.BACKGROUND);
        scroll.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        chargerDonnees();
    }

    /** Panneau Scrollable qui suit exactement la largeur du viewport (aucun scroll horizontal inutile). */
    private static final class ScrollableDashboardBody extends JPanel implements javax.swing.Scrollable {
        private ScrollableDashboardBody(java.awt.LayoutManager layout) {
            super(layout);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private JPanel creerEntete() {
        Utilisateur u = session.getUtilisateur();
        String salut;
        String sousTitre;
        if (session.aLeRole(Role.ADMIN)) {
            salut = "Bonjour Administrateur !";
            sousTitre = "Voici un aperçu global de tous vos cabinets dentaires";
        } else if (session.aLeRole(Role.MEDECIN)) {
            String nom = u == null ? "Médecin" : (u instanceof Medecin ? u.getNomComplet() : u.getPrenom());
            salut = "Bonjour Dr. " + nom + " !";
            sousTitre = "Voici un aperçu de votre activité aujourd'hui";
        } else {
            String prenom = u == null ? "Secrétaire" : u.getPrenom();
            salut = "Bonjour " + prenom + " !";
            sousTitre = "Voici un aperçu de votre activité aujourd'hui";
        }

        JLabel lblTitre = new JLabel(salut);
        lblTitre.setFont(new Font(UiTypography.pageTitle().getFamily(), Font.BOLD, 22));
        lblTitre.setForeground(DashboardCharts.NAVY);

        JLabel lblSous = new JLabel(sousTitre);
        lblSous.setFont(UiTypography.body());
        lblSous.setForeground(UiColors.SECONDARY);

        JPanel gauche = new JPanel();
        gauche.setOpaque(false);
        gauche.setLayout(new BoxLayout(gauche, BoxLayout.Y_AXIS));
        gauche.add(lblTitre);
        gauche.add(Box.createVerticalStrut(3));
        gauche.add(lblSous);

        btnNotifs = ButtonFactory.create("Notifications (0)", ButtonStyles.OUTLINED);
        btnNotifs.addActionListener(e -> afficherNotifications());

        btnRafraichir = ButtonFactory.create("Actualiser", ButtonStyles.SECONDARY);
        btnRafraichir.addActionListener(e -> chargerDonnees());

        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        droite.setOpaque(false);
        if (notificationController != null) {
            droite.add(btnNotifs);
        }
        droite.add(btnRafraichir);

        JPanel entete = new JPanel(new BorderLayout(12, 0));
        entete.setOpaque(false);
        entete.add(gauche, BorderLayout.WEST);
        entete.add(droite, BorderLayout.EAST);
        return entete;
    }

    // =========================================================================
    // VUE 1 : ADMINISTRATEUR
    // =========================================================================

    private JPanel construireVueAdmin() {
        JPanel root = new JPanel();
        root.setOpaque(false);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));

        // 1. 4 KPI Cards
        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        admKpiPatients = new KpiCard(IconKind.PATIENTS, "Patients inscrits", "0", "+0%");
        admKpiRdv = new KpiCard(IconKind.CALENDAR, "Rendez-vous ce mois", "0", "+0%");
        admKpiMedecins = new KpiCard(IconKind.DOCTOR, "Médecins actifs", "0", "+0%");
        admKpiConsults = new KpiCard(IconKind.DOCUMENT, "Consultations ce mois", "0", "+0%");
        kpis.add(admKpiPatients);
        kpis.add(admKpiRdv);
        kpis.add(admKpiMedecins);
        kpis.add(admKpiConsults);
        kpis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        root.add(kpis);
        root.add(Box.createVerticalStrut(16));

        // 2. Milieu : Statistiques générales (62%) + Activité récente (38%)
        JPanel milieu = new JPanel(new GridBagLayout());
        milieu.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1.0;

        CardPanel carteStats = new CardPanel(new BorderLayout(0, 10), 18, 16);
        JPanel statsHeader = new JPanel(new BorderLayout());
        statsHeader.setOpaque(false);
        statsHeader.add(DashboardCharts.sectionHeader(IconKind.CHART, "Statistiques générales", null, null), BorderLayout.WEST);
        admPeriodeCombo = new JComboBox<>(new String[]{"6 derniers mois", "3 derniers mois"});
        admPeriodeCombo.setFont(UiTypography.caption());
        admPeriodeCombo.addActionListener(e -> chargerDonnees());
        statsHeader.add(admPeriodeCombo, BorderLayout.EAST);
        admStatsChart = new LineChartPanel(true);
        carteStats.add(statsHeader, BorderLayout.NORTH);
        carteStats.add(admStatsChart, BorderLayout.CENTER);

        CardPanel carteActivite = new CardPanel(new BorderLayout(0, 12), 18, 16);
        carteActivite.add(
                DashboardCharts.sectionHeader(IconKind.CLOCK, "Activité récente", "Voir tout", () -> naviguer("LOGS")),
                BorderLayout.NORTH);
        admActiviteList = new JPanel();
        admActiviteList.setOpaque(false);
        admActiviteList.setLayout(new BoxLayout(admActiviteList, BoxLayout.Y_AXIS));
        carteActivite.add(admActiviteList, BorderLayout.CENTER);

        gbc.gridx = 0;
        gbc.weightx = 0.62;
        gbc.insets = new Insets(0, 0, 0, 14);
        milieu.add(carteStats, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.38;
        gbc.insets = new Insets(0, 0, 0, 0);
        milieu.add(carteActivite, gbc);
        root.add(milieu);
        root.add(Box.createVerticalStrut(16));

        // 3. Bas : 3 cartes égales (Répartition par rôle, Gestion du système, Actions rapides)
        JPanel bas = new JPanel(new GridLayout(1, 3, 14, 0));
        bas.setOpaque(false);

        CardPanel carteRoles = new CardPanel(new BorderLayout(0, 12), 18, 16);
        carteRoles.add(DashboardCharts.sectionHeader(IconKind.PATIENTS, "Répartition par rôle", null, null), BorderLayout.NORTH);
        admRolesDonut = new DonutChartPanel("Utilisateurs");
        carteRoles.add(admRolesDonut, BorderLayout.CENTER);

        CardPanel carteSysteme = new CardPanel(new BorderLayout(0, 12), 18, 16);
        carteSysteme.add(DashboardCharts.sectionHeader(IconKind.SHIELD, "Gestion du système", null, null), BorderLayout.NORTH);
        JPanel lignesSys = new JPanel();
        lignesSys.setOpaque(false);
        lignesSys.setLayout(new BoxLayout(lignesSys, BoxLayout.Y_AXIS));
        admDbBadge = DashboardCharts.pill("En ligne", DashboardCharts.SOFT_GREEN_BG, DashboardCharts.GREEN_TEXT);
        JLabel srvBadge = DashboardCharts.pill("En ligne", DashboardCharts.SOFT_GREEN_BG, DashboardCharts.GREEN_TEXT);
        admBackupBadge = DashboardCharts.pill("—", DashboardCharts.SOFT_BLUE_BG, DashboardCharts.NAVY);
        lignesSys.add(ligneSysteme("Base de données", admDbBadge));
        lignesSys.add(Box.createVerticalStrut(10));
        lignesSys.add(ligneSysteme("Serveur applicatif", srvBadge));
        lignesSys.add(Box.createVerticalStrut(10));
        lignesSys.add(ligneSysteme("Dernière sauvegarde", admBackupBadge));
        carteSysteme.add(lignesSys, BorderLayout.CENTER);

        CardPanel carteActions = new CardPanel(new BorderLayout(0, 12), 18, 16);
        carteActions.add(DashboardCharts.sectionHeader(IconKind.BOLT, "Actions rapides", null, null), BorderLayout.NORTH);
        JPanel grilleActions = new JPanel(new GridLayout(2, 2, 10, 10));
        grilleActions.setOpaque(false);
        grilleActions.add(DashboardCharts.quickActionTile(IconKind.USER_PLUS, "Ajouter un utilisateur", () -> naviguer("UTILISATEURS")));
        grilleActions.add(DashboardCharts.quickActionTile(IconKind.DOCTOR, "Cabinets & équipes", () -> naviguer("CABINETS")));
        grilleActions.add(DashboardCharts.quickActionTile(IconKind.REPORT, "Consulter les rapports", () -> naviguer("RAPPORTS")));
        grilleActions.add(DashboardCharts.quickActionTile(IconKind.SETTINGS, "Paramètres système", () -> naviguer("PARAMETRES")));
        carteActions.add(grilleActions, BorderLayout.CENTER);

        bas.add(carteRoles);
        bas.add(carteSysteme);
        bas.add(carteActions);
        root.add(bas);
        root.add(Box.createVerticalStrut(16));

        // 4. Synthèse multi-cabinets (§5 : par cabinet -> sessions actives, secrétaires, médecins, patients)
        CardPanel carteCabinets = new CardPanel(new BorderLayout(0, 10), 18, 16);
        carteCabinets.add(
                DashboardCharts.sectionHeader(IconKind.CHART, "Indicateurs par cabinet", "Gérer", () -> naviguer("CABINETS")),
                BorderLayout.NORTH);
        admCabinetsModel = new javax.swing.table.DefaultTableModel(
                new String[]{"Cabinet", "Sessions actives", "Secrétaires", "Médecins", "Patients", "Chiffre d'affaires"}, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
        javax.swing.JTable tblCabinets = new javax.swing.JTable(admCabinetsModel);
        ma.dentalsoft.ui.components.tables.TableStyler.applyTo(tblCabinets);
        JScrollPane spCab = new JScrollPane(tblCabinets);
        spCab.setPreferredSize(new Dimension(400, 150));
        carteCabinets.add(spCab, BorderLayout.CENTER);
        root.add(carteCabinets);
        return root;
    }

    // =========================================================================
    // VUE 2 : MÉDECIN
    // =========================================================================

    private JPanel construireVueMedecin() {
        JPanel root = new JPanel();
        root.setOpaque(false);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));

        // 1. 5 KPI Cards (Médecin : File d'attente, Actes réalisés, Recette Jour / Semaine / Mois)
        JPanel kpis = new JPanel(new GridLayout(1, 5, 12, 0));
        kpis.setOpaque(false);
        medKpiPatients = new KpiCard(IconKind.CLOCK, "File d'attente", "0", "");
        medKpiActes = new KpiCard(IconKind.TOOTH, "Actes réalisés", "0", "");
        medKpiConsults = new KpiCard(IconKind.CHART, "Recette du jour", "0,00 DH", "");
        medKpiRdv = new KpiCard(IconKind.CALENDAR, "Recette semaine", "0,00 DH", "");
        medKpiOrdonnances = new KpiCard(IconKind.DOCUMENT, "Recette du mois", "0,00 DH", "");
        kpis.add(medKpiPatients);
        kpis.add(medKpiActes);
        kpis.add(medKpiConsults);
        kpis.add(medKpiRdv);
        kpis.add(medKpiOrdonnances);
        kpis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        root.add(kpis);
        root.add(Box.createVerticalStrut(16));

        // 2. Milieu : Activité du mois (56%) + Prochains rendez-vous (44%)
        JPanel milieu = new JPanel(new GridBagLayout());
        milieu.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1.0;

        CardPanel carteActivite = new CardPanel(new BorderLayout(0, 10), 18, 16);
        JPanel headAct = new JPanel(new BorderLayout());
        headAct.setOpaque(false);
        headAct.add(DashboardCharts.sectionHeader(IconKind.CHART, "Activité du mois", null, null), BorderLayout.WEST);
        headAct.add(DashboardCharts.pill("Ce mois", DashboardCharts.SOFT_BLUE_BG, DashboardCharts.NAVY), BorderLayout.EAST);
        medActiviteChart = new LineChartPanel(false);
        carteActivite.add(headAct, BorderLayout.NORTH);
        carteActivite.add(medActiviteChart, BorderLayout.CENTER);

        CardPanel carteRdv = new CardPanel(new BorderLayout(0, 12), 18, 16);
        carteRdv.add(
                DashboardCharts.sectionHeader(IconKind.CALENDAR, "Prochains rendez-vous", "Voir tout", () -> naviguer("AGENDA")),
                BorderLayout.NORTH);
        medProchainsRdvList = new JPanel();
        medProchainsRdvList.setOpaque(false);
        medProchainsRdvList.setLayout(new BoxLayout(medProchainsRdvList, BoxLayout.Y_AXIS));
        carteRdv.add(medProchainsRdvList, BorderLayout.CENTER);

        gbc.gridx = 0;
        gbc.weightx = 0.56;
        gbc.insets = new Insets(0, 0, 0, 14);
        milieu.add(carteActivite, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.44;
        gbc.insets = new Insets(0, 0, 0, 0);
        milieu.add(carteRdv, gbc);
        root.add(milieu);
        root.add(Box.createVerticalStrut(16));

        // 3. Bas : Mes patients récents (56%) + Répartition des consultations (44%)
        JPanel bas = new JPanel(new GridBagLayout());
        bas.setOpaque(false);

        CardPanel cartePatients = new CardPanel(new BorderLayout(0, 12), 18, 16);
        cartePatients.add(
                DashboardCharts.sectionHeader(IconKind.PATIENTS, "Mes patients récents", "Voir tous", () -> naviguer("PATIENTS")),
                BorderLayout.NORTH);
        medPatientsRecentsList = new JPanel();
        medPatientsRecentsList.setOpaque(false);
        medPatientsRecentsList.setLayout(new BoxLayout(medPatientsRecentsList, BoxLayout.Y_AXIS));
        cartePatients.add(medPatientsRecentsList, BorderLayout.CENTER);

        CardPanel carteRepartition = new CardPanel(new BorderLayout(0, 12), 18, 16);
        carteRepartition.add(
                DashboardCharts.sectionHeader(IconKind.TOOTH, "Répartition des consultations", null, null),
                BorderLayout.NORTH);
        medConsultDonut = new DonutChartPanel("Total");
        carteRepartition.add(medConsultDonut, BorderLayout.CENTER);

        gbc.gridx = 0;
        gbc.weightx = 0.56;
        gbc.insets = new Insets(0, 0, 0, 14);
        bas.add(cartePatients, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.44;
        gbc.insets = new Insets(0, 0, 0, 0);
        bas.add(carteRepartition, gbc);
        root.add(bas);
        return root;
    }

    // =========================================================================
    // VUE 3 : SECRÉTAIRE
    // =========================================================================

    private JPanel construireVueSecretaire() {
        JPanel root = new JPanel();
        root.setOpaque(false);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));

        // 1. 5 KPI Cards (Secrétaire : File d'attente, Factures imprimées, RDV créés, Consultations clôturées, Heures de travail)
        JPanel kpis = new JPanel(new GridLayout(1, 5, 12, 0));
        kpis.setOpaque(false);
        secKpiRdv = new KpiCard(IconKind.CLOCK, "File d'attente", "0", "");
        secKpiPatients = new KpiCard(IconKind.DOCUMENT, "Factures imprimées", "0", "");
        secKpiConsults = new KpiCard(IconKind.CALENDAR, "RDV créés", "0", "");
        secKpiOrdonnances = new KpiCard(IconKind.CHECK, "Consultations clôturées", "0", "");
        secKpiHeures = new KpiCard(IconKind.CLOCK, "Heures de travail", "08:30–18:00", "Aujourd'hui");
        kpis.add(secKpiRdv);
        kpis.add(secKpiPatients);
        kpis.add(secKpiConsults);
        kpis.add(secKpiOrdonnances);
        kpis.add(secKpiHeures);
        kpis.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        root.add(kpis);
        root.add(Box.createVerticalStrut(16));

        // 2. Milieu : Calendrier des rendez-vous (58%) + Prochains rendez-vous (42%)
        JPanel milieu = new JPanel(new GridBagLayout());
        milieu.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.gridy = 0;
        gbc.weighty = 1.0;

        CardPanel carteCal = new CardPanel(new BorderLayout(0, 12), 18, 16);
        JPanel headCal = new JPanel(new BorderLayout());
        headCal.setOpaque(false);
        headCal.add(DashboardCharts.sectionHeader(IconKind.CALENDAR, "Calendrier des rendez-vous", null, null), BorderLayout.WEST);
        headCal.add(DashboardCharts.pill("Semaine en cours", DashboardCharts.SOFT_BLUE_BG, DashboardCharts.NAVY), BorderLayout.EAST);
        secMiniCal = new WeeklyMiniCalendarPanel(() -> naviguer("AGENDA"));
        carteCal.add(headCal, BorderLayout.NORTH);
        carteCal.add(secMiniCal, BorderLayout.CENTER);

        CardPanel carteRdv = new CardPanel(new BorderLayout(0, 12), 18, 16);
        carteRdv.add(
                DashboardCharts.sectionHeader(IconKind.CLOCK, "Prochains rendez-vous", "Voir tout", () -> naviguer("AGENDA")),
                BorderLayout.NORTH);
        secProchainsRdvList = new JPanel();
        secProchainsRdvList.setOpaque(false);
        secProchainsRdvList.setLayout(new BoxLayout(secProchainsRdvList, BoxLayout.Y_AXIS));
        carteRdv.add(secProchainsRdvList, BorderLayout.CENTER);

        gbc.gridx = 0;
        gbc.weightx = 0.58;
        gbc.insets = new Insets(0, 0, 0, 14);
        milieu.add(carteCal, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.42;
        gbc.insets = new Insets(0, 0, 0, 0);
        milieu.add(carteRdv, gbc);
        root.add(milieu);
        root.add(Box.createVerticalStrut(16));

        // 3. Bas : Actions rapides (50%) + Derniers patients (50%)
        JPanel bas = new JPanel(new GridLayout(1, 2, 14, 0));
        bas.setOpaque(false);

        CardPanel carteActions = new CardPanel(new BorderLayout(0, 12), 18, 16);
        carteActions.add(DashboardCharts.sectionHeader(IconKind.BOLT, "Actions rapides", null, null), BorderLayout.NORTH);
        JPanel grilleActions = new JPanel(new GridLayout(1, 4, 10, 0));
        grilleActions.setOpaque(false);
        grilleActions.add(DashboardCharts.quickActionTile(IconKind.CLOCK, "Salle<br>d'attente", () -> naviguer("FILE_ATTENTE")));
        grilleActions.add(DashboardCharts.quickActionTile(IconKind.USER_PLUS, "Ajouter<br>un patient", () -> naviguer("PATIENTS")));
        grilleActions.add(DashboardCharts.quickActionTile(IconKind.CALENDAR, "Ouvrir<br>l'agenda", () -> naviguer("AGENDA")));
        grilleActions.add(DashboardCharts.quickActionTile(IconKind.DOCUMENT, "Caisse &<br>Factures", () -> naviguer("CAISSE")));
        carteActions.add(grilleActions, BorderLayout.CENTER);

        CardPanel cartePatients = new CardPanel(new BorderLayout(0, 12), 18, 16);
        cartePatients.add(
                DashboardCharts.sectionHeader(IconKind.PATIENTS, "Derniers patients", "Voir tout", () -> naviguer("PATIENTS")),
                BorderLayout.NORTH);
        secDerniersPatientsList = new JPanel();
        secDerniersPatientsList.setOpaque(false);
        secDerniersPatientsList.setLayout(new BoxLayout(secDerniersPatientsList, BoxLayout.Y_AXIS));
        cartePatients.add(secDerniersPatientsList, BorderLayout.CENTER);

        bas.add(carteActions);
        bas.add(cartePatients);
        root.add(bas);
        return root;
    }

    // =========================================================================
    // CHARGEMENT ASYNCHRONE DES DONNÉES
    // =========================================================================

    public void rafraichir() {
        chargerDonnees();
    }

    private void chargerDonnees() {
        btnRafraichir.setEnabled(false);
        int nbMois = admPeriodeCombo != null && admPeriodeCombo.getSelectedIndex() == 1 ? 3 : 6;
        Long medecinId = session.aLeRole(Role.MEDECIN) && session.getUtilisateur() != null
                ? session.getUtilisateur().getIdUtilisateur()
                : null;

        new SwingWorker<Object, Void>() {
            private List<NotificationDTO> loadedNotifs = List.of();

            @Override
            protected Object doInBackground() {
                if (notificationController != null) {
                    try {
                        loadedNotifs = notificationController.listerMesNotifications(false);
                    } catch (Exception ex) {
                        java.util.logging.Logger.getLogger(DashboardPanel.class.getName())
                                .log(java.util.logging.Level.WARNING, "Impossible de charger les notifications", ex);
                        loadedNotifs = List.of();
                    }
                }
                if (session.aLeRole(Role.ADMIN)) {
                    return dashboardController.chargerDashboardAdmin(nbMois);
                }
                if (session.aLeRole(Role.MEDECIN)) {
                    return dashboardController.chargerDashboardMedecin(medecinId);
                }
                return dashboardController.chargerDashboardSecretaire();
            }

            @Override
            protected void done() {
                btnRafraichir.setEnabled(true);
                notifications = loadedNotifs == null ? List.of() : loadedNotifs;
                long nonLues = notifications.stream().filter(n -> !n.isLue()).count();
                btnNotifs.setText("Notifications (" + nonLues + ")");
                try {
                    Object res = get();
                    if (res instanceof AdminDashboardData d) {
                        appliquerAdmin(d);
                    } else if (res instanceof MedecinDashboardData d) {
                        appliquerMedecin(d);
                    } else if (res instanceof SecretaireDashboardData d) {
                        appliquerSecretaire(d);
                    }
                    if (ma.dentalsoft.ui.theme.UiTheme.isDarkMode()) {
                        ma.dentalsoft.ui.theme.UiTheme.applyThemeToTree(DashboardPanel.this);
                    }
                    if (ma.dentalsoft.ui.i18n.I18nManager.getLangue() != ma.dentalsoft.ui.i18n.I18nManager.Langue.FR) {
                        ma.dentalsoft.ui.i18n.I18nManager.translateTree(DashboardPanel.this);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ignored) {
                    // Garde les valeurs par défaut sans bloquer l'écran
                }
            }
        }.execute();
    }

    private void appliquerAdmin(AdminDashboardData d) {
        admKpiPatients.setDonnees(d.patientsInscrits(), d.trendPatients());
        admKpiRdv.setDonnees(d.rdvCeMois(), d.trendRdv());
        admKpiMedecins.setDonnees(d.medecinsActifs(), d.trendMedecins());
        admKpiConsults.setDonnees(d.consultationsCeMois(), d.trendConsultations());

        admStatsChart.setData(d.moisLabels(), List.of(
                new Series("Patients", DashboardCharts.NAVY, d.seriePatients(), false),
                new Series("Rendez-vous", DashboardCharts.TEAL, d.serieRdv(), true),
                new Series("Consultations", DashboardCharts.SKY, d.serieConsultations(), true)
        ));

        admActiviteList.removeAll();
        if (d.activitesRecentes().isEmpty()) {
            admActiviteList.add(messageVide("Aucune activité récente dans le journal d'audit."));
        } else {
            for (ActiviteItem item : d.activitesRecentes()) {
                admActiviteList.add(creerLigneActivite(item));
            }
        }
        admActiviteList.revalidate();
        admActiviteList.repaint();

        admRolesDonut.setSlices(List.of(
                new DonutSlice("Administrateurs", (int) d.nbAdmins(), DashboardCharts.NAVY),
                new DonutSlice("Médecins", (int) d.nbMedecins(), DashboardCharts.TEAL),
                new DonutSlice("Secrétaires", (int) d.nbSecretaires(), DashboardCharts.SKY)
        ));

        admDbBadge.setText(d.dbEnLigne() ? "En ligne" : "Hors ligne");
        admBackupBadge.setText(d.derniereSauvegarde());

        if (admCabinetsModel != null) {
            admCabinetsModel.setRowCount(0);
            for (var c : d.statsParCabinet()) {
                admCabinetsModel.addRow(new Object[]{
                        c.nom(), c.sessionsActives(), c.nbSecretaires(), c.nbMedecins(), c.nbPatients(),
                        ma.dentalsoft.shared.formatting.DisplayFormats.formatAmount(c.chiffreAffaires())
                });
            }
        }
    }

    private void appliquerMedecin(MedecinDashboardData d) {
        medKpiPatients.setDonnees(d.patientsEnAttente(), d.rdvAVenir() + " RDV");
        medKpiActes.setDonnees(d.actesRealises(), d.consultationsAujourdhui() + " consults jour");
        medKpiConsults.setDonneesTexte(ma.dentalsoft.shared.formatting.DisplayFormats.formatAmount(d.recetteJour()), "");
        medKpiRdv.setDonneesTexte(ma.dentalsoft.shared.formatting.DisplayFormats.formatAmount(d.recetteSemaine()), "");
        medKpiOrdonnances.setDonneesTexte(ma.dentalsoft.shared.formatting.DisplayFormats.formatAmount(d.recetteMois()), "");

        medActiviteChart.setData(d.joursLabels(), List.of(
                new Series("Activité", DashboardCharts.TEAL, d.activiteMois(), true)
        ));

        medProchainsRdvList.removeAll();
        if (d.prochainsRdv().isEmpty()) {
            medProchainsRdvList.add(messageVide("Aucun rendez-vous à venir."));
        } else {
            for (RdvItem rdv : d.prochainsRdv()) {
                medProchainsRdvList.add(creerLigneRdvMedecin(rdv));
            }
        }
        medProchainsRdvList.revalidate();
        medProchainsRdvList.repaint();

        medPatientsRecentsList.removeAll();
        if (d.patientsRecents().isEmpty()) {
            medPatientsRecentsList.add(messageVide("Aucun patient enregistré pour le moment."));
        } else {
            for (PatientRecentItem p : d.patientsRecents()) {
                medPatientsRecentsList.add(creerLignePatientMedecin(p));
            }
        }
        medPatientsRecentsList.revalidate();
        medPatientsRecentsList.repaint();

        Color[] palette = {DashboardCharts.NAVY, DashboardCharts.TEAL, DashboardCharts.SKY, DashboardCharts.PURPLE};
        List<DonutSlice> slices = new ArrayList<>();
        int idx = 0;
        for (Map.Entry<String, Integer> e : d.repartitionConsultations().entrySet()) {
            slices.add(new DonutSlice(e.getKey(), e.getValue(), palette[idx % palette.length]));
            idx++;
        }
        medConsultDonut.setSlices(slices);
    }

    private void appliquerSecretaire(SecretaireDashboardData d) {
        secKpiRdv.setDonnees(d.patientsEnAttente(), d.rdvAujourdhui() + " RDV jour");
        secKpiPatients.setDonnees(d.facturesImprimees(), "");
        secKpiConsults.setDonnees(d.rdvCrees(), d.trendRdv());
        secKpiOrdonnances.setDonnees(d.consultationsCloturees(), d.trendConsultations());
        if (secKpiHeures != null) {
            secKpiHeures.setDonneesTexte(d.heuresTravail() != null ? d.heuresTravail() : "08:30–18:00", "Aujourd'hui");
        }

        secMiniCal.setDonnees(d.debutSemaine(), d.rdvSemaine());

        secProchainsRdvList.removeAll();
        if (d.prochainsRdv().isEmpty()) {
            secProchainsRdvList.add(messageVide("Aucun rendez-vous planifié."));
        } else {
            for (RdvItem rdv : d.prochainsRdv()) {
                secProchainsRdvList.add(creerLigneRdvSecretaire(rdv));
            }
        }
        secProchainsRdvList.revalidate();
        secProchainsRdvList.repaint();

        secDerniersPatientsList.removeAll();
        if (d.derniersPatients().isEmpty()) {
            secDerniersPatientsList.add(messageVide("Aucun patient enregistré pour le moment."));
        } else {
            int i = 0;
            for (PatientRecentItem p : d.derniersPatients()) {
                secDerniersPatientsList.add(creerLignePatientSecretaire(p, i++ % 2 == 1));
            }
        }
        secDerniersPatientsList.revalidate();
        secDerniersPatientsList.repaint();
    }

    // =========================================================================
    // HELPERS DE LIGNES DE LISTE
    // =========================================================================

    private JPanel ligneSysteme(String libelle, JLabel badge) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xF1F5F9)),
                BorderFactory.createEmptyBorder(6, 4, 10, 4)));
        JLabel lbl = new JLabel(libelle);
        lbl.setFont(UiTypography.bold(12));
        lbl.setForeground(UiColors.TEXT);
        row.add(lbl, BorderLayout.WEST);
        row.add(badge, BorderLayout.EAST);
        return row;
    }

    private JPanel creerLigneActivite(ActiviteItem item) {
        Color dotColor = switch (item.categorie()) {
            case "PATIENTS" -> DashboardCharts.TEAL;
            case "ORDONNANCES", "CONSULTATIONS" -> DashboardCharts.PURPLE;
            default -> DashboardCharts.NAVY;
        };
        IconKind kind = switch (item.categorie()) {
            case "PATIENTS" -> IconKind.PATIENTS;
            case "RDV", "AGENDA" -> IconKind.CALENDAR;
            case "ORDONNANCES" -> IconKind.DOCUMENT;
            default -> IconKind.DOCTOR;
        };

        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xF1F5F9)),
                BorderFactory.createEmptyBorder(8, 2, 8, 2)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(new JLabel(new DotIcon(dotColor, 7)));
        left.add(new JLabel(new CircleIcon(kind, 32, DashboardCharts.SOFT_BLUE_BG, dotColor)));

        JPanel textes = new JPanel();
        textes.setOpaque(false);
        textes.setLayout(new BoxLayout(textes, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(item.titre());
        t.setFont(UiTypography.bold(12));
        t.setForeground(UiColors.TEXT);
        JLabel s = new JLabel(item.sousTitre());
        s.setFont(UiTypography.caption());
        s.setForeground(UiColors.SECONDARY);
        textes.add(t);
        textes.add(s);

        JLabel temps = new JLabel(item.tempsRelatif());
        temps.setFont(UiTypography.caption());
        temps.setForeground(UiColors.SECONDARY);

        row.add(left, BorderLayout.WEST);
        row.add(textes, BorderLayout.CENTER);
        row.add(temps, BorderLayout.EAST);
        return row;
    }

    private JPanel creerLigneRdvMedecin(RdvItem rdv) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xF1F5F9)),
                BorderFactory.createEmptyBorder(9, 2, 9, 4)));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                naviguer("AGENDA");
            }
        });

        JLabel heure = DashboardCharts.pill(rdv.heure(), DashboardCharts.SOFT_TEAL_BG, new Color(0x0F766E));
        heure.setPreferredSize(new Dimension(62, 26));

        JPanel centre = new JPanel();
        centre.setOpaque(false);
        centre.setLayout(new BoxLayout(centre, BoxLayout.Y_AXIS));
        JLabel nom = new JLabel(rdv.nomPatient());
        nom.setFont(UiTypography.bold(13));
        nom.setForeground(UiColors.TEXT);
        JLabel motif = new JLabel(rdv.motif());
        motif.setFont(UiTypography.caption());
        motif.setForeground(UiColors.SECONDARY);
        centre.add(nom);
        centre.add(motif);

        JLabel fleche = new JLabel("›");
        fleche.setFont(new Font(UiTypography.body().getFamily(), Font.PLAIN, 20));
        fleche.setForeground(UiColors.SECONDARY);

        row.add(heure, BorderLayout.WEST);
        row.add(centre, BorderLayout.CENTER);
        row.add(fleche, BorderLayout.EAST);
        return row;
    }

    private JPanel creerLigneRdvSecretaire(RdvItem rdv) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xF1F5F9)),
                BorderFactory.createEmptyBorder(9, 2, 9, 4)));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                naviguer("AGENDA");
            }
        });

        JLabel avatar = new JLabel(new CircleIcon(IconKind.PATIENTS, 34, DashboardCharts.SOFT_BLUE_BG, DashboardCharts.NAVY));
        JPanel centre = new JPanel();
        centre.setOpaque(false);
        centre.setLayout(new BoxLayout(centre, BoxLayout.Y_AXIS));
        JLabel nom = new JLabel(rdv.nomPatient());
        nom.setFont(UiTypography.bold(13));
        nom.setForeground(UiColors.TEXT);
        JLabel motif = new JLabel(rdv.motif());
        motif.setFont(UiTypography.caption());
        motif.setForeground(UiColors.SECONDARY);
        centre.add(nom);
        centre.add(motif);

        JLabel heure = DashboardCharts.pill(rdv.heure(), DashboardCharts.SOFT_TEAL_BG, new Color(0x0F766E));
        row.add(avatar, BorderLayout.WEST);
        row.add(centre, BorderLayout.CENTER);
        row.add(heure, BorderLayout.EAST);
        return row;
    }

    private JPanel creerLignePatientMedecin(PatientRecentItem p) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xF1F5F9)),
                BorderFactory.createEmptyBorder(8, 2, 8, 2)));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                naviguer("PATIENTS");
            }
        });

        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        gauche.setOpaque(false);
        gauche.add(new JLabel(new CircleIcon(IconKind.PATIENTS, 30, DashboardCharts.SOFT_BLUE_BG, DashboardCharts.NAVY)));
        JLabel nom = new JLabel(p.nomComplet());
        nom.setFont(UiTypography.bold(13));
        nom.setForeground(UiColors.TEXT);
        gauche.add(nom);

        JLabel age = new JLabel(p.age() > 0 ? p.age() + " ans" : "—");
        age.setFont(UiTypography.caption());
        age.setForeground(UiColors.SECONDARY);

        JLabel visite = DashboardCharts.pill(
                "Dernière visite : " + p.derniereVisite(),
                DashboardCharts.SOFT_BLUE_BG,
                DashboardCharts.NAVY);

        row.add(gauche, BorderLayout.WEST);
        row.add(age, BorderLayout.CENTER);
        row.add(visite, BorderLayout.EAST);
        return row;
    }

    private JPanel creerLignePatientSecretaire(PatientRecentItem p, boolean tealPill) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xF1F5F9)),
                BorderFactory.createEmptyBorder(8, 2, 8, 2)));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                naviguer("PATIENTS");
            }
        });

        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        gauche.setOpaque(false);
        gauche.add(new JLabel(new CircleIcon(IconKind.PATIENTS, 30, DashboardCharts.SOFT_BLUE_BG, DashboardCharts.NAVY)));
        JLabel nom = new JLabel(p.nomComplet());
        nom.setFont(UiTypography.bold(13));
        nom.setForeground(UiColors.TEXT);
        gauche.add(nom);

        JLabel date = new JLabel(p.derniereVisite());
        date.setFont(UiTypography.caption());
        date.setForeground(UiColors.SECONDARY);

        JLabel tag = DashboardCharts.pill(
                p.tag(),
                tealPill ? DashboardCharts.SOFT_TEAL_BG : DashboardCharts.SOFT_BLUE_BG,
                tealPill ? new Color(0x0F766E) : DashboardCharts.NAVY);

        row.add(gauche, BorderLayout.WEST);
        row.add(date, BorderLayout.CENTER);
        row.add(tag, BorderLayout.EAST);
        return row;
    }

    private JLabel messageVide(String texte) {
        JLabel lbl = new JLabel(texte);
        lbl.setFont(UiTypography.caption());
        lbl.setForeground(UiColors.SECONDARY);
        lbl.setBorder(BorderFactory.createEmptyBorder(18, 6, 18, 6));
        return lbl;
    }

    private void naviguer(String clePage) {
        if (navigationCallback != null) {
            navigationCallback.accept(clePage);
        }
    }

    private void afficherNotifications() {
        if (navigationCallback != null) {
            naviguer("MESSAGES");
            return;
        }
        if (notifications.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Aucune notification pour le moment.",
                    "Mes notifications", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (NotificationDTO n : notifications) {
            sb.append(n.isLue() ? "✓ " : "● ")
                    .append(n.objet() == null ? "Notification" : n.objet())
                    .append(" — ")
                    .append(n.message() == null ? "" : n.message())
                    .append("\n");
        }
        JOptionPane.showMessageDialog(this, sb.toString(),
                "Mes notifications (" + notifications.size() + ")", JOptionPane.INFORMATION_MESSAGE);
    }
}
