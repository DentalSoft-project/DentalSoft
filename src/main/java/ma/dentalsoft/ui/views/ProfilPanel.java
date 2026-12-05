package ma.dentalsoft.ui.views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.service.dto.ProfilDonnees;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.forms.FormFieldPanel;
import ma.dentalsoft.ui.controllers.UtilisateurController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

/** Vue éditable « Profil personnel ». */
public final class ProfilPanel extends JPanel {
    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color ERROR = new Color(0xB42318);

    private final SessionManager session;
    private final UtilisateurController controller;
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
    private final FormFieldPanel emailField = champ("E-mail", email);
    private final FormFieldPanel telephoneField = champ("Téléphone", telephone);
    private final FormFieldPanel adresseField = champ("Adresse", adresse);
    private final JLabel sessionDebut = new JLabel();
    private final JButton enregistrer = ButtonFactory.create("Enregistrer", ButtonStyles.SECONDARY);
    private final JButton annuler = ButtonFactory.create("Annuler", ButtonStyles.OUTLINED);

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
        add(scroll, BorderLayout.CENTER);
        add(creerPied(), BorderLayout.SOUTH);
        afficherUtilisateur(utilisateur);
        annuler.addActionListener(e -> annulerModifications());
        enregistrer.addActionListener(e -> sauvegarder());
    }

    private JPanel creerEntete() {
        JPanel entete = new JPanel();
        entete.setOpaque(false);
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        JLabel fil = new JLabel("Administration  >  Mon profil");
        fil.setFont(UiTypography.caption());
        fil.setForeground(UiColors.SECONDARY);
        JLabel titre = new JLabel("Mon profil");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        entete.add(fil);
        entete.add(Box.createVerticalStrut(5));
        entete.add(titre);
        return entete;
    }

    private JPanel creerContenu(Utilisateur utilisateur) {
        JPanel contenu = new JPanel(new BorderLayout(0, 12));
        contenu.setOpaque(false);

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
        ajouterLectureSeule(compte, "Rôle", role, 1, 0);
        sessionDebut.setForeground(UiColors.SECONDARY);
        ajouterLectureSeule(compte, "Session ouverte le", sessionDebut, 0, 1);

        JPanel coordonneesCentre = new JPanel(new BorderLayout(0, 12));
        coordonneesCentre.setOpaque(false);
        coordonneesCentre.add(champs, BorderLayout.CENTER);
        coordonneesCentre.add(compte, BorderLayout.SOUTH);
        coordonnees.add(coordonneesCentre, BorderLayout.CENTER);

        CardPanel securite = M1UiStyling.glassCard(new BorderLayout(0, 10), 16, 12);
        securite.add(titreBloc("Changer le mot de passe"), BorderLayout.NORTH);
        JPanel passwordFields = new JPanel(new GridBagLayout());
        passwordFields.setOpaque(false);
        ajouterChamp(passwordFields, champ("Ancien mot de passe", ancienMotDePasse), 0, 0);
        ajouterChamp(passwordFields, champ("Nouveau mot de passe", nouveauMotDePasse), 1, 0);
        ajouterChamp(passwordFields, champ("Confirmer le nouveau mot de passe",
                confirmationMotDePasse), 0, 1);
        securite.add(passwordFields, BorderLayout.CENTER);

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
        droitsScroll.setPreferredSize(new java.awt.Dimension(300, 115));
        CardPanel droitsCarte = M1UiStyling.glassCard(new BorderLayout(0, 8), 12, 12);
        droitsCarte.add(titreBloc("Mes permissions · Lecture seule"), BorderLayout.NORTH);
        droitsCarte.add(droitsScroll, BorderLayout.CENTER);

        JPanel bas = new JPanel(new BorderLayout(0, 12));
        bas.setOpaque(false);
        bas.add(securite, BorderLayout.CENTER);
        bas.add(droitsCarte, BorderLayout.SOUTH);
        contenu.add(coordonnees, BorderLayout.NORTH);
        contenu.add(bas, BorderLayout.CENTER);
        return contenu;
    }

    private JPanel creerPied() {
        JPanel pied = new JPanel(new BorderLayout(10, 0));
        pied.setOpaque(false);
        etat.setFont(UiTypography.caption());
        pied.add(etat, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        enregistrer.setPreferredSize(new java.awt.Dimension(150, 40));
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
                    etat.setForeground(UiColors.SECONDARY);
                }, erreur -> afficherErreur(erreur instanceof ma.dentalsoft.shared.AuthentificationException
                        ? "Impossible de modifier le mot de passe."
                        : erreur.getMessage()));
    }

    private void annulerModifications() {
        Utilisateur utilisateur = session.getUtilisateur();
        if (utilisateur != null) {
            afficherUtilisateur(utilisateur);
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

    private static FormFieldPanel champ(String libelle, javax.swing.JComponent input) {
        return new FormFieldPanel(libelle, input, false);
    }

    private static String valeur(String texte) {
        return texte == null ? "" : texte;
    }
}
