package ma.dentalsoft.ui.views;

import java.awt.BorderLayout;
import java.awt.BasicStroke;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.badges.BadgeStyles;
import ma.dentalsoft.ui.components.badges.StatusBadge;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.controllers.AgendaController;
import ma.dentalsoft.ui.controllers.CaisseController;
import ma.dentalsoft.ui.controllers.FactureController;
import ma.dentalsoft.ui.controllers.IndisponibiliteController;
import ma.dentalsoft.ui.controllers.NotificationController;
import ma.dentalsoft.ui.controllers.PatientController;
import ma.dentalsoft.ui.controllers.RendezVousController;
import ma.dentalsoft.ui.controllers.RoleManagementController;
import ma.dentalsoft.ui.controllers.SessionAuditController;
import ma.dentalsoft.ui.controllers.StatistiqueController;
import ma.dentalsoft.ui.controllers.UtilisateurController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

/** Fenêtre principale après connexion, avec navigation filtrée par rôle. */
public final class MainPanel extends JPanel {

    private record Entree(String cle, String libelle, Permission requise) {}

    private static final List<Entree> ADMIN_ENTREES = List.of(
            new Entree("UTILISATEURS", "Utilisateurs", Permission.UTILISATEURS_CONSULTER),
            new Entree("ROLES", "Rôles et permissions", Permission.ROLES_CONSULTER),
            new Entree("REFERENTIELS", "Référentiels", Permission.REFERENTIELS_CONSULTER),
            new Entree("SAUVEGARDES", "Sauvegardes", Permission.SAUVEGARDES_CONSULTER),
            new Entree("LOGS", "Logs et audit", Permission.LOGS_CONSULTER),
            new Entree("JOURNAL", "Journal d'audit", Permission.LOGS_CONSULTER),
            new Entree("SESSIONS", "Sessions actives", Permission.LOGS_CONSULTER),
            new Entree("PROFIL", "Mon profil", null));
    private static final List<Entree> SECRETAIRE_ENTREES = List.of(
            new Entree("ACCUEIL", "Dashboard", Permission.DASHBOARD_CONSULTER),
            new Entree("PATIENTS", "Patients", Permission.PATIENTS_CONSULTER),
            new Entree("RDV", "Rendez-vous", Permission.RDV_CONSULTER),
            new Entree("AGENDA", "Agenda", Permission.AGENDA_CONSULTER),
            new Entree("CAISSE", "Caisse / Facturation", Permission.CAISSE_CONSULTER),
            new Entree("PROFIL", "Mon profil", null));
    private static final List<Entree> MEDECIN_ENTREES = List.of(
            new Entree("ACCUEIL", "Dashboard", Permission.DASHBOARD_CONSULTER),
            new Entree("PATIENTS", "Patients", Permission.PATIENTS_CONSULTER),
            new Entree("RDV", "Rendez-vous", Permission.RDV_CONSULTER),
            new Entree("AGENDA", "Agenda", Permission.AGENDA_CONSULTER),
            new Entree("CAISSE", "Caisse / Facturation", Permission.CAISSE_CONSULTER),
            new Entree("DOSSIER_CLINIQUE", "Dossier clinique",
                    Permission.DOSSIER_CLINIQUE_CONSULTER),
            new Entree("CONSULTATIONS", "Consultations", Permission.CONSULTATIONS_CONSULTER),
            new Entree("ORDONNANCES", "Ordonnances", Permission.ORDONNANCES_CONSULTER),
            new Entree("CERTIFICATS", "Certificats", Permission.CERTIFICATS_CONSULTER),
            new Entree("PROFIL", "Mon profil", null));
    private static final Color NAV_BACKGROUND = UiColors.PRIMARY;
    private static final Color NAV_ACTIVE = new Color(0x37658A);
    private static final Color NAV_HOVER = new Color(0x2D5D82);

    private final CardLayout cartes = new CardLayout();
    private final JPanel contenu = new JPanel(cartes);
    private final JPanel menuActions = new JPanel();
    private final JLabel filAriane = new JLabel(" ");
    private final List<Entree> entreesVisibles = new ArrayList<>();
    private final Map<String, JButton> boutonsNavigation = new LinkedHashMap<>();
    private final SessionManager session;
    private String pageCourante;

    public MainPanel(
            SessionManager session,
            Runnable apresDeconnexion,
            UtilisateurController utilisateurController,
            RoleManagementController roleManagementController,
            SessionAuditController sessionAuditController) {
        this(session, apresDeconnexion, utilisateurController,
                roleManagementController, sessionAuditController, null);
    }

