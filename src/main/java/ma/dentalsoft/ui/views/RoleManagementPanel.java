package ma.dentalsoft.ui.views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.shared.AccesRefuseException;
import ma.dentalsoft.shared.RepositoryException;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.badges.BadgeStyles;
import ma.dentalsoft.ui.components.badges.StatusBadge;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.controllers.RoleManagementController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

/** Écran de configuration des rôles et de leurs permissions. */
public final class RoleManagementPanel extends JPanel {
    private static final Color ERROR = new Color(0xB42318);
    private static final Permission.Action[] ACTIONS = Permission.Action.values();

    private final RoleManagementController controller;
    private final DefaultListModel<Role> roleModel = new DefaultListModel<>();
    private final JList<Role> roleList = new JList<>(roleModel);
    private final JPanel grille = new JPanel(new GridBagLayout());
    private final JLabel etat = new JLabel("Chargement des rôles…");
    private final JButton annuler = ButtonFactory.create("Annuler", ButtonStyles.OUTLINED);
    private final JButton enregistrer = ButtonFactory.create("Enregistrer", ButtonStyles.SECONDARY);
    private final JButton supprimer = M1UiStyling.dangerButton("Supprimer");
    private final EnumSet<Permission> permissionsInitiales = EnumSet.noneOf(Permission.class);
    private Role roleSelectionne;
    private boolean chargement;

