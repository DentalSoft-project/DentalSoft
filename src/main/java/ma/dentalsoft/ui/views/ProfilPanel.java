package ma.dentalsoft.ui.views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.service.dto.ProfilDonnees;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.AvatarBadge;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.badges.BadgeStyles;
import ma.dentalsoft.ui.components.badges.StatusBadge;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.forms.FormFieldPanel;
import ma.dentalsoft.ui.controllers.UtilisateurController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;
import ma.dentalsoft.ui.theme.UserAppearancePrefs;

/**
 * Vue éditable « Profil personnel » pour Admin, Médecin et Secrétaire :
 * photo de profil personnalisée (import/recadrage/suppression), personnalisation esthétique
 * (mode clair/sombre, couleur d'avatar, densité des tableaux, taille du texte),
 * coordonnées personnelles et sécurité du mot de passe.
 */
public final class ProfilPanel extends JPanel {
    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color ERROR = new Color(0xB42318);

    private final SessionManager session;
    private final UtilisateurController controller;
    private final AvatarBadge grandAvatar = new AvatarBadge(82, true);
    private final JLabel lblNomCompletCarte = new JLabel();
    private final JLabel lblSousTitreRole = new JLabel();

    private final JComboBox<UserAppearancePrefs.ThemeMode> cmbTheme =
            new JComboBox<>(UserAppearancePrefs.ThemeMode.values());
    private final JComboBox<UserAppearancePrefs.AvatarColorOption> cmbCouleurAvatar =
            new JComboBox<>(UserAppearancePrefs.PALETTE_AVATARS.toArray(
                    new UserAppearancePrefs.AvatarColorOption[0]));
    private final JComboBox<UserAppearancePrefs.Densite> cmbDensite =
            new JComboBox<>(UserAppearancePrefs.Densite.values());
    private final JComboBox<String> cmbTaillePolice =
            new JComboBox<>(new String[]{"95 % (Fin)", "100 % (Standard)", "108 % (Confort)", "115 % (Grand)"});

    private final JTextField nom = new JTextField(24);
    private final JTextField prenom = new JTextField(24);
    private final JTextField email = new JTextField(24);
    private final JTextField telephone = new JTextField(24);
    private final JTextArea adresse = new JTextArea(2, 24);
    private final JLabel identifiant = new JLabel();
    private final JLabel role = new JLabel();
    private final JLabel etat = new JLabel(" ");
    private final JPasswordField ancienMotDePasse = new JPasswordField(22);
    private final JPasswordField nouveauMotDePasse = new JPasswordField(22);
    private final JPasswordField confirmationMotDePasse = new JPasswordField(22);
    private final FormFieldPanel nomField = champ("Nom", nom);
    private final FormFieldPanel prenomField = champ("Prénom", prenom);
    private final FormFieldPanel emailField = champ("E-mail professionnel", email);
    private final FormFieldPanel telephoneField = champ("Téléphone mobile", telephone);
    private final FormFieldPanel adresseField = champ("Adresse", adresse);
    private final JLabel sessionDebut = new JLabel();
    private final JButton enregistrer = ButtonFactory.create("Enregistrer les modifications", ButtonStyles.PRIMARY);
    private final JButton annuler = ButtonFactory.create("Annuler", ButtonStyles.OUTLINED);
    private boolean synchronisationApparence;

