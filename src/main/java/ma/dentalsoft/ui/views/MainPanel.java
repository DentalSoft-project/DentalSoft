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
import com.formdev.flatlaf.FlatClientProperties;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.AvatarBadge;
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
import ma.dentalsoft.ui.controllers.SituationFinanciereController;
import ma.dentalsoft.ui.controllers.StatistiqueController;
import ma.dentalsoft.ui.controllers.UtilisateurController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;
import ma.dentalsoft.ui.theme.UserAppearancePrefs;

/** Fenêtre principale après connexion, avec navigation filtrée par rôle. */
public final class MainPanel extends JPanel {

    private record Entree(String cle, String libelle, Permission requise) {}

    private static final List<Entree> ADMIN_ENTREES = List.of(
            new Entree("ACCUEIL", "Tableau de bord", Permission.UTILISATEURS_CONSULTER),
            new Entree("CABINETS", "Cabinets & équipes", Permission.UTILISATEURS_CONSULTER),
            new Entree("UTILISATEURS", "Gestion des utilisateurs", Permission.UTILISATEURS_CONSULTER),
            new Entree("MEDECINS", "Gestion des médecins", Permission.UTILISATEURS_CONSULTER),
            new Entree("ROLES", "Rôles et permissions", Permission.ROLES_CONSULTER),
            new Entree("REFERENTIELS", "Référentiels", Permission.REFERENTIELS_CONSULTER),
            new Entree("RAPPORTS", "Rapports & Statistiques", Permission.UTILISATEURS_CONSULTER),
            new Entree("SAUVEGARDES", "Sauvegardes", Permission.SAUVEGARDES_CONSULTER),
            new Entree("LOGS", "Logs et audit", Permission.LOGS_CONSULTER),
            new Entree("JOURNAL", "Journal d'audit", Permission.LOGS_CONSULTER),
            new Entree("SESSIONS", "Sessions actives", Permission.LOGS_CONSULTER),
            new Entree("MESSAGES", "Messages", Permission.UTILISATEURS_CONSULTER),
            new Entree("PARAMETRES", "Paramètres", Permission.UTILISATEURS_CONSULTER),
            new Entree("PROFIL", "Mon profil", null),
            new Entree("APROPOS", "À propos", null));
    private static final List<Entree> SECRETAIRE_ENTREES = List.of(
            new Entree("AGENDA", "Agenda", Permission.AGENDA_CONSULTER),
            new Entree("PATIENTS", "Patients", Permission.PATIENTS_CONSULTER),
            new Entree("FILE_ATTENTE", "File d'attente", Permission.RDV_CONSULTER),
            new Entree("CAISSE", "Caisse", Permission.CAISSE_CONSULTER),
            new Entree("ACCUEIL", "Tableau de bord", Permission.DASHBOARD_CONSULTER),
            new Entree("MESSAGES", "Messages", Permission.DASHBOARD_CONSULTER),
            new Entree("PARAMETRES", "Paramètres", Permission.DASHBOARD_CONSULTER),
            new Entree("PROFIL", "Mon profil", null),
            new Entree("APROPOS", "À propos", null));
    private static final List<Entree> MEDECIN_ENTREES = List.of(
            new Entree("AGENDA", "Agenda", Permission.AGENDA_CONSULTER),
            new Entree("PATIENTS", "Patients", Permission.PATIENTS_CONSULTER),
            new Entree("FILE_ATTENTE", "File d'attente", Permission.RDV_CONSULTER),
            new Entree("CAISSE", "Caisse", Permission.CAISSE_CONSULTER),
            new Entree("ACCUEIL", "Tableau de bord", Permission.DASHBOARD_CONSULTER),
            new Entree("MESSAGES", "Messages", Permission.DASHBOARD_CONSULTER),
            new Entree("PARAMETRES", "Paramètres", Permission.DASHBOARD_CONSULTER),
            new Entree("PROFIL", "Mon profil", null),
            new Entree("APROPOS", "À propos", null));
    private static final Color NAV_BACKGROUND = new Color(0x0B2C4D);
    private static final Color NAV_GRADIENT_BOTTOM = new Color(0x103B66);
    private static final Color NAV_ACTIVE_START = new Color(0x0D9488);
    private static final Color NAV_ACTIVE_END = new Color(0x14B8A6);
    private static final Color NAV_HOVER = new Color(255, 255, 255, 28);
    private final Runnable apresDeconnexionRef;

