package ma.dentalsoft.ui.views;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.WindowEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.shared.AuthentificationException;
import ma.dentalsoft.shared.RepositoryException;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.PillButton;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.forms.FormFieldPanel;
import ma.dentalsoft.ui.controllers.LoginController;
import ma.dentalsoft.ui.i18n.I18nManager;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTheme;
import ma.dentalsoft.ui.theme.UiTypography;
import ma.dentalsoft.ui.theme.UserAppearancePrefs;

/**
 * Écran de connexion moderne DentalSoft — harmonisé avec le thème Navy + Teal
 * et les cartes arrondies douces de la salle d'attente.
 */
public final class LoginPanel extends JPanel {

    private static final Logger LOGGER = Logger.getLogger(LoginPanel.class.getName());
    private static final String LIBELLE_CONNEXION = "Se connecter";
    private static final String LIBELLE_REESSAYER = "Réessayer";
    private static final String ERREUR_AUTHENTIFICATION = "Identifiant ou mot de passe incorrect.";
    private static final Color ERROR = UiColors.DANGER;
    private static final Color ERROR_BACKGROUND = new Color(0xFEF2F2);

    private final LoginController controller;
    private final Runnable apresConnexion;
    private final JTextField champLogin = new JTextField(22);
    private final JPasswordField champMotDePasse = new JPasswordField(22);
    private final PillButton boutonConnexion = new PillButton(LIBELLE_CONNEXION + "  →", PillButton.Style.TEAL_PRIMARY);
    private final PillButton boutonQuitter = new PillButton("Quitter", PillButton.Style.OUTLINED);
    private final JButton boutonOeil = creerBoutonOeil();
    private final RoundedPanel bandeauErreur = new RoundedPanel(
            new BorderLayout(10, 0), ERROR_BACKGROUND, new Color(0xFECACA), 12);
    private final JLabel titreErreur = new JLabel();
    private final JLabel messageErreur = new JLabel();

    public LoginPanel(LoginController controller, Runnable apresConnexion) {
        this(controller, apresConnexion, null);
    }

    public LoginPanel(LoginController controller, Runnable apresConnexion, String messageInitial) {
        this.controller = controller;
        this.apresConnexion = apresConnexion;
        construire();
        if (messageInitial == null || messageInitial.isBlank()) {
            cacherErreur();
        } else {
            afficherErreur("Session expirée", messageInitial);
        }
    }

    private void construire() {
        setLayout(new GridBagLayout());
        setBackground(UiColors.BACKGROUND);
        add(creerPanneauHero(), contrainteColonne(0, 0.50));
        add(creerZoneConnexion(), contrainteColonne(1, 0.50));

        boutonConnexion.addActionListener(e -> seConnecter());
        boutonQuitter.addActionListener(e -> quitter());
        boutonOeil.addActionListener(e -> basculerVisibiliteMotDePasse());
        champMotDePasse.addActionListener(e -> seConnecter());
        champLogin.addActionListener(e -> champMotDePasse.requestFocusInWindow());
    }