    public ProfilPanel(SessionManager session, UtilisateurController controller) {
        this.session = session;
        this.controller = controller;
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));

        Utilisateur utilisateur = session.getUtilisateur();
        if (utilisateur == null) {
            add(new JLabel("Aucun utilisateur connecté."), BorderLayout.CENTER);
            return;
        }

        for (var input : java.util.List.of(
                nom, prenom, email, telephone, adresse,
                ancienMotDePasse, nouveauMotDePasse, confirmationMotDePasse)) {
            M1UiStyling.styleInput(input);
        }
        add(creerEntete(), BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(creerContenu(utilisateur));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);
        add(scroll, BorderLayout.CENTER);
        add(creerPied(), BorderLayout.SOUTH);

        afficherUtilisateur(utilisateur);
        chargerPreferencesApparence(utilisateur.getLogin());
        brancherActionsApparence(utilisateur);
        annuler.addActionListener(e -> annulerModifications());
        enregistrer.addActionListener(e -> sauvegarder());
    }

    private JPanel creerEntete() {
        JPanel entete = new JPanel();
        entete.setOpaque(false);
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        JLabel fil = new JLabel("Mon espace  >  Mon profil & préférences");
        fil.setFont(UiTypography.caption());
        fil.setForeground(UiColors.SECONDARY);
        JLabel titre = new JLabel("Mon profil & Apparence");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        entete.add(fil);
        entete.add(Box.createVerticalStrut(5));
        entete.add(titre);
        return entete;
    }

    private JPanel creerContenu(Utilisateur utilisateur) {
        JPanel pile = new JPanel();
        pile.setOpaque(false);
        pile.setLayout(new BoxLayout(pile, BoxLayout.Y_AXIS));

        pile.add(creerCarteAvatarEtApparence(utilisateur));
        pile.add(Box.createVerticalStrut(12));
        pile.add(creerCarteCoordonnees());
        pile.add(Box.createVerticalStrut(12));
        pile.add(creerCarteSecurite());
        pile.add(Box.createVerticalStrut(12));
        pile.add(creerCarteDroits());
        return pile;
    }

    private CardPanel creerCarteAvatarEtApparence(Utilisateur utilisateur) {
        CardPanel carte = M1UiStyling.glassCard(new BorderLayout(20, 14), 18, 12);

        // Partie haute : photo de profil + identité + boutons photo
        JPanel bandeauIdentite = new JPanel(new BorderLayout(18, 0));
        bandeauIdentite.setOpaque(false);

        grandAvatar.setUtilisateur(utilisateur);
        bandeauIdentite.add(grandAvatar, BorderLayout.WEST);

        JPanel infos = new JPanel();
        infos.setOpaque(false);
        infos.setLayout(new BoxLayout(infos, BoxLayout.Y_AXIS));
        lblNomCompletCarte.setFont(UiTypography.bold(17));
        lblNomCompletCarte.setForeground(UiColors.PRIMARY);
        lblSousTitreRole.setFont(UiTypography.body());
        lblSousTitreRole.setForeground(UiColors.SECONDARY);
        StatusBadge badgeStatut = new StatusBadge(
                utilisateur.isActif() ? "Session active" : "Inactif",
                BadgeStyles.SUCCESS);
        infos.add(lblNomCompletCarte);
        infos.add(Box.createVerticalStrut(3));
        infos.add(lblSousTitreRole);
        infos.add(Box.createVerticalStrut(6));
        infos.add(badgeStatut);
        bandeauIdentite.add(infos, BorderLayout.CENTER);

        JPanel actionsPhoto = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        actionsPhoto.setOpaque(false);
        JButton btnChangerPhoto = ButtonFactory.create("Changer la photo…", ButtonStyles.PRIMARY);
        JButton btnRetirerPhoto = ButtonFactory.create("Réinitialiser l'avatar", ButtonStyles.OUTLINED);
        btnChangerPhoto.addActionListener(e -> choisirNouvellePhoto());
        btnRetirerPhoto.addActionListener(e -> supprimerPhoto());
        actionsPhoto.add(btnChangerPhoto);
        actionsPhoto.add(btnRetirerPhoto);
        bandeauIdentite.add(actionsPhoto, BorderLayout.EAST);

        // Partie basse : options esthétiques (Thème, Couleur d'avatar, Densité, Taille police)
        JPanel blocEsthetique = new JPanel(new BorderLayout(0, 8));
        blocEsthetique.setOpaque(false);
        blocEsthetique.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiColors.BORDER),
                BorderFactory.createEmptyBorder(12, 0, 0, 0)));
        blocEsthetique.add(titreBloc("Personnalisation esthétique de l'interface"), BorderLayout.NORTH);

        JPanel grillePrefs = new JPanel(new GridBagLayout());
        grillePrefs.setOpaque(false);
        ajouterChamp(grillePrefs, champ("Thème d'affichage", cmbTheme), 0, 0);
        ajouterChamp(grillePrefs, champ("Couleur de l'avatar (initiales)", cmbCouleurAvatar), 1, 0);
        ajouterChamp(grillePrefs, champ("Densité des tableaux", cmbDensite), 0, 1);
        ajouterChamp(grillePrefs, champ("Taille du texte", cmbTaillePolice), 1, 1);
        blocEsthetique.add(grillePrefs, BorderLayout.CENTER);

        carte.add(bandeauIdentite, BorderLayout.NORTH);
        carte.add(blocEsthetique, BorderLayout.CENTER);
        return carte;
    }

    private CardPanel creerCarteCoordonnees() {
        CardPanel coordonnees = M1UiStyling.glassCard(new BorderLayout(0, 12), 16, 12);
        coordonnees.add(titreBloc("Informations personnelles"), BorderLayout.NORTH);
        JPanel champs = new JPanel(new GridBagLayout());
        champs.setOpaque(false);
        ajouterChamp(champs, nomField, 0, 0);
        ajouterChamp(champs, prenomField, 1, 0);
        ajouterChamp(champs, emailField, 0, 1);
        ajouterChamp(champs, telephoneField, 1, 1);
        ajouterChamp(champs, adresseField, 0, 2);

        JPanel compte = new JPanel(new GridBagLayout());
        compte.setOpaque(false);
        ajouterLectureSeule(compte, "Identifiant", identifiant, 0, 0);
        ajouterLectureSeule(compte, "Rôle attribué", role, 1, 0);
        sessionDebut.setForeground(UiColors.SECONDARY);
        ajouterLectureSeule(compte, "Session ouverte le", sessionDebut, 0, 1);

        JPanel coordonneesCentre = new JPanel(new BorderLayout(0, 12));
        coordonneesCentre.setOpaque(false);
        coordonneesCentre.add(champs, BorderLayout.CENTER);
        coordonneesCentre.add(compte, BorderLayout.SOUTH);
        coordonnees.add(coordonneesCentre, BorderLayout.CENTER);
        return coordonnees;
    }

    private CardPanel creerCarteSecurite() {
        CardPanel securite = M1UiStyling.glassCard(new BorderLayout(0, 10), 16, 12);
        securite.add(titreBloc("Sécurité & Mot de passe"), BorderLayout.NORTH);
        JPanel passwordFields = new JPanel(new GridBagLayout());
        passwordFields.setOpaque(false);
        ajouterChamp(passwordFields, champ("Ancien mot de passe", ancienMotDePasse), 0, 0);
        ajouterChamp(passwordFields, champ("Nouveau mot de passe", nouveauMotDePasse), 1, 0);
        ajouterChamp(passwordFields, champ("Confirmer le nouveau mot de passe",
                confirmationMotDePasse), 0, 1);
        securite.add(passwordFields, BorderLayout.CENTER);
        return securite;
    }

    private CardPanel creerCarteDroits() {
        JTextArea droits = new JTextArea(session.getPermissions().stream()
                .map(Permission::getLibelle)
                .sorted()
                .map(permission -> "• " + permission)
                .collect(Collectors.joining("\n")));
        droits.setEditable(false);
        droits.setLineWrap(true);
        droits.setWrapStyleWord(true);
        droits.setOpaque(false);
        droits.setFont(UiTypography.body());
        droits.setForeground(UiColors.TEXT);
        JScrollPane droitsScroll = new JScrollPane(droits);
        M1UiStyling.styleScrollPane(droitsScroll);
        droitsScroll.setPreferredSize(new java.awt.Dimension(300, 110));
        CardPanel droitsCarte = M1UiStyling.glassCard(new BorderLayout(0, 8), 12, 12);
        droitsCarte.add(titreBloc("Mes permissions · Lecture seule"), BorderLayout.NORTH);
        droitsCarte.add(droitsScroll, BorderLayout.CENTER);
        return droitsCarte;
    }

    private void chargerPreferencesApparence(String login) {
        synchronisationApparence = true;
        try {
            cmbTheme.setSelectedItem(UserAppearancePrefs.getThemeMode(login));
            UserAppearancePrefs.AvatarColorOption couleur = UserAppearancePrefs.getCouleurAvatar(login);
            for (int i = 0; i < cmbCouleurAvatar.getItemCount(); i++) {
                if (cmbCouleurAvatar.getItemAt(i).code().equals(couleur.code())) {
                    cmbCouleurAvatar.setSelectedIndex(i);
                    break;
                }
            }
            cmbDensite.setSelectedItem(UserAppearancePrefs.getDensite(login));
            int scale = UserAppearancePrefs.getTaillePolice(login);
            if (scale <= 95) {
                cmbTaillePolice.setSelectedIndex(0);
            } else if (scale >= 113) {
                cmbTaillePolice.setSelectedIndex(3);
            } else if (scale >= 105) {
                cmbTaillePolice.setSelectedIndex(2);
            } else {
                cmbTaillePolice.setSelectedIndex(1);
            }
        } finally {
            synchronisationApparence = false;
        }
    }

    private void brancherActionsApparence(Utilisateur utilisateur) {
        String login = utilisateur.getLogin();
        cmbTheme.addActionListener(e -> {
            if (!synchronisationApparence) {
                UserAppearancePrefs.ThemeMode mode =
                        (UserAppearancePrefs.ThemeMode) cmbTheme.getSelectedItem();
                UserAppearancePrefs.setThemeMode(login, mode);
                etat.setText("Thème mis à jour : " + mode.libelle());
                etat.setForeground(UiColors.SECONDARY);
            }
        });
        cmbCouleurAvatar.addActionListener(e -> {
            if (!synchronisationApparence) {
                UserAppearancePrefs.AvatarColorOption opt =
                        (UserAppearancePrefs.AvatarColorOption) cmbCouleurAvatar.getSelectedItem();
                UserAppearancePrefs.setCouleurAvatar(login, opt);
                grandAvatar.repaint();
                etat.setText("Couleur d'avatar appliquée : " + opt.libelle());
                etat.setForeground(UiColors.SECONDARY);
            }
        });
        cmbDensite.addActionListener(e -> {
            if (!synchronisationApparence) {
                UserAppearancePrefs.Densite densite =
                        (UserAppearancePrefs.Densite) cmbDensite.getSelectedItem();
                UserAppearancePrefs.setDensite(login, densite);
                etat.setText("Densité des tableaux : " + densite);
                etat.setForeground(UiColors.SECONDARY);
            }
        });
        cmbTaillePolice.addActionListener(e -> {
            if (!synchronisationApparence) {
                int idx = cmbTaillePolice.getSelectedIndex();
                int pct = switch (idx) {
                    case 0 -> 95;
                    case 2 -> 108;
                    case 3 -> 115;
                    default -> 100;
                };
                UserAppearancePrefs.setTaillePolice(login, pct);
                etat.setText("Échelle typographique appliquée (" + pct + " %).");
                etat.setForeground(UiColors.SECONDARY);
            }
        });
    }

    private void choisirNouvellePhoto() {
        Utilisateur utilisateur = session.getUtilisateur();
        if (utilisateur == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choisir une photo de profil");
        chooser.setFileFilter(new FileNameExtensionFilter(
                "Images (PNG, JPG, JPEG, GIF)", "png", "jpg", "jpeg", "gif"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File fichier = chooser.getSelectedFile();
        try {
            UserAppearancePrefs.enregistrerAvatar(utilisateur.getLogin(), fichier);
            grandAvatar.repaint();
            etat.setText("Photo de profil mise à jour avec succès.");
            etat.setForeground(UiColors.SUCCESS);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Impossible de charger cette image : " + ex.getMessage(),
                    "Photo de profil", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void supprimerPhoto() {
        Utilisateur utilisateur = session.getUtilisateur();
        if (utilisateur == null) {
            return;
        }
        try {
            UserAppearancePrefs.supprimerAvatar(utilisateur.getLogin());
            grandAvatar.repaint();
            etat.setText("Photo retirée : avatar avec vos initiales restauré.");
            etat.setForeground(UiColors.SECONDARY);
        } catch (IOException ex) {
            afficherErreur("Impossible de supprimer la photo de profil.");
        }
    }

    private JPanel creerPied() {
        JPanel pied = new JPanel(new BorderLayout(10, 0));
        pied.setOpaque(false);
        etat.setFont(UiTypography.caption());
        pied.add(etat, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        enregistrer.setPreferredSize(new java.awt.Dimension(220, 40));
        annuler.setPreferredSize(new java.awt.Dimension(110, 40));
        actions.add(annuler);
        actions.add(enregistrer);
        pied.add(actions, BorderLayout.EAST);
        return pied;
    }

    private JLabel titreBloc(String texte) {
        JLabel titre = new JLabel(texte);
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.PRIMARY);
        return titre;
    }

    private void afficherUtilisateur(Utilisateur utilisateur) {
        nom.setText(utilisateur.getNom());
        prenom.setText(utilisateur.getPrenom());
        email.setText(valeur(utilisateur.getEmail()));
        telephone.setText(valeur(utilisateur.getTelephone()));
        adresse.setText(valeur(utilisateur.getAdresse()));
        identifiant.setText(utilisateur.getLogin());
        role.setText(utilisateur.getRole().getLibelle());
        lblNomCompletCarte.setText(utilisateur.getNomComplet());
        lblSousTitreRole.setText(utilisateur.getRole().getLibelle() + " · @" + utilisateur.getLogin());
        grandAvatar.setUtilisateur(utilisateur);
        var debut = session.getDebut();
        sessionDebut.setText(debut == null ? "—" : debut.format(FORMAT));
    }

    private void sauvegarder() {
        effacerErreurs();
        if (nom.getText().isBlank()) {
            nomField.setError("Le nom est obligatoire.");
            return;
        }
        if (prenom.getText().isBlank()) {
            prenomField.setError("Le prénom est obligatoire.");
            return;
        }
        String adresseEmail = email.getText().trim();
        if (!adresseEmail.isEmpty()
                && !adresseEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            emailField.setError("L'adresse e-mail n'est pas valide.");
            return;
        }

        char[] ancienChars = ancienMotDePasse.getPassword();
        char[] nouveauChars = nouveauMotDePasse.getPassword();
        char[] confirmationChars = confirmationMotDePasse.getPassword();
        boolean demandeChangementMotDePasse = ancienChars.length > 0
                || nouveauChars.length > 0 || confirmationChars.length > 0;
        if (demandeChangementMotDePasse) {
            if (ancienChars.length == 0 || nouveauChars.length == 0
                    || confirmationChars.length == 0) {
                afficherErreur("Pour changer le mot de passe, remplissez les trois champs.");
                effacerMotsDePasse();
                return;
            }
            if (!java.util.Arrays.equals(nouveauChars, confirmationChars)) {
                afficherErreur("La confirmation du nouveau mot de passe ne correspond pas.");
                effacerMotsDePasse();
                return;
            }
            if (nouveauChars.length < 8) {
                afficherErreur("Le nouveau mot de passe doit contenir au moins 8 caractères.");
                effacerMotsDePasse();
                return;
            }
        }

        var donnees = new ProfilDonnees(
                nom.getText().trim(), prenom.getText().trim(), adresseEmail,
                telephone.getText().trim(), adresse.getText().trim());
        String ancien = demandeChangementMotDePasse ? new String(ancienChars) : null;
        String nouveau = demandeChangementMotDePasse ? new String(nouveauChars) : null;
        java.util.Arrays.fill(ancienChars, '\0');
        java.util.Arrays.fill(nouveauChars, '\0');
        java.util.Arrays.fill(confirmationChars, '\0');
        effacerMotsDePasse();
        etat.setText("Enregistrement en cours…");
        etat.setForeground(UiColors.SECONDARY);
        controller.executer(this,
                service -> service.enregistrerMonProfil(donnees, ancien, nouveau),
                utilisateur -> {
                    afficherUtilisateur(utilisateur);
                    etat.setText(demandeChangementMotDePasse
                            ? "Profil et mot de passe modifiés."
                            : "Profil enregistré.");
                    etat.setForeground(UiColors.SUCCESS);
                }, erreur -> afficherErreur(erreur instanceof ma.dentalsoft.shared.AuthentificationException
                        ? "Impossible de modifier le mot de passe."
                        : erreur.getMessage()));
    }

    private void annulerModifications() {
        Utilisateur utilisateur = session.getUtilisateur();
        if (utilisateur != null) {
            afficherUtilisateur(utilisateur);
            chargerPreferencesApparence(utilisateur.getLogin());
        }
        effacerMotsDePasse();
        effacerErreurs();
        etat.setText("Modifications annulées.");
        etat.setForeground(UiColors.SECONDARY);
    }

    private void effacerErreurs() {
        nomField.clearError();
        prenomField.clearError();
        emailField.clearError();
        telephoneField.clearError();
        adresseField.clearError();
        etat.setText(" ");
    }

    private void effacerMotsDePasse() {
        ancienMotDePasse.setText("");
        nouveauMotDePasse.setText("");
        confirmationMotDePasse.setText("");
    }

    private void afficherErreur(String message) {
        etat.setText(message == null || message.isBlank()
                ? "Une erreur est survenue pendant l'enregistrement." : message);
        etat.setForeground(ERROR);
    }

    private void ajouterChamp(
            JPanel cible, FormFieldPanel field, int x, int y) {
        GridBagConstraints gbc = contrainte(x, y, 1);
        cible.add(field, gbc);
    }

    private void ajouterLectureSeule(
            JPanel cible, String label, JLabel valeur, int x, int y) {
        JPanel ligne = new JPanel(new BorderLayout(8, 0));
        ligne.setOpaque(false);
        JLabel titre = new JLabel(label + " :");
        titre.setFont(UiTypography.bold(13));
        titre.setForeground(UiColors.SECONDARY);
        valeur.setFont(UiTypography.body());
        ligne.add(titre, BorderLayout.WEST);
        ligne.add(valeur, BorderLayout.CENTER);
        cible.add(ligne, contrainte(x, y, 1));
    }

    private GridBagConstraints contrainte(int x, int y, double weight) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = x;
        gbc.gridy = y;
        gbc.weightx = weight;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(6, 6, 6, 10);
        if (x == 0 && y == 2) {
            gbc.gridwidth = 2;
        }
        return gbc;
    }

    private static FormFieldPanel champ(String libelle, JComponent input) {
        return new FormFieldPanel(libelle, input, false);
    }

    private static String valeur(String texte) {
        return texte == null ? "" : texte;
    }
}
