package ma.dentalsoft.ui.views;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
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
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.forms.FormFieldPanel;
import ma.dentalsoft.ui.controllers.LoginController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

/** Écran de connexion au cabinet. */
public final class LoginPanel extends JPanel {

    private static final Logger LOGGER = Logger.getLogger(LoginPanel.class.getName());
    private static final String LIBELLE_CONNEXION = "Se connecter";
    private static final String LIBELLE_REESSAYER = "Réessayer";
    private static final String ERREUR_AUTHENTIFICATION =
            "Identifiant ou mot de passe incorrect.";
    private static final Color ERROR = new Color(0xB42318);
    private static final Color ERROR_BACKGROUND = new Color(0xFEF0EF);

    private final LoginController controller;
    private final Runnable apresConnexion;
    private final JTextField champLogin = new JTextField(22);
    private final JPasswordField champMotDePasse = new JPasswordField(22);
    private final JButton boutonConnexion = boutonAccent(LIBELLE_CONNEXION);
    private final JButton boutonQuitter = ButtonFactory.create("Quitter", ButtonStyles.OUTLINED);
    private final JButton boutonOeil = boutonIcone("\u25c9", "Afficher le mot de passe");
    private final RoundedPanel bandeauErreur = new RoundedPanel(
            new BorderLayout(10, 0), ERROR_BACKGROUND, new Color(0xF5C7C4), 10);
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
        add(creerPanneauMarque(), contrainteColonne(0, 0.53));
        add(creerZoneConnexion(), contrainteColonne(1, 0.47));