    private final CardLayout cartes = new CardLayout();
    private final JPanel contenu = new JPanel(cartes);
    private final JPanel menuActions = new JPanel();
    private final JLabel filAriane = new JLabel(" ");
    private final List<Entree> entreesVisibles = new ArrayList<>();
    private final Map<String, JButton> boutonsNavigation = new LinkedHashMap<>();
    private final Map<String, Runnable> actionsRafraichissement = new HashMap<>();
    private final SessionManager session;
    private final AvatarBadge avatarEntete = new AvatarBadge(36, true);
    private final AvatarBadge avatarPied = new AvatarBadge(38, true);
    private final Runnable ecouteurApparence;
    private String pageCourante;
    private boolean deconnexionEnCours;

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
        this.apresDeconnexionRef = apresDeconnexion;
        if (session.getUtilisateur() != null) {
            UserAppearancePrefs.appliquerPreferencesUtilisateur(session.getUtilisateur().getLogin());
        }
        this.ecouteurApparence = () -> {
            avatarEntete.setUtilisateur(session.getUtilisateur());
            avatarPied.setUtilisateur(session.getUtilisateur());
            revalidate();
            repaint();
        };
        UserAppearancePrefs.addListener(this.ecouteurApparence);
        setLayout(new BorderLayout());
        setBackground(UiColors.BACKGROUND);
        add(creerEntete(session, apresDeconnexion), BorderLayout.NORTH);

        menuActions.setLayout(new BoxLayout(menuActions, BoxLayout.Y_AXIS));
        menuActions.setOpaque(false);
        menuActions.setBorder(BorderFactory.createEmptyBorder(6, 12, 12, 12));
        menuActions.add(creerEnteteGroupe(
                session.aLeRole(Role.ADMIN) ? "ADMINISTRATION" : "CLINIQUE & MON ESPACE"));
        boolean sectionGestionAjoutee = false;
        for (var entree : entreesPour(session)) {
            if (entree.requise() != null && !session.peut(entree.requise())) {
                continue;
            }
            if ("PROFIL".equals(entree.cle())) {
                continue;
            }
            if (!sectionGestionAjoutee
                    && !session.aLeRole(Role.ADMIN)
                    && "CAISSE".equals(entree.cle())) {
                menuActions.add(Box.createVerticalStrut(6));
                menuActions.add(creerEnteteGroupe("GESTION DU CABINET"));
                sectionGestionAjoutee = true;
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
        rafraichirBadgeMessages();
        naviguerVers(entreesVisibles.isEmpty() ? "PROFIL" : entreesVisibles.get(0).cle());
    }

    private JLabel creerEnteteGroupe(String texte) {
        JLabel groupe = new JLabel(texte);
        groupe.setForeground(new Color(0xBFD3E6));
        groupe.setFont(UiTypography.bold(10));
        groupe.setAlignmentX(LEFT_ALIGNMENT);
        groupe.setBorder(BorderFactory.createEmptyBorder(8, 10, 6, 8));
        return groupe;
    }

    private JPanel creerBarreLaterale(SessionManager session) {
        // Sidebar moderne dégradée bleu nuit + filigrane dent en bas (fidèle aux maquettes)
        JPanel barre = new JPanel(new BorderLayout(0, 6)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setPaint(new java.awt.GradientPaint(0, 0, NAV_BACKGROUND, 0, getHeight(), NAV_GRADIENT_BOTTOM));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                    // Filigrane dent discret en bas de sidebar (comme sur la maquette)
                    dessinerLogoDent(g2, getWidth() / 2.0 - 44, getHeight() - 220, 88, new Color(255, 255, 255, 16), 2.4f);
                } finally {
                    g2.dispose();
                }
            }
        };
        barre.setOpaque(false);
        barre.setPreferredSize(new Dimension(246, 0));