    public MainPanel(
            SessionManager session,
            Runnable apresDeconnexion,
            UtilisateurController utilisateurController,
            RoleManagementController roleManagementController,
            SessionAuditController sessionAuditController,
            PatientController patientController) {
        this(session, apresDeconnexion, utilisateurController,
                roleManagementController, sessionAuditController, patientController,
                null, null, null);
    }

    public MainPanel(
            SessionManager session,
            Runnable apresDeconnexion,
            UtilisateurController utilisateurController,
            RoleManagementController roleManagementController,
            SessionAuditController sessionAuditController,
            PatientController patientController,
            RendezVousController rendezVousController,
            AgendaController agendaController,
            IndisponibiliteController indisponibiliteController) {
        this(session, apresDeconnexion, utilisateurController,
                roleManagementController, sessionAuditController, patientController,
                rendezVousController, agendaController, indisponibiliteController,
                null, null, null, null);
    }

    public MainPanel(
            SessionManager session,
            Runnable apresDeconnexion,
            UtilisateurController utilisateurController,
            RoleManagementController roleManagementController,
            SessionAuditController sessionAuditController,
            PatientController patientController,
            RendezVousController rendezVousController,
            AgendaController agendaController,
            IndisponibiliteController indisponibiliteController,
            FactureController factureController,
            CaisseController caisseController,
            StatistiqueController statistiqueController,
            NotificationController notificationController) {
        this.session = session;
        setLayout(new BorderLayout());
        setBackground(UiColors.BACKGROUND);
        add(creerEntete(session, apresDeconnexion), BorderLayout.NORTH);

        menuActions.setLayout(new BoxLayout(menuActions, BoxLayout.Y_AXIS));
        menuActions.setBackground(NAV_BACKGROUND);
        menuActions.setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));
        for (var entree : entreesPour(session)) {
            if (!session.peut(entree.requise())) {
                continue;
            }
            entreesVisibles.add(entree);
            contenu.add(creerPage(
                    entree, session, utilisateurController,
                    roleManagementController, sessionAuditController, patientController,
                    rendezVousController, agendaController, indisponibiliteController,
                    factureController, caisseController, statistiqueController, notificationController),
                    entree.cle());
            ajouterBoutonNavigation(entree);
        }

        contenu.setBackground(UiColors.BACKGROUND);
        contenu.add(new ProfilPanel(session, utilisateurController), "PROFIL");
        add(creerBarreLaterale(session), BorderLayout.WEST);
        add(contenu, BorderLayout.CENTER);
        naviguerVers(entreesVisibles.isEmpty() ? "PROFIL" : entreesVisibles.get(0).cle());
    }

    private JPanel creerBarreLaterale(SessionManager session) {
        JPanel barre = new JPanel(new BorderLayout(0, 12));
        barre.setBackground(NAV_BACKGROUND);
        barre.setPreferredSize(new Dimension(240, 0));

        JPanel marque = new JPanel(new BorderLayout(10, 0));
        marque.setOpaque(false);
        marque.setBorder(BorderFactory.createEmptyBorder(18, 18, 16, 14));
        JLabel monogramme = new JLabel("DS", SwingConstants.CENTER);
        monogramme.setOpaque(true);
        monogramme.setForeground(Color.WHITE);
        monogramme.setBackground(UiColors.ACCENT);
        monogramme.setFont(UiTypography.bold(13));
        monogramme.setPreferredSize(new Dimension(34, 34));
        JLabel nomCabinet = new JLabel("<html><b>YOU SMILE</b><br>"
                + "<font size='3'>DentalSoft · Cabinet dentaire</font></html>");
        nomCabinet.setForeground(Color.WHITE);
        nomCabinet.setFont(UiTypography.body());
        marque.add(monogramme, BorderLayout.WEST);
        marque.add(nomCabinet, BorderLayout.CENTER);

        JLabel groupe = new JLabel(session.aLeRole(Role.ADMIN) ? "ADMINISTRATION" : "MON ESPACE");
        groupe.setForeground(new Color(0xC4D5E3));
        groupe.setFont(UiTypography.bold(11));
        groupe.setBorder(BorderFactory.createEmptyBorder(8, 14, 5, 8));
        menuActions.add(groupe);
        JScrollPane navigation = new JScrollPane(menuActions);
        navigation.setBorder(BorderFactory.createEmptyBorder());
        navigation.getViewport().setBackground(NAV_BACKGROUND);
        navigation.getVerticalScrollBar().setUnitIncrement(16);

        barre.add(marque, BorderLayout.NORTH);
        barre.add(navigation, BorderLayout.CENTER);
        barre.add(creerPiedMenu(session), BorderLayout.SOUTH);
        return barre;
    }

    private void ajouterBoutonNavigation(Entree entree) {
        JButton bouton = ButtonFactory.create(entree.libelle(), ButtonStyles.OUTLINED);
        bouton.setHorizontalAlignment(SwingConstants.LEFT);
        bouton.setAlignmentX(LEFT_ALIGNMENT);
        bouton.setIcon(new NavigationIcon(entree.cle()));
        bouton.setIconTextGap(12);
        bouton.setMargin(new Insets(8, 12, 8, 12));
        bouton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        bouton.setPreferredSize(new Dimension(210, 44));
        styleBoutonNavigation(bouton, false);
        bouton.addActionListener(e -> naviguerVers(entree.cle()));
        boutonsNavigation.put(entree.cle(), bouton);
        menuActions.add(bouton);
        menuActions.add(Box.createVerticalStrut(7));
    }

    private JPanel creerPiedMenu(SessionManager session) {
        var utilisateur = session.getUtilisateur();
        JPanel pied = new JPanel();
        pied.setBackground(NAV_BACKGROUND);
        pied.setLayout(new BoxLayout(pied, BoxLayout.Y_AXIS));
        pied.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0x426B8D)),
                BorderFactory.createEmptyBorder(12, 14, 14, 14)));

        JLabel nom = new JLabel(utilisateur.getNomComplet());
        nom.setFont(UiTypography.bold(13));
        nom.setForeground(Color.WHITE);
        StatusBadge statut = new StatusBadge(
                utilisateur.isActif() ? "En ligne" : "Inactif",
                utilisateur.isActif() ? BadgeStyles.SUCCESS : BadgeStyles.NEUTRAL);
        JButton profil = ButtonFactory.create("Mon profil", ButtonStyles.OUTLINED);
        profil.setIcon(new NavigationIcon("PROFIL"));
        profil.setIconTextGap(12);
        profil.setMargin(new Insets(8, 12, 8, 12));
        profil.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        styleBoutonNavigation(profil, false);
        profil.setAlignmentX(LEFT_ALIGNMENT);
        profil.addActionListener(e -> naviguerVers("PROFIL"));
        boutonsNavigation.put("PROFIL", profil);
        pied.add(nom);
        pied.add(Box.createVerticalStrut(5));
        pied.add(statut);
        pied.add(Box.createVerticalStrut(8));
        pied.add(profil);
        return pied;
    }

    /** Refuse les pages absentes du menu courant sans remplacer la carte affichée. */
    public void naviguerVers(String cle) {
        boolean autorise = session.estValide() && ("PROFIL".equals(cle)
                || entreesVisibles.stream().anyMatch(entree -> entree.cle().equals(cle)));
        if (!autorise) {
            JOptionPane.showMessageDialog(this,
                    "Accès refusé : vous n'êtes pas autorisé à consulter cet écran.",
                    "Accès refusé", JOptionPane.WARNING_MESSAGE);
            return;
        }
        pageCourante = cle;
        cartes.show(contenu, cle);
        filAriane.setText("Administration  >  " + libellePage(cle));
        if ("ACCUEIL".equals(cle) || "PATIENTS".equals(cle) || "RDV".equals(cle)
                || "AGENDA".equals(cle) || "CAISSE".equals(cle)
                || "DOSSIER_CLINIQUE".equals(cle) || "CONSULTATIONS".equals(cle)
                || "ORDONNANCES".equals(cle) || "CERTIFICATS".equals(cle)) {
            filAriane.setText("Mon espace  >  " + libellePage(cle));
        } else if ("PROFIL".equals(cle)) {
            filAriane.setText("Mon espace  >  Mon profil");
        }
        filAriane.setForeground(UiColors.SECONDARY);
        boutonsNavigation.forEach((key, bouton) -> styleBoutonNavigation(bouton, key.equals(cle)));
    }

    public String getPageCourante() {
        return pageCourante;
    }

    private JPanel creerEntete(SessionManager session, Runnable apresDeconnexion) {
        JPanel entete = new JPanel(new BorderLayout(18, 0));
        entete.setBackground(UiColors.SURFACE);
        entete.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER),
                BorderFactory.createEmptyBorder(10, 20, 10, 18)));

        JLabel titre = new JLabel("YOU SMILE");
        titre.setForeground(UiColors.PRIMARY);
        titre.setFont(UiTypography.bold(16));
        entete.add(titre, BorderLayout.WEST);

        filAriane.setForeground(UiColors.SECONDARY);
        filAriane.setFont(UiTypography.caption());
        entete.add(filAriane, BorderLayout.CENTER);

        JPanel droite = new JPanel(new BorderLayout(12, 0));
        droite.setOpaque(false);
        StatusBadge role = new StatusBadge(session.getUtilisateur().getRole().getLibelle(),
                BadgeStyles.INFO);
        JButton deconnexion = ButtonFactory.create("Déconnexion", ButtonStyles.OUTLINED);
        deconnexion.addActionListener(e -> apresDeconnexion.run());
        droite.add(role, BorderLayout.CENTER);
        droite.add(deconnexion, BorderLayout.EAST);
        entete.add(droite, BorderLayout.EAST);
        return entete;
    }

    private void styleBoutonNavigation(JButton bouton, boolean actif) {
        Color background = actif ? NAV_ACTIVE : NAV_BACKGROUND;
        Map<String, Object> style = new HashMap<>();
        bouton.setBackground(background);
        bouton.setOpaque(true);
        style.put("focusedBackground", background);
        style.put("focusedForeground", Color.WHITE);
        style.put("hoverBackground", actif ? NAV_ACTIVE.brighter() : NAV_HOVER);
        style.put("hoverForeground", Color.WHITE);
        style.put("pressedBackground", NAV_ACTIVE);
        style.put("pressedForeground", Color.WHITE);
        bouton.putClientProperty(
                com.formdev.flatlaf.FlatClientProperties.STYLE, style);
        bouton.setForeground(Color.WHITE);
    }

    private static final class NavigationIcon implements Icon {
        private final String cle;

        private NavigationIcon(String cle) {
            this.cle = cle;
        }

        @Override
        public int getIconWidth() {
            return 17;
        }

        @Override
        public int getIconHeight() {
            return 17;
        }

        @Override
        public void paintIcon(
                java.awt.Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xDCE8F1));
                g2.setStroke(new BasicStroke(1.4f));
                switch (cle) {
                    case "ACCUEIL" -> {
                        g2.drawLine(x + 2, y + 8, x + 8, y + 2);
                        g2.drawLine(x + 8, y + 2, x + 14, y + 8);
                        g2.drawRoundRect(x + 4, y + 7, 9, 8, 2, 2);
                    }
                    case "PATIENTS", "UTILISATEURS", "PROFIL" -> {
                        g2.drawOval(x + 5, y + 1, 7, 7);
                        g2.drawArc(x + 2, y + 8, 13, 9, 0, 180);
                    }
                    case "RDV", "AGENDA", "SESSIONS" -> {
                        g2.drawRoundRect(x + 2, y + 3, 13, 12, 2, 2);
                        g2.drawLine(x + 2, y + 7, x + 15, y + 7);
                        g2.drawLine(x + 6, y + 1, x + 6, y + 5);
                        g2.drawLine(x + 11, y + 1, x + 11, y + 5);
                    }
                    case "CAISSE" -> {
                        g2.drawRoundRect(x + 2, y + 3, 13, 11, 2, 2);
                        g2.drawOval(x + 6, y + 6, 5, 5);
                    }
                    case "ROLES" -> {
                        g2.drawOval(x + 3, y + 3, 11, 11);
                        g2.drawOval(x + 6, y + 6, 5, 5);
                    }
                    case "LOGS" -> {
                        g2.drawLine(x + 3, y + 4, x + 14, y + 4);
                        g2.drawLine(x + 3, y + 8, x + 14, y + 8);
                        g2.drawLine(x + 3, y + 12, x + 14, y + 12);
                    }
                    default -> {
                        g2.drawRoundRect(x + 2, y + 2, 13, 13, 3, 3);
                        g2.drawLine(x + 5, y + 8, x + 12, y + 8);
                        g2.drawLine(x + 8, y + 5, x + 8, y + 12);
                    }
                }
            } finally {
                g2.dispose();
            }
        }
    }

    private List<Entree> entreesPour(SessionManager session) {
        if (session.aLeRole(Role.ADMIN)) {
            return ADMIN_ENTREES;
        }
        if (session.aLeRole(Role.MEDECIN)) {
            return MEDECIN_ENTREES;
        }
        if (session.aLeRole(Role.SECRETAIRE)) {
            return SECRETAIRE_ENTREES;
        }
        return List.of();
    }

    private String libellePage(String cle) {
        return entreesVisibles.stream()
                .filter(entree -> entree.cle().equals(cle))
                .map(Entree::libelle)
                .findFirst()
                .orElse(cle);
    }

    private JComponent creerPage(
            Entree entree, SessionManager session, UtilisateurController utilisateurController,
            RoleManagementController roleManagementController,
            SessionAuditController sessionAuditController,
            PatientController patientController,
            RendezVousController rendezVousController,
            AgendaController agendaController,
            IndisponibiliteController indisponibiliteController,
            FactureController factureController,
            CaisseController caisseController,
            StatistiqueController statistiqueController,
            NotificationController notificationController) {
        Long medecinId = session.aLeRole(Role.MEDECIN) && session.getUtilisateur() != null
                ? session.getUtilisateur().getIdUtilisateur()
                : null;
        return switch (entree.cle()) {
            case "ACCUEIL" -> securise(() -> new DashboardPanel(
                    session, statistiqueController, notificationController, this::naviguerVers));
            case "PROFIL" -> new ProfilPanel(session, utilisateurController);
            case "REFERENTIELS" -> securise(ReferentielsPanel::new);
            case "SAUVEGARDES" -> securise(SauvegardePanel::new);
            case "JOURNAL" -> securise(LogsPanel::new);
            case "UTILISATEURS" -> new UtilisateursPanel(
                    utilisateurController, sessionAuditController);
            case "ROLES" -> new RoleManagementPanel(roleManagementController);
            case "SESSIONS" -> new SessionsActivesPanel(sessionAuditController);
            case "LOGS" -> new JournalAuditPanel(sessionAuditController);
            case "PATIENTS" -> patientController == null
                    ? texteCentre("Module « Patients » indisponible.")
                    : new PatientPanel(patientController);
            case "RDV" -> rendezVousController == null
                    ? texteCentre("Module « Rendez-vous » indisponible.")
                    : securise(() -> new RendezVousPanel(
                            rendezVousController, session, medecinId, () -> naviguerVers("AGENDA")));
            case "AGENDA" -> agendaController == null
                    ? texteCentre("Module « Agenda » indisponible.")
                    : securise(() -> new AgendaPanel(
                            agendaController, indisponibiliteController, session, medecinId));
            case "CAISSE" -> (factureController == null || caisseController == null)
                    ? texteCentre("Module « Caisse / Facturation » indisponible.")
                    : securise(() -> new CaissePanel(factureController, caisseController, session));
            case "DOSSIER_CLINIQUE" -> patientController == null
                    ? texteCentre("Module « Dossier clinique » indisponible.")
                    : securise(() -> new DossierCliniquePanel(session, patientController));
            case "CONSULTATIONS" -> patientController == null
                    ? texteCentre("Module « Consultations » indisponible.")
                    : new EspaceCliniquePanel(
                            session, patientController, EspaceCliniquePanel.Parcours.CONSULTATIONS);
            case "ORDONNANCES" -> patientController == null
                    ? texteCentre("Module « Ordonnances » indisponible.")
                    : new EspaceCliniquePanel(
                            session, patientController, EspaceCliniquePanel.Parcours.ORDONNANCES);
            case "CERTIFICATS" -> patientController == null
                    ? texteCentre("Module « Certificats » indisponible.")
                    : new EspaceCliniquePanel(
                            session, patientController, EspaceCliniquePanel.Parcours.CERTIFICATS);
            default -> texteCentre("Module « " + entree.libelle() + " » : à venir.");
        };
    }

    /** Si un écran échoue à s'initialiser (base, configuration), on affiche l'erreur à sa place. */
    private JComponent securise(Supplier<JComponent> fabrique) {
        try {
            return fabrique.get();
        } catch (RuntimeException ex) {
            return texteCentre("Écran indisponible : " + ex.getMessage());
        }
    }

    private JComponent texteCentre(String texte) {
        JLabel label = new JLabel(texte, SwingConstants.CENTER);
        label.setFont(UiTypography.sectionTitle());
        label.setForeground(UiColors.PRIMARY);
        JPanel accueil = new JPanel(new BorderLayout());
        accueil.setBackground(UiColors.BACKGROUND);
        CardPanel carte = M1UiStyling.glassCard(new BorderLayout(), 26, 16);
        carte.add(label, BorderLayout.CENTER);
        accueil.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        accueil.add(carte, BorderLayout.CENTER);
        return accueil;
    }
}