    /** Panneau gauche Navy → Teal inspiré de la carte Hero de File d'attente. */
    private JPanel creerPanneauHero() {
        JPanel hero = new JPanel(new BorderLayout(0, 18)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int w = getWidth();
                    int h = getHeight();
                    g2.setPaint(new GradientPaint(0, 0, new Color(0x0B2D52), w, h, new Color(0x147E87)));
                    g2.fillRect(0, 0, w, h);

                    // Cercles décoratifs doux en arrière-plan
                    g2.setColor(new Color(255, 255, 255, 14));
                    g2.fillOval(w - 220, -90, 320, 320);
                    g2.setColor(new Color(45, 212, 191, 22));
                    g2.fillOval(-110, h - 220, 300, 300);
                } finally {
                    g2.dispose();
                }
            }
        };
        hero.putClientProperty(UiTheme.KEY_THEME_SKIP, Boolean.TRUE);
        hero.setOpaque(false);
        hero.setBorder(BorderFactory.createEmptyBorder(28, 34, 24, 34));
        hero.setPreferredSize(new Dimension(480, 0));
        hero.setMinimumSize(new Dimension(300, 0));

        // Haut : Badge Cabinet + sélecteur de langue FR / EN / AR
        JPanel haut = new JPanel(new BorderLayout(10, 0));
        haut.setOpaque(false);

        JLabel badgeCabinet = new JLabel("●  Cabinet YOU SMILE · Casablanca") {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(255, 255, 255, 28));
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        badgeCabinet.setOpaque(false);
        badgeCabinet.setForeground(new Color(0xE0F2FE));
        badgeCabinet.setFont(UiTypography.bold(11));
        badgeCabinet.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));

        JComboBox<I18nManager.Langue> comboLangue = new JComboBox<>(I18nManager.Langue.values());
        comboLangue.putClientProperty("dentalsoft.i18n.skip", Boolean.TRUE);
        comboLangue.setSelectedItem(I18nManager.getLangue());
        comboLangue.setFocusable(false);
        comboLangue.addActionListener(e -> {
            var sel = (I18nManager.Langue) comboLangue.getSelectedItem();
            if (sel != null) {
                I18nManager.setLangue(sel);
            }
        });

        haut.add(badgeCabinet, BorderLayout.WEST);
        haut.add(comboLangue, BorderLayout.EAST);

        // Centre : Emblème dent vectoriel + Titre + Accroche + 3 puces modules
        JPanel centre = new JPanel();
        centre.setOpaque(false);
        centre.setLayout(new BoxLayout(centre, BoxLayout.Y_AXIS));
        centre.add(Box.createVerticalGlue());

        DentEmblem emblem = new DentEmblem();
        emblem.setAlignmentX(CENTER_ALIGNMENT);
        centre.add(emblem);
        centre.add(Box.createVerticalStrut(18));

        JLabel nomApp = new JLabel("DentalSoft", SwingConstants.CENTER);
        nomApp.putClientProperty("dentalsoft.i18n.skip", Boolean.TRUE);
        nomApp.setForeground(Color.WHITE);
        nomApp.setFont(new Font(UiTypography.pageTitle().getFamily(), Font.BOLD, 30));
        nomApp.setAlignmentX(CENTER_ALIGNMENT);
        centre.add(nomApp);
        centre.add(Box.createVerticalStrut(4));

        JLabel sousTitre = new JLabel("Cabinet Management Suite", SwingConstants.CENTER);
        sousTitre.setForeground(new Color(0x99F6E4));
        sousTitre.setFont(UiTypography.bold(13));
        sousTitre.setAlignmentX(CENTER_ALIGNMENT);
        centre.add(sousTitre);
        centre.add(Box.createVerticalStrut(20));

        JLabel accroche = new JLabel(
                "<html><div style='text-align:center;line-height:1.5'>Pilotez votre cabinet dentaire avec clarté :<br>"
                        + "agenda intelligent, salle d'attente temps réel,<br>"
                        + "dossiers médicaux et caisse unifiée.</div></html>", SwingConstants.CENTER);
        accroche.setForeground(new Color(0xE2EEFA));
        accroche.setFont(UiTypography.body());
        accroche.setAlignmentX(CENTER_ALIGNMENT);
        centre.add(accroche);
        centre.add(Box.createVerticalStrut(24));

        JPanel puces = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        puces.setOpaque(false);
        puces.add(creerPuceHero("Agenda & RDV"));
        puces.add(creerPuceHero("File d'attente"));
        puces.add(creerPuceHero("Dossiers & Caisse"));
        centre.add(puces);
        centre.add(Box.createVerticalGlue());

        // Pied discret
        JPanel pied = new JPanel(new BorderLayout());
        pied.setOpaque(false);
        pied.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(255, 255, 255, 36)),
                BorderFactory.createEmptyBorder(10, 0, 0, 0)));
        JLabel sec = new JLabel("●  Accès praticiens & secrétariat sécurisé");
        sec.setForeground(new Color(0xCBDCEB));
        sec.setFont(UiTypography.caption());
        pied.add(sec, BorderLayout.WEST);

        hero.add(haut, BorderLayout.NORTH);
        hero.add(centre, BorderLayout.CENTER);
        hero.add(pied, BorderLayout.SOUTH);
        return hero;
    }

    private JLabel creerPuceHero(String texte) {
        JLabel lbl = new JLabel("✓  " + texte) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(255, 255, 255, 24));
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
                    g2.setColor(new Color(153, 246, 228, 70));
                    g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1f, getHeight() - 1f, getHeight(), getHeight()));
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        lbl.setOpaque(false);
        lbl.setForeground(Color.WHITE);
        lbl.setFont(UiTypography.bold(11));
        lbl.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        return lbl;
    }

    /** Zone droite épurée contenant le bouton thème clair/sombre et la carte de connexion centrée. */
    private JPanel creerZoneConnexion() {
        JPanel zone = new JPanel(new BorderLayout(0, 8));
        zone.setBackground(UiColors.BACKGROUND);
        zone.setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        zone.setMinimumSize(new Dimension(360, 0));

        JButton btnTheme = ButtonFactory.create(UiTheme.isDarkMode() ? "☀" : "🌙", ButtonStyles.OUTLINED);
        btnTheme.putClientProperty("dentalsoft.i18n.skip", Boolean.TRUE);
        btnTheme.setToolTipText("Changer de thème clair / sombre");
        btnTheme.setMargin(new java.awt.Insets(4, 8, 4, 8));
        btnTheme.addActionListener(e -> {
            var suivant = UiTheme.isDarkMode()
                    ? UserAppearancePrefs.ThemeMode.CLAIR
                    : UserAppearancePrefs.ThemeMode.SOMBRE;
            UiTheme.applyAppearance(suivant, UserAppearancePrefs.Densite.CONFORT, 100);
            btnTheme.setText(suivant == UserAppearancePrefs.ThemeMode.SOMBRE ? "☀" : "🌙");
            UiTheme.applyThemeToTree(LoginPanel.this);
            LoginPanel.this.revalidate();
            LoginPanel.this.repaint();
        });
        JPanel barreHaut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        barreHaut.setOpaque(false);
        barreHaut.add(btnTheme);
        zone.add(barreHaut, BorderLayout.NORTH);

        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        centre.add(creerCarteConnexion());
        zone.add(centre, BorderLayout.CENTER);

        JLabel copyright = new JLabel("© DentalSoft · Portail clinique sécurisé", SwingConstants.CENTER);
        copyright.setForeground(UiColors.SECONDARY);
        copyright.setFont(UiTypography.caption());
        zone.add(copyright, BorderLayout.SOUTH);
        return zone;
    }

    private JPanel creerCarteConnexion() {
        CardPanel carte = new CardPanel(new BorderLayout(0, 18), 28, 18) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(430, Math.max(420, d.height));
            }
        };
        carte.add(creerEnteteConnexion(), BorderLayout.NORTH);
        carte.add(creerFormulaire(), BorderLayout.CENTER);
        carte.add(creerActions(), BorderLayout.SOUTH);
        return carte;
    }

    private JPanel creerEnteteConnexion() {
        JPanel entete = new JPanel();
        entete.setOpaque(false);
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));

        JLabel badge = new JLabel("ESPACE PROFESSIONNEL");
        badge.setForeground(UiColors.ACCENT);
        badge.setFont(UiTypography.bold(11));
        badge.setAlignmentX(LEFT_ALIGNMENT);

        JLabel titre = new JLabel("Connexion à DentalSoft");
        titre.setForeground(new Color(0x0F3559));
        titre.setFont(new Font(UiTypography.pageTitle().getFamily(), Font.BOLD, 22));
        titre.setAlignmentX(LEFT_ALIGNMENT);

        JLabel aide = new JLabel("Veuillez renseigner vos accès pour ouvrir votre session.");
        aide.setForeground(UiColors.SECONDARY);
        aide.setFont(UiTypography.caption());
        aide.setAlignmentX(LEFT_ALIGNMENT);

        entete.add(badge);
        entete.add(Box.createVerticalStrut(4));
        entete.add(titre);
        entete.add(Box.createVerticalStrut(6));
        entete.add(aide);
        return entete;
    }

    private JPanel creerFormulaire() {
        JPanel formulaire = new JPanel();
        formulaire.setOpaque(false);
        formulaire.setLayout(new BoxLayout(formulaire, BoxLayout.Y_AXIS));

        bandeauErreur.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        bandeauErreur.setAlignmentX(LEFT_ALIGNMENT);
        bandeauErreur.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        bandeauErreur.setVisible(false);
        JLabel iconeErreur = new JLabel("!");
        iconeErreur.setForeground(ERROR);
        iconeErreur.setFont(UiTypography.bold(14));
        JPanel contenuErreur = new JPanel();
        contenuErreur.setOpaque(false);
        contenuErreur.setLayout(new BoxLayout(contenuErreur, BoxLayout.Y_AXIS));
        titreErreur.setForeground(ERROR);
        titreErreur.setFont(UiTypography.bold(12));
        messageErreur.setForeground(new Color(0x7A271A));
        messageErreur.setFont(UiTypography.caption());
        contenuErreur.add(titreErreur);
        contenuErreur.add(Box.createVerticalStrut(2));
        contenuErreur.add(messageErreur);
        bandeauErreur.add(iconeErreur, BorderLayout.WEST);
        bandeauErreur.add(contenuErreur, BorderLayout.CENTER);

        styliserChamp(champLogin, "Ex. dr.alami ou secretaire");
        styliserChamp(champMotDePasse, "Votre mot de passe");

        FormFieldPanel login = new FormFieldPanel("IDENTIFIANT OU EMAIL PROFESSIONNEL", champLogin, false);
        login.setAlignmentX(LEFT_ALIGNMENT);
        JPanel controleMotDePasse = new JPanel(new BorderLayout(6, 0));
        controleMotDePasse.setOpaque(false);
        controleMotDePasse.add(champMotDePasse, BorderLayout.CENTER);
        controleMotDePasse.add(boutonOeil, BorderLayout.EAST);
        FormFieldPanel motDePasse = new FormFieldPanel("MOT DE PASSE", controleMotDePasse, false);
        motDePasse.setAlignmentX(LEFT_ALIGNMENT);

        formulaire.add(bandeauErreur);
        formulaire.add(Box.createVerticalStrut(10));
        formulaire.add(login);
        formulaire.add(Box.createVerticalStrut(14));
        formulaire.add(motDePasse);
        return formulaire;
    }

    private JPanel creerActions() {
        JPanel actions = new JPanel(new BorderLayout(0, 14));
        actions.setOpaque(false);

        boutonConnexion.setFont(UiTypography.bold(14));
        boutonConnexion.setPreferredSize(new Dimension(180, 44));
        actions.add(boutonConnexion, BorderLayout.NORTH);

        JPanel piedCarte = new JPanel(new BorderLayout(8, 0));
        piedCarte.setOpaque(false);
        piedCarte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiColors.BORDER),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)));
        JLabel aide = new JLabel("Nouveau praticien ? Contactez l'administrateur.");
        aide.setForeground(UiColors.SECONDARY);
        aide.setFont(UiTypography.caption());
        boutonQuitter.setPreferredSize(new Dimension(92, 34));
        piedCarte.add(aide, BorderLayout.CENTER);
        piedCarte.add(boutonQuitter, BorderLayout.EAST);
        actions.add(piedCarte, BorderLayout.SOUTH);
        return actions;
    }

    private void seConnecter() {
        String login = champLogin.getText().trim();
        String motDePasse = new String(champMotDePasse.getPassword());
        if (login.isEmpty() || motDePasse.isEmpty()) {
            afficherErreur("Échec d'authentification",
                    "Veuillez saisir votre identifiant et votre mot de passe.");
            return;
        }

        cacherErreur();
        definirChargement(true);
        new SwingWorker<Utilisateur, Void>() {
            @Override
            protected Utilisateur doInBackground() {
                return controller.connecter(login, motDePasse);
            }

            @Override
            protected void done() {
                try {
                    get();
                    champMotDePasse.setText("");
                    apresConnexion.run();
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (cause instanceof AuthentificationException) {
                        afficherErreur("Échec d'authentification", ERREUR_AUTHENTIFICATION);
                        boutonConnexion.setText(LIBELLE_CONNEXION + "  →");
                        champMotDePasse.selectAll();
                        champMotDePasse.requestFocusInWindow();
                    } else if (cause instanceof RepositoryException
                            || cause instanceof IllegalStateException) {
                        LOGGER.warning("Échec technique pendant la tentative de connexion.");
                        afficherErreur("Base de données indisponible",
                                "Vérifiez que MySQL est démarré, puis réessayez.");
                        boutonConnexion.setText(LIBELLE_REESSAYER);
                    } else {
                        LOGGER.warning("Erreur inattendue pendant la tentative de connexion.");
                        afficherErreur("Connexion impossible", "Veuillez réessayer.");
                        boutonConnexion.setText(LIBELLE_REESSAYER);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Connexion interrompue", "Veuillez réessayer.");
                    boutonConnexion.setText(LIBELLE_CONNEXION + "  →");
                } catch (RuntimeException e) {
                    LOGGER.log(Level.SEVERE, "Impossible d'ouvrir l'espace après connexion.", e);
                    afficherErreur("Ouverture impossible",
                            "La connexion a réussi, mais l'espace utilisateur ne peut pas être ouvert.");
                    boutonConnexion.setText(LIBELLE_REESSAYER);
                } finally {
                    definirChargement(false);
                }
            }
        }.execute();
    }

    private static void styliserChamp(JTextField champ, String placeholder) {
        champ.setFont(UiTypography.body());
        champ.setForeground(UiColors.TEXT);
        champ.setBackground(Color.WHITE);
        champ.setPreferredSize(new Dimension(120, 40));
        champ.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
    }

    private static JButton creerBoutonOeil() {
        JButton b = new JButton("◉");
        b.putClientProperty("dentalsoft.i18n.skip", Boolean.TRUE);
        b.setToolTipText("Afficher / masquer le mot de passe");
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(42, 40));
        return b;
    }

    private GridBagConstraints contrainteColonne(int x, double poids) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = x;
        gbc.gridy = 0;
        gbc.weightx = poids;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        return gbc;
    }

    private void basculerVisibiliteMotDePasse() {
        boolean masquer = champMotDePasse.getEchoChar() == 0;
        champMotDePasse.setEchoChar(masquer ? '\u2022' : (char) 0);
    }

    private void quitter() {
        Window fenetre = javax.swing.SwingUtilities.getWindowAncestor(this);
        if (fenetre != null) {
            fenetre.dispatchEvent(new WindowEvent(fenetre, WindowEvent.WINDOW_CLOSING));
        }
    }

    private void afficherErreur(String titre, String texte) {
        titreErreur.setText(titre);
        messageErreur.setText("<html>" + texte + "</html>");
        bandeauErreur.setVisible(true);
        revalidate();
        repaint();
    }

    private void cacherErreur() {
        bandeauErreur.setVisible(false);
        titreErreur.setText("");
        messageErreur.setText("");
        revalidate();
        repaint();
    }

    private void definirChargement(boolean enCours) {
        champLogin.setEnabled(!enCours);
        champMotDePasse.setEnabled(!enCours);
        boutonOeil.setEnabled(!enCours);
        boutonQuitter.setEnabled(!enCours);
        boutonConnexion.setEnabled(!enCours);
        if (enCours) {
            boutonConnexion.setText("Connexion en cours…");
        }
    }

    private static final class RoundedPanel extends JPanel {
        private final Color background;
        private final Color outline;
        private final int radius;

        private RoundedPanel(java.awt.LayoutManager layout, Color background, Color outline, int radius) {
            super(layout);
            this.background = background;
            this.outline = outline;
            this.radius = radius;
            setOpaque(false);
            putClientProperty(UiTheme.KEY_THEME_SKIP, Boolean.TRUE);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(background);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
                g2.setColor(outline);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            } finally {
                g2.dispose();
            }
            super.paintComponent(graphics);
        }
    }

    /** Emblème dent vectoriel lumineux inspiré du style File d'attente. */
    private static final class DentEmblem extends JPanel {
        private DentEmblem() {
            setOpaque(false);
            setPreferredSize(new Dimension(108, 108));
            setMaximumSize(new Dimension(108, 108));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 26));
                g2.fillOval(4, 4, 100, 100);
                g2.setColor(new Color(45, 212, 191, 130));
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(4, 4, 100, 100);

                double x = 25, y = 24, s = 58;
                Path2D p = new Path2D.Double();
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
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(p);
            } finally {
                g2.dispose();
            }
        }
    }
}