        JPanel hautBarre = new JPanel();
        hautBarre.setOpaque(false);
        hautBarre.setLayout(new BoxLayout(hautBarre, BoxLayout.Y_AXIS));

        // Logo dent cyan vectoriel centré + DentalSoft + sous-titre (style maquette)
        JPanel marque = new JPanel();
        marque.setOpaque(false);
        marque.setLayout(new BoxLayout(marque, BoxLayout.Y_AXIS));
        marque.setBorder(BorderFactory.createEmptyBorder(18, 16, 10, 16));

        JPanel iconeDent = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    dessinerLogoDent(g2, (getWidth() - 42) / 2.0, 2, 42, new Color(0x22D3EE), 2.5f);
                } finally {
                    g2.dispose();
                }
            }
        };
        iconeDent.setOpaque(false);
        iconeDent.setPreferredSize(new Dimension(60, 46));
        iconeDent.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        iconeDent.setAlignmentX(CENTER_ALIGNMENT);

        JLabel nomApp = new JLabel("DentalSoft");
        nomApp.setForeground(Color.WHITE);
        nomApp.setFont(new java.awt.Font(UiTypography.pageTitle().getFamily(), java.awt.Font.BOLD, 19));
        nomApp.setAlignmentX(CENTER_ALIGNMENT);

        JLabel sousTitre = new JLabel("Cabinet Management Suite");
        sousTitre.setForeground(new Color(0x93C5FD));
        sousTitre.setFont(UiTypography.caption());
        sousTitre.setAlignmentX(CENTER_ALIGNMENT);

        marque.add(iconeDent);
        marque.add(Box.createVerticalStrut(4));
        marque.add(nomApp);
        marque.add(Box.createVerticalStrut(2));
        marque.add(sousTitre);

        JLabel lblCabinet = new JLabel("Cabinet YOU SMILE · Casa", SwingConstants.CENTER);
        lblCabinet.setForeground(new Color(0xCFFAFE));
        lblCabinet.setFont(UiTypography.bold(11));
        lblCabinet.setOpaque(false);
        JPanel wrapCabinet = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(255, 255, 255, 22));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                    g2.setColor(new Color(34, 211, 238, 70));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                } finally {
                    g2.dispose();
                }
            }
        };
        wrapCabinet.setOpaque(false);
        wrapCabinet.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        wrapCabinet.add(lblCabinet, BorderLayout.CENTER);
        JPanel cabinetHolder = new JPanel(new BorderLayout());
        cabinetHolder.setOpaque(false);
        cabinetHolder.setBorder(BorderFactory.createEmptyBorder(0, 18, 8, 18));
        cabinetHolder.add(wrapCabinet, BorderLayout.CENTER);

        hautBarre.add(marque);
        hautBarre.add(cabinetHolder);

        JScrollPane navigation = new JScrollPane(menuActions);
        navigation.setBorder(BorderFactory.createEmptyBorder());
        navigation.setOpaque(false);
        navigation.getViewport().setOpaque(false);
        navigation.getVerticalScrollBar().setUnitIncrement(16);

        barre.add(hautBarre, BorderLayout.NORTH);
        barre.add(navigation, BorderLayout.CENTER);
        barre.add(creerPiedMenu(session), BorderLayout.SOUTH);
        return barre;
    }

    /** Dessine le logo vectoriel dent (contour fin cyan ou filigrane blanc). */
    private static void dessinerLogoDent(Graphics2D g2, double x, double y, double size, Color color, float stroke) {
        java.awt.geom.Path2D p = new java.awt.geom.Path2D.Double();
        double s = size;
        p.moveTo(x + s * 0.24, y + s * 0.08);
        p.curveTo(x + s * 0.06, y + s * 0.08, x + s * 0.04, y + s * 0.38, x + s * 0.16, y + s * 0.56);
        p.curveTo(x + s * 0.22, y + s * 0.78, x + s * 0.25, y + s * 0.94, x + s * 0.34, y + s * 0.94);
        p.curveTo(x + s * 0.42, y + s * 0.94, x + s * 0.44, y + s * 0.68, x + s * 0.50, y + s * 0.68);
        p.curveTo(x + s * 0.56, y + s * 0.68, x + s * 0.58, y + s * 0.94, x + s * 0.66, y + s * 0.94);
        p.curveTo(x + s * 0.75, y + s * 0.94, x + s * 0.78, y + s * 0.78, x + s * 0.84, y + s * 0.56);
        p.curveTo(x + s * 0.96, y + s * 0.38, x + s * 0.94, y + s * 0.08, x + s * 0.76, y + s * 0.08);
        p.curveTo(x + s * 0.64, y + s * 0.08, x + s * 0.56, y + s * 0.18, x + s * 0.50, y + s * 0.18);
        p.curveTo(x + s * 0.44, y + s * 0.18, x + s * 0.36, y + s * 0.08, x + s * 0.24, y + s * 0.08);
        p.closePath();
        g2.setColor(color);
        g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(p);
    }

    private JButton creerBoutonSidebar(String texte, Icon icone) {
        JButton bouton = new JButton(texte) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    boolean actif = Boolean.TRUE.equals(getClientProperty("dentalsoft.nav.active"));
                    if (actif) {
                        g2.setPaint(new java.awt.GradientPaint(
                                0, 0, NAV_ACTIVE_START, getWidth(), 0, NAV_ACTIVE_END));
                        g2.fillRoundRect(2, 1, getWidth() - 4, getHeight() - 2, 14, 14);
                    } else if (getModel().isRollover()) {
                        g2.setColor(NAV_HOVER);
                        g2.fillRoundRect(2, 1, getWidth() - 4, getHeight() - 2, 14, 14);
                    }
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        bouton.setOpaque(false);
        bouton.setContentAreaFilled(false);
        bouton.setBorderPainted(false);
        bouton.setFocusPainted(false);
        bouton.setHorizontalAlignment(SwingConstants.LEFT);
        bouton.setAlignmentX(LEFT_ALIGNMENT);
        bouton.setIcon(icone);
        bouton.setIconTextGap(12);
        bouton.setFont(UiTypography.bold(13));
        bouton.setForeground(new Color(0xDCE8F4));
        bouton.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        bouton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bouton.setRolloverEnabled(true);
        bouton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        bouton.setPreferredSize(new Dimension(214, 42));
        return bouton;
    }

    private void ajouterBoutonNavigation(Entree entree) {
        JButton bouton = creerBoutonSidebar(entree.libelle(), new NavigationIcon(entree.cle()));
        styleBoutonNavigation(bouton, false);
        bouton.addActionListener(e -> naviguerVers(entree.cle()));
        boutonsNavigation.put(entree.cle(), bouton);
        menuActions.add(bouton);
        menuActions.add(Box.createVerticalStrut(4));
    }

    private JPanel creerPiedMenu(SessionManager session) {
        var utilisateur = session.getUtilisateur();
        JPanel pied = new JPanel();
        pied.setOpaque(false);
        pied.setLayout(new BoxLayout(pied, BoxLayout.Y_AXIS));
        pied.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(255, 255, 255, 36)),
                BorderFactory.createEmptyBorder(10, 12, 12, 12)));

        avatarPied.setUtilisateur(utilisateur);
        JPanel carteUser = new JPanel(new BorderLayout(10, 0));
        carteUser.setOpaque(false);
        carteUser.setAlignmentX(LEFT_ALIGNMENT);
        carteUser.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        carteUser.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                naviguerVers("PROFIL");
            }
        });

        JPanel infos = new JPanel();
        infos.setOpaque(false);
        infos.setLayout(new BoxLayout(infos, BoxLayout.Y_AXIS));
        JLabel nom = new JLabel(utilisateur.getNomComplet());
        nom.setFont(UiTypography.bold(13));
        nom.setForeground(Color.WHITE);
        JLabel sousRole = new JLabel((utilisateur.isActif() ? "● En ligne · " : "○ Inactif · ")
                + utilisateur.getRole().getLibelle());
        sousRole.setFont(UiTypography.caption());
        sousRole.setForeground(new Color(0xA7F3D0));
        infos.add(nom);
        infos.add(Box.createVerticalStrut(2));
        infos.add(sousRole);

        carteUser.add(avatarPied, BorderLayout.WEST);
        carteUser.add(infos, BorderLayout.CENTER);

        JButton profil = creerBoutonSidebar("Mon profil & Photo", new NavigationIcon("PROFIL"));
        profil.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        styleBoutonNavigation(profil, false);
        profil.addActionListener(e -> naviguerVers("PROFIL"));
        boutonsNavigation.put("PROFIL", profil);

        JButton btnDeconnexionSide = creerBoutonSidebar("Déconnexion", new NavigationIcon("DECONNEXION"));
        btnDeconnexionSide.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        btnDeconnexionSide.setForeground(new Color(0xFCA5A5));
        btnDeconnexionSide.addActionListener(e -> {
            if (deconnexionEnCours) {
                return;
            }
            deconnexionEnCours = true;
            UserAppearancePrefs.removeListener(ecouteurApparence);
            if (apresDeconnexionRef != null) {
                apresDeconnexionRef.run();
            }
        });

        pied.add(carteUser);
        pied.add(Box.createVerticalStrut(8));
        pied.add(profil);
        pied.add(Box.createVerticalStrut(2));
        pied.add(btnDeconnexionSide);
        return pied;
    }

    /** Refuse les pages absentes du menu courant sans remplacer la carte affichée. */
    public void naviguerVers(String cle) {
        if (deconnexionEnCours || !session.estValide()) {
            return;
        }
        boolean autorise = "PROFIL".equals(cle)
                || entreesVisibles.stream().anyMatch(entree -> entree.cle().equals(cle));
        if (!autorise) {
            if (isShowing()) {
                JOptionPane.showMessageDialog(this,
                        "Accès refusé : vous n'êtes pas autorisé à consulter cet écran.",
                        "Accès refusé", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        pageCourante = cle;
        cartes.show(contenu, cle);
        Runnable refresh = actionsRafraichissement.get(cle);
        if (refresh != null) {
            refresh.run();
        }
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
        if (ma.dentalsoft.ui.i18n.I18nManager.getLangue() != ma.dentalsoft.ui.i18n.I18nManager.Langue.FR) {
            ma.dentalsoft.ui.i18n.I18nManager.translateTree(this);
        }
    }

    public String getPageCourante() {
        return pageCourante;
    }

    private JPanel creerEntete(SessionManager session, Runnable apresDeconnexion) {
        Utilisateur utilisateur = session.getUtilisateur();
        JPanel entete = new JPanel(new BorderLayout(16, 0));
        entete.setBackground(UiColors.SURFACE);
        entete.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.BORDER),
                BorderFactory.createEmptyBorder(10, 20, 10, 18)));

        // Gauche : fil d'Ariane + recherche rapide globale (style maquette)
        JPanel gauche = new JPanel(new BorderLayout(16, 0));
        gauche.setOpaque(false);
        filAriane.setForeground(UiColors.SECONDARY);
        filAriane.setFont(UiTypography.caption());
        gauche.add(filAriane, BorderLayout.WEST);

        JTextField rechercheGlobale = new JTextField(22);
        rechercheGlobale.putClientProperty(
                FlatClientProperties.PLACEHOLDER_TEXT,
                "Rechercher un module (patient, agenda, caisse, profil)…");
        rechercheGlobale.addActionListener(e -> naviguerDepuisRechercheRapide(rechercheGlobale.getText()));
        JPanel wrapSearch = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        wrapSearch.setOpaque(false);
        wrapSearch.add(rechercheGlobale);
        gauche.add(wrapSearch, BorderLayout.CENTER);
        entete.add(gauche, BorderLayout.CENTER);

        // Droite : badge Vue métier + bloc Avatar cliquable + Déconnexion
        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        droite.setOpaque(false);
        String libelleVue = switch (utilisateur.getRole().getCode()) {
            case Role.MEDECIN -> "● Vue Praticien Dentaire";
            case Role.SECRETAIRE -> "● Vue Secrétariat Médical";
            default -> "● Vue Administration";
        };
        StatusBadge badgeVue = new StatusBadge(libelleVue, BadgeStyles.SUCCESS);

        avatarEntete.setUtilisateur(utilisateur);
        JPanel blocProfil = new JPanel(new BorderLayout(8, 0));
        blocProfil.setOpaque(false);
        blocProfil.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        blocProfil.setToolTipText("Ouvrir mon profil et changer ma photo");
        blocProfil.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                naviguerVers("PROFIL");
            }
        });
        String titreNom = utilisateur instanceof Medecin
                ? "Dr. " + utilisateur.getNomComplet()
                : utilisateur.getNomComplet();
        String sousTitre = utilisateur instanceof Medecin med && med.getSpecialite() != null
                ? med.getSpecialite()
                : utilisateur.getRole().getLibelle();
        JLabel identite = new JLabel("<html><b>" + titreNom + "</b><br>"
                + "<font size='2' color='#64748B'>" + sousTitre + "</font></html>");
        identite.setFont(UiTypography.caption());
        identite.setForeground(UiColors.TEXT);
        blocProfil.add(avatarEntete, BorderLayout.WEST);
        blocProfil.add(identite, BorderLayout.CENTER);

        JButton deconnexion = ButtonFactory.create(
                ma.dentalsoft.ui.i18n.I18nManager.get("header.logout"), ButtonStyles.OUTLINED);
        deconnexion.addActionListener(e -> {
            if (deconnexionEnCours) {
                return;
            }
            deconnexionEnCours = true;
            deconnexion.setEnabled(false);
            UserAppearancePrefs.removeListener(ecouteurApparence);
            apresDeconnexion.run();
        });

        // Bouton dédié Mode Anglais (1 clic pour tout convertir en anglais / retour français)
        JButton btnEnglish = ButtonFactory.create(
                ma.dentalsoft.ui.i18n.I18nManager.isEnglish() ? "🌐 Français" : "🌐 English",
                ButtonStyles.OUTLINED);
        btnEnglish.putClientProperty("dentalsoft.i18n.skip", Boolean.TRUE);
        btnEnglish.setToolTipText("Convertir toute l'interface en anglais / Switch full UI to English");

        // Sélecteur de langue (FR / EN / AR + RTL dynamique §6)
        javax.swing.JComboBox<ma.dentalsoft.ui.i18n.I18nManager.Langue> comboLangue =
                new javax.swing.JComboBox<>(ma.dentalsoft.ui.i18n.I18nManager.Langue.values());
        comboLangue.setSelectedItem(ma.dentalsoft.ui.i18n.I18nManager.getLangue());
        comboLangue.setFocusable(false);

        btnEnglish.addActionListener(e -> {
            var nouvelle = ma.dentalsoft.ui.i18n.I18nManager.toggleEnglish();
            comboLangue.setSelectedItem(nouvelle);
            btnEnglish.setText(nouvelle == ma.dentalsoft.ui.i18n.I18nManager.Langue.EN
                    ? "🌐 Français" : "🌐 English");
            appliquerLangueNavigation(deconnexion);
        });

        comboLangue.addActionListener(e -> {
            var sel = (ma.dentalsoft.ui.i18n.I18nManager.Langue) comboLangue.getSelectedItem();
            if (sel != null) {
                ma.dentalsoft.ui.i18n.I18nManager.setLangue(sel);
                btnEnglish.setText(sel == ma.dentalsoft.ui.i18n.I18nManager.Langue.EN
                        ? "🌐 Français" : "🌐 English");
                appliquerLangueNavigation(deconnexion);
            }
        });

        // Bascule Thème Clair / Sombre (synchronisée Swing + JavaFX §6)
        boolean modeSombreInit = UserAppearancePrefs.getThemeMode(utilisateur.getLogin())
                == UserAppearancePrefs.ThemeMode.SOMBRE;
        JButton btnTheme = ButtonFactory.create(
                modeSombreInit ? "☀ " + ma.dentalsoft.ui.i18n.I18nManager.get("header.theme_light")
                        : "🌙 " + ma.dentalsoft.ui.i18n.I18nManager.get("header.theme_dark"),
                ButtonStyles.OUTLINED);
        btnTheme.putClientProperty("dentalsoft.i18n.skip", Boolean.TRUE);
        btnTheme.addActionListener(e -> {
            var actuel = UserAppearancePrefs.getThemeMode(utilisateur.getLogin());
            var suivant = actuel == UserAppearancePrefs.ThemeMode.SOMBRE
                    ? UserAppearancePrefs.ThemeMode.CLAIR
                    : UserAppearancePrefs.ThemeMode.SOMBRE;
            UserAppearancePrefs.setThemeMode(utilisateur.getLogin(), suivant);
            btnTheme.setText(suivant == UserAppearancePrefs.ThemeMode.SOMBRE
                    ? "☀ " + ma.dentalsoft.ui.i18n.I18nManager.get("header.theme_light")
                    : "🌙 " + ma.dentalsoft.ui.i18n.I18nManager.get("header.theme_dark"));
        });

        droite.add(btnEnglish);
        droite.add(comboLangue);
        droite.add(btnTheme);
        droite.add(badgeVue);
        droite.add(blocProfil);
        droite.add(deconnexion);
        entete.add(droite, BorderLayout.EAST);
        return entete;
    }

    private void naviguerDepuisRechercheRapide(String saisie) {
        if (saisie == null || saisie.isBlank()) {
            return;
        }
        String q = saisie.trim().toLowerCase();
        if (q.contains("profil") || q.contains("photo") || q.contains("theme")) {
            naviguerVers("PROFIL");
            return;
        }
        for (Entree e : entreesVisibles) {
            if (e.libelle().toLowerCase().contains(q) || e.cle().toLowerCase().contains(q)) {
                naviguerVers(e.cle());
                return;
            }
        }
    }

    private void styleBoutonNavigation(JButton bouton, boolean actif) {
        bouton.putClientProperty("dentalsoft.nav.active", actif);
        bouton.setForeground(actif ? Color.WHITE : new Color(0xD8E6F2));
        bouton.setFont(actif ? UiTypography.bold(13) : UiTypography.body());
        bouton.repaint();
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
                    case "ROLES", "PARAMETRES" -> {
                        g2.drawOval(x + 3, y + 3, 11, 11);
                        g2.drawOval(x + 6, y + 6, 5, 5);
                    }
                    case "MESSAGES" -> {
                        g2.drawRoundRect(x + 2, y + 4, 13, 10, 2, 2);
                        g2.drawLine(x + 2, y + 5, x + 8, y + 10);
                        g2.drawLine(x + 15, y + 5, x + 8, y + 10);
                    }
                    case "RAPPORTS" -> {
                        g2.drawLine(x + 4, y + 13, x + 4, y + 9);
                        g2.drawLine(x + 8, y + 13, x + 8, y + 5);
                        g2.drawLine(x + 12, y + 13, x + 12, y + 7);
                    }
                    case "MEDECINS" -> {
                        g2.drawOval(x + 5, y + 1, 7, 7);
                        g2.drawArc(x + 2, y + 8, 13, 9, 0, 180);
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
            case "ACCUEIL" -> securise(() -> {
                DashboardPanel panel = new DashboardPanel(
                        session, statistiqueController, notificationController, this::naviguerVers);
                actionsRafraichissement.put("ACCUEIL", panel::rafraichir);
                return panel;
            });
            case "MEDECINS" -> securise(() -> new MedecinsPanel(() -> naviguerVers("UTILISATEURS")));
            case "RAPPORTS" -> securise(RapportsPanel::new);
            case "MESSAGES" -> securise(() -> new MessagesPanel(session, this::mettreAJourBadgeMessages));
            case "PARAMETRES" -> securise(() -> new ParametresSystemePanel(session, () -> naviguerVers("PROFIL")));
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
                    : new PatientPanel(patientController, this::naviguerVers);
            case "RDV" -> rendezVousController == null
                    ? texteCentre("Module « Rendez-vous » indisponible.")
                    : securise(() -> {
                        RendezVousPanel panel = new RendezVousPanel(
                                rendezVousController, session, medecinId, () -> naviguerVers("AGENDA"));
                        actionsRafraichissement.put("RDV", panel::rafraichir);
                        return panel;
                    });
            case "AGENDA" -> agendaController == null
                    ? texteCentre("Module « Agenda » indisponible.")
                    : securise(() -> {
                        AgendaPanel panel = new AgendaPanel(
                                agendaController, indisponibiliteController, session, medecinId);
                        actionsRafraichissement.put("AGENDA", panel::chargerDonneesAgenda);
                        return panel;
                    });
            case "CABINETS" -> securise(() -> {
                var ctx = ma.dentalsoft.config.ApplicationContext.getInstance();
                return new CabinetsPanel(
                        new ma.dentalsoft.ui.controllers.CabinetController(
                                ctx.getBean(ma.dentalsoft.service.api.CabinetService.class)),
                        ctx.getBean(ma.dentalsoft.service.api.UtilisateurService.class));
            });
            case "FILE_ATTENTE" -> securise(() -> {
                var faService = new ma.dentalsoft.service.impl.FileAttenteServiceImpl(
                        new ma.dentalsoft.repository.impl.jdbc_mysql.JdbcFileAttenteRepository(),
                        new ma.dentalsoft.repository.impl.jdbc_mysql.JdbcCabinetRepository(),
                        new ma.dentalsoft.repository.impl.jdbc_mysql.JdbcNotificationRepository());
                var faPanel = new FileAttentePanel(
                        new ma.dentalsoft.ui.controllers.FileAttenteController(faService), session);
                actionsRafraichissement.put("FILE_ATTENTE", faPanel::rafraichir);
                return faPanel;
            });
            case "SITUATION_FINANCIERE" -> securise(() -> {
                var sfPanel = new SituationFinancierePanel(new SituationFinanciereController(), session);
                actionsRafraichissement.put("SITUATION_FINANCIERE", () -> sfPanel.chargerSituations(null));
                return sfPanel;
            });
            case "CAISSE" -> (factureController == null || caisseController == null)
                    ? texteCentre("Module « Caisse » indisponible.")
                    : securise(() -> creerEspaceCaisse(factureController, caisseController));
            case "DOSSIER_CLINIQUE" -> patientController == null
                    ? texteCentre("Module « Dossier médical » indisponible.")
                    : securise(() -> new DossierCliniquePanel(session, patientController));
            case "APROPOS" -> new AProposPanel();
            default -> texteCentre("Module « " + entree.libelle() + " » : à venir.");
        };
    }

    private JComponent creerEspaceCaisse(
            FactureController factureController, CaisseController caisseController) {
        var onglets = new JTabbedPane();

        var facturePanel = new FacturePanel(factureController);
        var paiementPanel = new PaiementPanel(caisseController);
        var caissePanel = new CaissePanel(caisseController);

        onglets.addTab("Facturation", facturePanel);
        onglets.addTab("Paiements", paiementPanel);
        onglets.addTab("Caisse & Rapports", caissePanel);

        onglets.addChangeListener(e -> {
            var selection = onglets.getSelectedComponent();
            if (selection == paiementPanel) {
                paiementPanel.chargerFactures(null);
            } else if (selection == caissePanel) {
                caissePanel.chargerSynthese();
            }
        });
        return onglets;
    }

    private void appliquerLangueNavigation(JButton btnDeconnexion) {
        if (btnDeconnexion != null) {
            btnDeconnexion.setText(ma.dentalsoft.ui.i18n.I18nManager.get("header.logout"));
        }
        ma.dentalsoft.ui.i18n.I18nManager.translateTree(this);
    }

    private void rafraichirBadgeMessages() {
        Long uid = session.getUtilisateur() == null ? null : session.getUtilisateur().getIdUtilisateur();
        mettreAJourBadgeMessages(MessagesPanel.compterNonLus(uid));
    }

    private void mettreAJourBadgeMessages(int nonLus) {
        JButton btn = boutonsNavigation.get("MESSAGES");
        if (btn != null) {
            btn.setText(nonLus > 0 ? "Messages  (" + nonLus + ")" : "Messages");
        }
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