        boutonConnexion.addActionListener(e -> seConnecter());
        boutonQuitter.addActionListener(e -> quitter());
        boutonOeil.addActionListener(e -> basculerVisibiliteMotDePasse());
        champMotDePasse.addActionListener(e -> seConnecter());
        champLogin.addActionListener(e -> champMotDePasse.requestFocusInWindow());
    }

    private JPanel creerPanneauMarque() {
        JPanel marque = new JPanel(new BorderLayout(0, 16));
        marque.setBackground(UiColors.PRIMARY);
        marque.setBorder(BorderFactory.createEmptyBorder(24, 28, 20, 26));
        marque.setPreferredSize(new Dimension(500, 0));
        marque.setMinimumSize(new Dimension(270, 0));

        JPanel identite = new JPanel(new BorderLayout(12, 0));
        identite.setOpaque(false);
        DentLogo logo = new DentLogo();
        logo.setPreferredSize(new Dimension(36, 36));
        identite.add(logo, BorderLayout.WEST);

        JPanel marqueTexte = new JPanel();
        marqueTexte.setOpaque(false);
        marqueTexte.setLayout(new BoxLayout(marqueTexte, BoxLayout.Y_AXIS));
        JLabel nom = new JLabel("DentalSoft");
        nom.setForeground(Color.WHITE);
        nom.setFont(UiTypography.bold(15));
        JLabel slogan = new JLabel("Cabinet Management Suite");
        slogan.setForeground(new Color(0xD4E1EC));
        slogan.setFont(UiTypography.caption());
        marqueTexte.add(nom);
        marqueTexte.add(Box.createVerticalStrut(2));
        marqueTexte.add(slogan);
        identite.add(marqueTexte, BorderLayout.CENTER);

        JLabel acces = new JLabel("●  Accès praticiens & collaborateurs");
        acces.setOpaque(true);
        acces.setBackground(new Color(0x37658A));
        acces.setForeground(Color.WHITE);
        acces.setFont(UiTypography.caption());
        acces.setBorder(BorderFactory.createEmptyBorder(6, 9, 6, 9));
        acces.setHorizontalAlignment(SwingConstants.CENTER);
        JButton btnEnglishLogin = ButtonFactory.create(
                ma.dentalsoft.ui.i18n.I18nManager.isEnglish() ? "🌐 Français" : "🌐 English",
                ButtonStyles.OUTLINED);
        btnEnglishLogin.putClientProperty("dentalsoft.i18n.skip", Boolean.TRUE);
        btnEnglishLogin.setForeground(Color.WHITE);
        btnEnglishLogin.addActionListener(e -> {
            var nouvelle = ma.dentalsoft.ui.i18n.I18nManager.toggleEnglish();
            btnEnglishLogin.setText(nouvelle == ma.dentalsoft.ui.i18n.I18nManager.Langue.EN
                    ? "🌐 Français" : "🌐 English");
            ma.dentalsoft.ui.i18n.I18nManager.translateTree(LoginPanel.this);
        });
        JPanel droiteIdentite = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 6, 0));
        droiteIdentite.setOpaque(false);
        droiteIdentite.add(btnEnglishLogin);
        droiteIdentite.add(acces);
        identite.add(droiteIdentite, BorderLayout.EAST);

        JPanel centre = new JPanel();
        centre.setOpaque(false);
        centre.setLayout(new BoxLayout(centre, BoxLayout.Y_AXIS));
        DentIllustration illustration = new DentIllustration();
        illustration.setAlignmentX(CENTER_ALIGNMENT);
        centre.add(illustration);
        centre.add(Box.createVerticalStrut(18));
        JLabel accroche = new JLabel(
                "<html><div style='text-align:center'>« Gérez votre cabinet en toute<br>"
                        + "sérénité »</div></html>", SwingConstants.CENTER);
        accroche.setForeground(Color.WHITE);
        accroche.setFont(UiTypography.bold(22));
        accroche.setAlignmentX(CENTER_ALIGNMENT);
        JLabel description = new JLabel(
                "<html><div style='text-align:center'>Dossiers médicaux conformes, "
                        + "télétransmission simplifiée et<br>"
                        + "agenda clinique intelligent pour les professionnels "
                        + "dentaires au<br>Maroc.</div></html>", SwingConstants.CENTER);
        description.setForeground(new Color(0xE0EAF2));
        description.setFont(UiTypography.caption());
        description.setAlignmentX(CENTER_ALIGNMENT);
        centre.add(accroche);
        centre.add(Box.createVerticalStrut(12));
        centre.add(description);

        JPanel pied = new JPanel(new BorderLayout());
        pied.setOpaque(false);
        pied.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0x426B8D)));
        JLabel securite = new JLabel("●  Conforme CNDP · Accès sécurisé");
        securite.setForeground(new Color(0xD4E1EC));
        securite.setFont(UiTypography.caption());
        JLabel version = new JLabel("DentalSoft");
        version.setForeground(new Color(0xD4E1EC));
        version.setFont(UiTypography.caption());
        pied.add(securite, BorderLayout.WEST);
        pied.add(version, BorderLayout.EAST);

        marque.add(identite, BorderLayout.NORTH);
        marque.add(centre, BorderLayout.CENTER);
        marque.add(pied, BorderLayout.SOUTH);
        return marque;
    }

    private JPanel creerZoneConnexion() {
        JPanel zone = new JPanel(new BorderLayout(0, 8));
        zone.setBackground(UiColors.BACKGROUND);
        zone.setBorder(BorderFactory.createEmptyBorder(16, 22, 16, 22));
        zone.setMinimumSize(new Dimension(330, 0));
        zone.add(creerBandeauHaut(), BorderLayout.NORTH);
        JPanel centre = new JPanel(new GridBagLayout());
        centre.setOpaque(false);
        centre.add(creerCarteConnexion());
        zone.add(centre, BorderLayout.CENTER);
        zone.add(creerPiedZone(), BorderLayout.SOUTH);
        return zone;
    }

    private JPanel creerBandeauHaut() {
        JPanel bandeau = new JPanel(new BorderLayout());
        bandeau.setOpaque(false);
        bandeau.setBorder(BorderFactory.createEmptyBorder(3, 0, 8, 0));
        JLabel statut = new JLabel("●  Portail professionnel sécurisé");
        statut.setForeground(UiColors.SECONDARY);
        statut.setFont(UiTypography.caption());
        JLabel labelSecurite = new JLabel("ACCÈS SÉCURISÉ");
        labelSecurite.setForeground(UiColors.SECONDARY);
        labelSecurite.setFont(UiTypography.bold(10));
        bandeau.add(statut, BorderLayout.WEST);
        bandeau.add(labelSecurite, BorderLayout.EAST);
        return bandeau;
    }

    private JPanel creerCarteConnexion() {
        CardPanel carte = M1UiStyling.glassCard(new BorderLayout(0, 15), 22, 12);
        carte.add(creerEnteteConnexion(), BorderLayout.NORTH);
        carte.add(creerFormulaire(), BorderLayout.CENTER);
        carte.add(creerActions(), BorderLayout.SOUTH);
        carte.setPreferredSize(new Dimension(450, 480));
        return carte;
    }

    private JPanel creerEnteteConnexion() {
        JPanel entete = new JPanel();
        entete.setOpaque(false);
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        DentLogo logo = new DentLogo();
        logo.setPreferredSize(new Dimension(24, 24));
        logo.setMaximumSize(new Dimension(24, 24));
        logo.setAlignmentX(LEFT_ALIGNMENT);
        JLabel titre = new JLabel("Connexion à DentalSoft");
        titre.setForeground(UiColors.TEXT);
        titre.setFont(UiTypography.bold(19));
        titre.setAlignmentX(LEFT_ALIGNMENT);
        JLabel aide = new JLabel("<html>Veuillez renseigner vos accès professionnels pour<br>"
                + "ouvrir votre session de travail.</html>");
        aide.setForeground(UiColors.SECONDARY);
        aide.setFont(UiTypography.caption());
        aide.setAlignmentX(LEFT_ALIGNMENT);
        entete.add(logo);
        entete.add(Box.createVerticalStrut(12));
        entete.add(titre);
        entete.add(Box.createVerticalStrut(5));
        entete.add(aide);
        return entete;
    }

    private JPanel creerFormulaire() {
        JPanel formulaire = new JPanel();
        formulaire.setOpaque(false);
        formulaire.setLayout(new BoxLayout(formulaire, BoxLayout.Y_AXIS));

        bandeauErreur.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xF5C7C4)),
                BorderFactory.createEmptyBorder(9, 11, 9, 11)));
        bandeauErreur.setBorderRadius(9);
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
        contenuErreur.add(Box.createVerticalStrut(3));
        contenuErreur.add(messageErreur);
        bandeauErreur.add(iconeErreur, BorderLayout.WEST);
        bandeauErreur.add(contenuErreur, BorderLayout.CENTER);

        styliserChamp(champLogin);
        styliserChamp(champMotDePasse);
        FormFieldPanel login = new FormFieldPanel(
                "IDENTIFIANT OU EMAIL PROFESSIONNEL", champLogin, false);
        JPanel controleMotDePasse = new JPanel(new BorderLayout(4, 0));
        controleMotDePasse.setOpaque(false);
        controleMotDePasse.add(champMotDePasse, BorderLayout.CENTER);
        controleMotDePasse.add(boutonOeil, BorderLayout.EAST);
        FormFieldPanel motDePasse =
                new FormFieldPanel("MOT DE PASSE", controleMotDePasse, false);
        champLogin.setPreferredSize(new Dimension(120, 38));
        champMotDePasse.setPreferredSize(new Dimension(120, 38));

        JLabel motDePasseOublie = new JLabel("Mot de passe oublié ?");
        motDePasseOublie.setForeground(UiColors.PRIMARY);
        motDePasseOublie.setFont(UiTypography.caption());
        motDePasseOublie.setAlignmentX(RIGHT_ALIGNMENT);

        JLabel memoriser = new JLabel("□  Mémoriser ce poste pendant 8 h");
        memoriser.setForeground(UiColors.SECONDARY);
        memoriser.setFont(UiTypography.caption());
        JLabel chiffrement = new JLabel("♙ SSL 256-bit");
        chiffrement.setForeground(UiColors.SECONDARY);
        chiffrement.setFont(UiTypography.caption());
        JPanel options = new JPanel(new BorderLayout());
        options.setOpaque(false);
        options.add(memoriser, BorderLayout.WEST);
        options.add(chiffrement, BorderLayout.EAST);

        formulaire.add(bandeauErreur);
        formulaire.add(Box.createVerticalStrut(13));
        formulaire.add(login);
        formulaire.add(Box.createVerticalStrut(10));
        formulaire.add(motDePasse);
        formulaire.add(motDePasseOublie);
        formulaire.add(Box.createVerticalStrut(8));
        formulaire.add(options);
        return formulaire;
    }

    private JPanel creerActions() {
        JPanel actions = new JPanel(new BorderLayout(0, 10));
        actions.setOpaque(false);
        boutonConnexion.setText(LIBELLE_CONNEXION + "  \u2192");
        boutonConnexion.setHorizontalAlignment(SwingConstants.CENTER);
        boutonConnexion.setPreferredSize(new Dimension(180, 40));
        boutonConnexion.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        JPanel connexion = new JPanel(new BorderLayout());
        connexion.setOpaque(false);
        connexion.add(boutonConnexion, BorderLayout.CENTER);
        actions.add(connexion, BorderLayout.NORTH);

        JPanel piedCarte = new JPanel(new BorderLayout(8, 0));
        piedCarte.setOpaque(false);
        piedCarte.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UiColors.BORDER));
        JLabel aide = new JLabel("Nouveau praticien ? Contactez l’administrateur.");
        aide.setForeground(UiColors.SECONDARY);
        aide.setFont(UiTypography.caption());
        boutonQuitter.setPreferredSize(new Dimension(82, 34));
        piedCarte.add(aide, BorderLayout.CENTER);
        piedCarte.add(boutonQuitter, BorderLayout.EAST);
        actions.add(piedCarte, BorderLayout.SOUTH);
        return actions;
    }

    private JPanel creerPiedZone() {
        JPanel pied = new JPanel();
        pied.setOpaque(false);
        pied.setLayout(new BoxLayout(pied, BoxLayout.Y_AXIS));
        JLabel support = new JLabel("Besoin d'assistance technique ? Contactez votre administrateur.");
        JLabel copyright = new JLabel("© DentalSoft · Portail sécurisé");
        support.setForeground(UiColors.SECONDARY);
        copyright.setForeground(UiColors.SECONDARY);
        support.setFont(UiTypography.caption());
        copyright.setFont(UiTypography.caption());
        support.setAlignmentX(CENTER_ALIGNMENT);
        copyright.setAlignmentX(CENTER_ALIGNMENT);
        pied.add(support);
        pied.add(Box.createVerticalStrut(4));
        pied.add(copyright);
        return pied;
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
                        boutonConnexion.setText(LIBELLE_CONNEXION + "  \u2192");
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
                    boutonConnexion.setText(LIBELLE_CONNEXION + "  \u2192");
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

    private void styliserChamp(JTextField champ) {
        champ.setFont(UiTypography.body());
        champ.setForeground(UiColors.TEXT);
        champ.setBackground(Color.WHITE);
        champ.setOpaque(true);
        champ.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiColors.BORDER),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
    }

    private static JButton boutonAccent(String texte) {
        JButton bouton = ButtonFactory.create(texte, ButtonStyles.SECONDARY);
        bouton.setOpaque(true);
        bouton.setBackground(UiColors.ACCENT);
        bouton.setForeground(Color.WHITE);
        bouton.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        bouton.setFont(UiTypography.bold(14));
        Map<String, Object> style = new HashMap<>();
        style.put("focusedBackground", UiColors.ACCENT);
        style.put("focusedForeground", Color.WHITE);
        style.put("hoverForeground", Color.WHITE);
        style.put("pressedForeground", Color.WHITE);
        style.put("hoverBackground", UiColors.ACCENT.darker());
        style.put("pressedBackground", UiColors.ACCENT.darker());
        bouton.putClientProperty(FlatClientProperties.STYLE, style);
        return bouton;
    }

    private static JButton boutonIcone(String texte, String aide) {
        JButton bouton = ButtonFactory.create(texte, ButtonStyles.OUTLINED);
        bouton.setToolTipText(aide);
        bouton.setPreferredSize(new Dimension(38, 38));
        bouton.setMinimumSize(new Dimension(38, 38));
        bouton.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        bouton.setFont(UiTypography.body());
        return bouton;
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
        boutonOeil.setToolTipText(masquer
                ? "Afficher le mot de passe" : "Masquer le mot de passe");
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
    }

    private void cacherErreur() {
        bandeauErreur.setVisible(false);
        titreErreur.setText("");
        messageErreur.setText("");
        revalidate();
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
        private int radius;

        private RoundedPanel(
                java.awt.LayoutManager layout, Color background, Color outline, int radius) {
            super(layout);
            this.background = background;
            this.outline = outline;
            this.radius = radius;
            setOpaque(false);
        }

        private void setBorderRadius(int value) {
            radius = value;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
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

    private static final class DentLogo extends JPanel {
        private DentLogo() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0x80A9C6));
                g2.setStroke(new BasicStroke(1.3f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 7, 7);
                g2.drawLine(getWidth() / 2, 6, getWidth() / 2, getHeight() - 6);
                g2.drawLine(6, getHeight() / 2, getWidth() - 6, getHeight() / 2);
                g2.fill(new Ellipse2D.Double(getWidth() / 2.0 - 2, getHeight() / 2.0 - 2, 4, 4));
            } finally {
                g2.dispose();
            }
        }
    }

    private static final class DentIllustration extends JPanel {
        private DentIllustration() {
            setOpaque(false);
            setPreferredSize(new Dimension(220, 200));
            setMaximumSize(new Dimension(220, 200));
            setMinimumSize(new Dimension(160, 150));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int diameter = Math.min(getWidth(), getHeight()) - 18;
                int x = (getWidth() - diameter) / 2;
                int y = (getHeight() - diameter) / 2;
                g2.setColor(new Color(0x456F91));
                g2.setStroke(new BasicStroke(1.1f));
                g2.drawOval(x, y, diameter, diameter);
                g2.setColor(new Color(0x416A8C));
                g2.drawOval(x - 9, y - 9, diameter + 18, diameter + 18);

                double scale = diameter / 112.0;
                g2.translate(x + diameter / 2.0 - 31 * scale,
                        y + diameter / 2.0 - 42 * scale);
                g2.scale(scale, scale);
                Path2D dent = new Path2D.Double();
                dent.moveTo(31, 4);
                dent.curveTo(16, 4, 8, 12, 8, 26);
                dent.curveTo(8, 39, 13, 61, 19, 76);
                dent.curveTo(23, 86, 28, 85, 30, 75);
                dent.curveTo(32, 63, 35, 63, 37, 75);
                dent.curveTo(39, 85, 44, 86, 48, 76);
                dent.curveTo(54, 61, 59, 39, 59, 26);
                dent.curveTo(59, 12, 50, 4, 36, 4);
                dent.closePath();
                g2.setColor(new Color(0xF4F8FB));
                g2.setStroke(new BasicStroke(2.2f));
                g2.draw(dent);
                g2.draw(new java.awt.geom.Arc2D.Double(17, 15, 33, 18, 195, 150,
                        java.awt.geom.Arc2D.OPEN));
                g2.setColor(UiColors.ACCENT);
                g2.fill(new Ellipse2D.Double(32, 73, 4, 4));
            } finally {
                g2.dispose();
            }
        }
    }
}