    public RoleManagementPanel(RoleManagementController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(14, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 24, 24, 24));
        add(creerEntete(), BorderLayout.NORTH);
        add(creerCorps(), BorderLayout.CENTER);
        configurerListe();
        configurerActions();
        construireGrille();
        chargerRoles(null);
    }

    private JComponent creerEntete() {
        JPanel entete = new JPanel(new BorderLayout(12, 8));
        entete.setOpaque(false);
        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        JLabel fil = new JLabel("Administration  >  Rôles et permissions");
        fil.setFont(UiTypography.caption());
        fil.setForeground(UiColors.SECONDARY);
        JLabel titre = new JLabel("Rôles et permissions");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        titres.add(fil);
        titres.add(Box.createVerticalStrut(5));
        titres.add(titre);
        entete.add(titres, BorderLayout.WEST);
        JButton creer = ButtonFactory.create("＋ Créer un rôle", ButtonStyles.SECONDARY);
        creer.setPreferredSize(new Dimension(165, 40));
        creer.addActionListener(e -> ouvrirCreation());
        entete.add(creer, BorderLayout.EAST);
        return entete;
    }

    private JComponent creerCorps() {
        JPanel corps = new JPanel(new BorderLayout(14, 0));
        corps.setOpaque(false);
        corps.add(creerListeRoles(), BorderLayout.WEST);
        corps.add(creerPanneauGrille(), BorderLayout.CENTER);
        return corps;
    }

    private JComponent creerListeRoles() {
        CardPanel carte = M1UiStyling.glassCard(new BorderLayout(0, 10), 14, 12);
        carte.setPreferredSize(new Dimension(225, 300));
        JLabel titre = new JLabel("Rôles du cabinet");
        titre.setFont(UiTypography.bold(14));
        titre.setForeground(UiColors.PRIMARY);
        roleList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        roleList.setCellRenderer(new RoleCellRenderer());
        JScrollPane scroll = new JScrollPane(roleList);
        M1UiStyling.styleScrollPane(scroll);
        carte.add(titre, BorderLayout.NORTH);
        carte.add(scroll, BorderLayout.CENTER);
        return carte;
    }

    private JComponent creerPanneauGrille() {
        CardPanel carte = M1UiStyling.glassCard(new BorderLayout(0, 12), 16, 12);
        JPanel haut = new JPanel();
        haut.setOpaque(false);
        haut.setLayout(new BoxLayout(haut, BoxLayout.Y_AXIS));
        JLabel titre = new JLabel("Permissions par ressource");
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel prochaineConnexion = new JLabel(
                "Les modifications s'appliquent à la prochaine connexion.");
        prochaineConnexion.setFont(UiTypography.caption());
        prochaineConnexion.setForeground(UiColors.SECONDARY);
        haut.add(titre);
        haut.add(Box.createVerticalStrut(4));
        haut.add(prochaineConnexion);

        JScrollPane scroll = new JScrollPane(grille);
        M1UiStyling.styleScrollPane(scroll);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel pied = new JPanel(new BorderLayout(8, 0));
        pied.setOpaque(false);
        pied.add(etat, BorderLayout.CENTER);
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        boutons.setOpaque(false);
        boutons.add(supprimer);
        boutons.add(annuler);
        boutons.add(enregistrer);
        pied.add(boutons, BorderLayout.EAST);
        carte.add(haut, BorderLayout.NORTH);
        carte.add(scroll, BorderLayout.CENTER);
        carte.add(pied, BorderLayout.SOUTH);
        return carte;
    }

    private void configurerListe() {
        roleList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !chargement) {
                selectionner(roleList.getSelectedValue());
            }
        });
    }

    private void configurerActions() {
        annuler.addActionListener(e -> restaurerSelection());
        enregistrer.addActionListener(e -> enregistrerGrille());
        supprimer.addActionListener(e -> confirmerSuppression());
        definirEditionPossible(false);
    }

    private void construireGrille() {
        grille.setOpaque(false);
        grille.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        grille.add(new JLabel("Ressource"), contrainte(0, 0, 1, 0));
        for (int col = 0; col < ACTIONS.length; col++) {
            JLabel entete = new JLabel(libelle(ACTIONS[col]));
            entete.setFont(UiTypography.bold(12));
            entete.setForeground(UiColors.SECONDARY);
            entete.setHorizontalAlignment(JLabel.CENTER);
            grille.add(entete, contrainte(col + 1, 0, 1, 0));
        }

        var ressources = Permission.Ressource.values();
        for (int ligne = 0; ligne < ressources.length; ligne++) {
            var ressource = ressources[ligne];
            JLabel nom = new JLabel(libelle(ressource));
            nom.setFont(UiTypography.body());
            grille.add(nom, contrainte(0, ligne + 1, 1, 0));
            for (int col = 0; col < ACTIONS.length; col++) {
                var action = ACTIONS[col];
                var permission = permission(ressource, action);
                JCheckBox caseDroit = new JCheckBox();
                caseDroit.setOpaque(false);
                caseDroit.setForeground(UiColors.PRIMARY);
                caseDroit.setFont(UiTypography.body());
                caseDroit.setFocusPainted(false);
                caseDroit.setHorizontalAlignment(JCheckBox.CENTER);
                caseDroit.setName(permission.name());
                grille.add(caseDroit, contrainte(col + 1, ligne + 1, 0, 0));
            }
        }
    }

    private GridBagConstraints contrainte(int x, int y, double weight, int fill) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = x;
        gbc.gridy = y;
        gbc.weightx = weight;
        gbc.fill = fill == 0 ? GridBagConstraints.HORIZONTAL : GridBagConstraints.BOTH;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(6, x == 0 ? 8 : 10, 6, 8);
        if (x > 0) {
            gbc.ipadx = 10;
        }
        return gbc;
    }

    private void chargerRoles(Long idSelectionne) {
        etat.setText("Chargement des rôles…");
        etat.setForeground(UiColors.SECONDARY);
        controller.executer(this, RoleManagementService -> RoleManagementService.listerRoles(), roles -> {
            chargement = true;
            roleModel.clear();
            roles.forEach(roleModel::addElement);
            int index = 0;
            if (idSelectionne != null) {
                for (int i = 0; i < roleModel.size(); i++) {
                    if (idSelectionne.equals(roleModel.get(i).getIdRole())) {
                        index = i;
                        break;
                    }
                }
            }
            if (!roleModel.isEmpty()) {
                roleList.setSelectedIndex(index);
                selectionner(roleModel.get(index));
            } else {
                selectionner(null);
            }
            chargement = false;
            etat.setText(roles.isEmpty() ? "Aucun rôle disponible." : "Rôles chargés.");
            etat.setForeground(UiColors.SECONDARY);
        }, this::afficherErreur);
    }

    private void selectionner(Role role) {
        if (aModifications() && !confirmerAbandon()) {
            chargement = true;
            roleList.setSelectedValue(roleSelectionne, true);
            chargement = false;
            return;
        }
        roleSelectionne = role;
        permissionsInitiales.clear();
        if (role != null) {
            permissionsInitiales.addAll(role.getPermissions());
        }
        afficherPermissions(permissionsInitiales);
        definirEditionPossible(role != null);
        etat.setText(role == null ? "Sélectionnez un rôle." : "Rôle : " + role.getLibelle());
        etat.setForeground(UiColors.SECONDARY);
    }

    private void afficherPermissions(Set<Permission> permissions) {
        for (Component composant : grille.getComponents()) {
            if (composant instanceof JCheckBox caseDroit) {
                Permission permission = Permission.valueOf(caseDroit.getName());
                caseDroit.setSelected(permissions.contains(permission));
                boolean cliniqueAdmin = estRessourceClinique(permission.getRessource())
                        && roleSelectionne != null
                        && Role.ADMIN.equals(roleSelectionne.getCode());
                caseDroit.setEnabled(roleSelectionne != null && !cliniqueAdmin);
                if (cliniqueAdmin) {
                    caseDroit.setSelected(false);
                }
            }
        }
    }

    private void enregistrerGrille() {
        if (roleSelectionne == null) {
            return;
        }
        Set<Permission> grilleDemandee = lirePermissions();
        Long idRole = roleSelectionne.getIdRole();
        controller.executer(this, service -> {
            service.modifierGrille(idRole, grilleDemandee);
            return null;
        }, ignore -> {
            etat.setText("Permissions enregistrées. Les utilisateurs concernés devront se reconnecter.");
            etat.setForeground(UiColors.SECONDARY);
            permissionsInitiales.clear();
            permissionsInitiales.addAll(grilleDemandee);
            roleSelectionne = new Role(
                    roleSelectionne.getIdRole(), roleSelectionne.getCode(),
                    roleSelectionne.getLibelle(), grilleDemandee);
            chargerRoles(idRole);
        }, this::afficherErreur);
    }

    private Set<Permission> lirePermissions() {
        var resultat = EnumSet.noneOf(Permission.class);
        for (Component composant : grille.getComponents()) {
            if (composant instanceof JCheckBox caseDroit && caseDroit.isSelected()) {
                resultat.add(Permission.valueOf(caseDroit.getName()));
            }
        }
        return Set.copyOf(resultat);
    }

    private void restaurerSelection() {
        afficherPermissions(permissionsInitiales);
        etat.setText(roleSelectionne == null ? "Sélectionnez un rôle."
                : "Modifications annulées pour « " + roleSelectionne.getLibelle() + " ».");
        etat.setForeground(UiColors.SECONDARY);
    }

    private void ouvrirCreation() {
        JTextField code = new JTextField(22);
        JTextField libelle = new JTextField(22);
        M1UiStyling.styleInput(code);
        M1UiStyling.styleInput(libelle);
        JPanel formulaire = new JPanel(new GridBagLayout());
        formulaire.add(new JLabel("Code du rôle"), contrainteSimple(0, 0));
        formulaire.add(code, contrainteSimple(1, 0));
        formulaire.add(new JLabel("Libellé"), contrainteSimple(0, 1));
        formulaire.add(libelle, contrainteSimple(1, 1));
        int choix = JOptionPane.showConfirmDialog(this, formulaire, "Créer un rôle",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return;
        }
        String roleCode = code.getText().trim().toUpperCase(java.util.Locale.ROOT);
        String roleLibelle = libelle.getText().trim();
        if (roleCode.isBlank() || roleLibelle.isBlank()) {
            afficherErreur(new IllegalArgumentException("Le code et le libellé sont obligatoires."));
            return;
        }
        controller.executer(this, service -> service.creerRole(roleCode, roleLibelle, Set.of()),
                role -> {
                    etat.setText("Rôle créé. Configurez ses permissions puis enregistrez.");
                    roleSelectionne = null;
                    permissionsInitiales.clear();
                    chargerRoles(role.getIdRole());
                }, this::afficherErreur);
    }

    private void confirmerSuppression() {
        if (roleSelectionne == null) {
            return;
        }
        Role cible = roleSelectionne;
        int choix = JOptionPane.showConfirmDialog(this,
                "Supprimer le rôle « " + cible.getLibelle() + " » ?",
                "Confirmer la suppression", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        controller.executer(this, service -> {
            service.supprimerRole(cible.getIdRole());
            return null;
        }, ignore -> {
            roleSelectionne = null;
            chargerRoles(null);
            etat.setText("Rôle supprimé.");
        }, this::afficherErreur);
    }

    private void definirEditionPossible(boolean possible) {
        for (Component composant : grille.getComponents()) {
            if (composant instanceof JCheckBox caseDroit) {
                Permission permission = Permission.valueOf(caseDroit.getName());
                boolean cliniqueAdmin = possible && roleSelectionne != null
                        && Role.ADMIN.equals(roleSelectionne.getCode())
                        && estRessourceClinique(permission.getRessource());
                caseDroit.setEnabled(possible && !cliniqueAdmin);
                if (cliniqueAdmin) {
                    caseDroit.setSelected(false);
                }
            }
        }
        annuler.setEnabled(possible);
        enregistrer.setEnabled(possible);
        supprimer.setEnabled(possible);
    }

    private boolean aModifications() {
        return roleSelectionne != null && !permissionsInitiales.equals(lirePermissions());
    }

    private boolean confirmerAbandon() {
        return JOptionPane.showConfirmDialog(this,
                "Abandonner les modifications non enregistrées ?",
                "Modifications en attente", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    private void afficherErreur(Throwable erreur) {
        etat.setText(messageErreur(erreur));
        etat.setForeground(ERROR);
    }

    private String messageErreur(Throwable erreur) {
        if (erreur instanceof RepositoryException || erreur instanceof AccesRefuseException
                || erreur instanceof IllegalArgumentException) {
            return erreur.getMessage();
        }
        return "Impossible d'effectuer l'opération. Vérifiez la connexion puis réessayez.";
    }

    private Permission permission(Permission.Ressource ressource, Permission.Action action) {
        return Permission.valueOf(ressource.name() + "_" + action.name());
    }

    private boolean estRessourceClinique(Permission.Ressource ressource) {
        return switch (ressource) {
            case DOSSIER_CLINIQUE, CONSULTATIONS, ORDONNANCES, CERTIFICATS -> true;
            default -> false;
        };
    }

    private String libelle(Permission.Action action) {
        return switch (action) {
            case CONSULTER -> "Consulter";
            case CREER -> "Créer";
            case MODIFIER -> "Modifier";
            case SUPPRIMER -> "Supprimer";
            case ARCHIVER -> "Archiver";
            case IMPRIMER -> "Imprimer";
        };
    }

    private String libelle(Permission.Ressource ressource) {
        return switch (ressource) {
            case UTILISATEURS -> "Utilisateurs";
            case ROLES -> "Rôles";
            case PATIENTS -> "Patients";
            case DOSSIER_CLINIQUE -> "Dossier clinique";
            case RDV -> "Rendez-vous";
            case AGENDA -> "Agenda";
            case CONSULTATIONS -> "Consultations";
            case ORDONNANCES -> "Ordonnances";
            case CERTIFICATS -> "Certificats";
            case FACTURES -> "Factures";
            case PAIEMENTS -> "Paiements";
            case CHARGES -> "Charges";
            case CAISSE -> "Caisse";
            case DASHBOARD -> "Tableau de bord";
            case REFERENTIELS -> "Référentiels";
            case SAUVEGARDES -> "Sauvegardes";
            case LOGS -> "Journaux";
        };
    }

    private GridBagConstraints contrainteSimple(int x, int y) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = x;
        gbc.gridy = y;
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = x == 1 ? 1 : 0;
        return gbc;
    }

    private static final class RoleCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(
                JList<?> list, Object value, int index, boolean selected, boolean focus) {
            JPanel panel = new JPanel(new BorderLayout(8, 0));
            panel.setOpaque(true);
            panel.setBackground(selected ? UiColors.SELECTION_BACKGROUND : UiColors.SURFACE);
            panel.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 6));
            if (value instanceof Role role) {
                var style = switch (role.getCode()) {
                    case Role.ADMIN -> BadgeStyles.INFO;
                    case Role.MEDECIN -> BadgeStyles.SUCCESS;
                    case Role.SECRETAIRE -> BadgeStyles.NEUTRAL;
                    default -> BadgeStyles.WARNING;
                };
                panel.add(new StatusBadge(role.getLibelle(), style), BorderLayout.CENTER);
            }
            return panel;
        }
    }
}
