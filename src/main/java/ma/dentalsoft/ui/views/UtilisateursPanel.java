package ma.dentalsoft.ui.views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import javax.swing.AbstractAction;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import ma.dentalsoft.domain.Admin;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Secretaire;
import ma.dentalsoft.domain.Sexe;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.service.dto.UtilisateurDonnees;
import ma.dentalsoft.ui.components.AvatarBadge;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.badges.BadgeStyles;
import ma.dentalsoft.ui.components.badges.StatusBadge;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.forms.FormFieldPanel;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;
import ma.dentalsoft.ui.controllers.UtilisateurController;
import ma.dentalsoft.ui.controllers.SessionAuditController;

/** Écran de gestion des comptes du cabinet. */
public final class UtilisateursPanel extends JPanel {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Color ERROR = UiColors.DANGER;

    private final UtilisateurController controller;
    private final SessionAuditController auditController;
    private final UtilisateurTableModel modele = new UtilisateurTableModel();
    private final JTable table = new JTable(modele);
    private final JTextField recherche = new JTextField(20);
    private final JComboBox<RoleOption> filtreRole = new JComboBox<>();
    private final JComboBox<CabinetOption> filtreCabinet = new JComboBox<>();
    private final java.util.Map<Long, String> nomsCabinets = new java.util.LinkedHashMap<>();
    private final JLabel etat = new JLabel("Chargement des utilisateurs…");
    private final JButton retry = ButtonFactory.create("Réessayer", ButtonStyles.OUTLINED);
    private final Timer rechercheDifferee = new Timer(300, e -> charger());
    private String dernierMessageSucces;
    private boolean actualisationFiltres;

    public UtilisateursPanel(
            UtilisateurController controller, SessionAuditController auditController) {
        this.controller = controller;
        this.auditController = auditController;
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 24, 24, 24));
        add(creerEntete(), BorderLayout.NORTH);
        add(creerContenu(), BorderLayout.CENTER);
        configurerTable();
        configurerRecherche();
        charger();
    }

    private JComponent creerEntete() {
        JButton nouveau = ButtonFactory.create("＋ Nouvel utilisateur", ButtonStyles.SECONDARY);
        nouveau.setPreferredSize(new Dimension(190, 40));
        nouveau.addActionListener(e -> ouvrirFormulaire(null));
        return ma.dentalsoft.ui.components.ScrollablePagePanel.creerEntetePage(
                "Utilisateurs (tous cabinets)",
                "Gestion globale des comptes, rôles, affectations multi-cabinets et accès",
                nouveau);
    }

    private JComponent creerContenu() {
        CardPanel contenu = M1UiStyling.glassCard(new BorderLayout(0, 12), 16, 12);
        JPanel barre = new JPanel(new BorderLayout(10, 4));
        barre.setOpaque(false);
        JPanel filtres = new JPanel(new ma.dentalsoft.ui.components.WrapLayout(FlowLayout.LEFT, 8, 4));
        filtres.setOpaque(false);
        JLabel rechercheLabel = new JLabel("Rechercher");
        rechercheLabel.setForeground(UiColors.SECONDARY);
        M1UiStyling.styleInput(recherche);
        M1UiStyling.styleInput(filtreRole);
        M1UiStyling.styleInput(filtreCabinet);
        filtres.add(rechercheLabel);
        recherche.setToolTipText("Nom, identifiant ou adresse e-mail");
        filtres.add(recherche);
        filtres.add(new JLabel("Cabinet"));
        filtreCabinet.addItem(new CabinetOption(null, "Tous les cabinets"));
        filtres.add(filtreCabinet);
        filtres.add(new JLabel("Rôle"));
        filtreRole.addItem(new RoleOption(null, "Tous"));
        filtres.add(filtreRole);
        barre.add(filtres, BorderLayout.CENTER);
        JButton exporter = ButtonFactory.create("Exporter (CSV)", ButtonStyles.OUTLINED);
        exporter.setPreferredSize(new Dimension(142, 36));
        exporter.addActionListener(e -> exporterCsv());
        barre.add(exporter, BorderLayout.EAST);

        JPanel zoneEtat = new JPanel(new BorderLayout(8, 0));
        zoneEtat.setOpaque(false);
        zoneEtat.add(etat, BorderLayout.CENTER);
        retry.setVisible(false);
        retry.addActionListener(e -> charger());
        zoneEtat.add(retry, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(table);
        M1UiStyling.styleScrollPane(scroll);
        ma.dentalsoft.ui.components.ScrollablePagePanel.configurerTableResponsive(table, scroll, 740);
        contenu.add(barre, BorderLayout.NORTH);
        contenu.add(scroll, BorderLayout.CENTER);
        contenu.add(zoneEtat, BorderLayout.SOUTH);
        return contenu;
    }

    private void configurerTable() {
        table.setModel(modele);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        M1UiStyling.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(220);
        table.getColumnModel().getColumn(1).setPreferredWidth(180);
        table.getColumnModel().getColumn(2).setPreferredWidth(155);
        table.getColumnModel().getColumn(3).setPreferredWidth(115);
        table.getColumnModel().getColumn(4).setPreferredWidth(88);
        table.getColumnModel().getColumn(5).setPreferredWidth(92);
        table.getColumnModel().getColumn(0).setCellRenderer(new IdentiteRenderer());
        table.getColumnModel().getColumn(1).setCellRenderer(new ContactRenderer());
        table.getColumnModel().getColumn(2).setCellRenderer(new CabinetRenderer());
        table.getColumnModel().getColumn(3).setCellRenderer(new RoleRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(new ActifRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(new ActionsRenderer());
        table.getColumnModel().getColumn(5).setCellEditor(new ActionsEditor());
    }

    private void configurerRecherche() {
        rechercheDifferee.setRepeats(false);
        recherche.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { rechercheDifferee.restart(); }
            @Override public void removeUpdate(DocumentEvent e) { rechercheDifferee.restart(); }
            @Override public void changedUpdate(DocumentEvent e) { rechercheDifferee.restart(); }
        });
        filtreRole.addActionListener(e -> {
            if (!actualisationFiltres) {
                charger();
            }
        });
        filtreCabinet.addActionListener(e -> {
            if (!actualisationFiltres) {
                charger();
            }
        });
    }

    private void charger() {
        String query = recherche.getText();
        RoleOption role = (RoleOption) filtreRole.getSelectedItem();
        String code = role == null ? null : role.code();
        CabinetOption cabinetOpt = (CabinetOption) filtreCabinet.getSelectedItem();
        Long cabinetFiltreId = cabinetOpt == null ? null : cabinetOpt.id();
        etat.setText("Chargement des utilisateurs…");
        etat.setForeground(UiColors.SECONDARY);
        retry.setVisible(false);
        controller.executer(this, service -> {
            var roles = service.listerRoles();
            var utilisateurs = service.rechercher(code, query);
            List<ma.dentalsoft.domain.CabinetMedical> cabinets = List.of();
            try {
                var cabService = ma.dentalsoft.config.ApplicationContext.getInstance()
                        .getBean(ma.dentalsoft.service.api.CabinetService.class);
                if (cabService != null) {
                    cabinets = cabService.listerCabinets();
                }
            } catch (Exception ex) {
                java.util.logging.Logger.getLogger(UtilisateursPanel.class.getName())
                        .log(java.util.logging.Level.WARNING, "Service cabinets indisponible", ex);
            }
            return new DonneesEcran(roles, utilisateurs, cabinets);
        }, donnees -> {
            actualiserRoles(donnees.roles());
            actualiserCabinets(donnees.cabinets());
            List<Utilisateur> filtres = donnees.utilisateurs();
            if (cabinetFiltreId != null) {
                if (cabinetFiltreId == -1L) {
                    filtres = filtres.stream().filter(u -> u.getCabinetId() == null).toList();
                } else {
                    filtres = filtres.stream().filter(u -> cabinetFiltreId.equals(u.getCabinetId())).toList();
                }
            }
            modele.setUtilisateurs(filtres);
            String messageSucces = dernierMessageSucces;
            dernierMessageSucces = null;
            if (filtres.isEmpty()) {
                etat.setText(messageSucces == null
                        ? "Aucun utilisateur ne correspond à votre recherche."
                        : messageSucces + " · Aucun utilisateur à afficher.");
            } else {
                etat.setText(messageSucces == null
                        ? filtres.size() + " utilisateur(s)"
                        : messageSucces + " · " + filtres.size() + " utilisateur(s)");
            }
            etat.setForeground(UiColors.SECONDARY);
            retry.setVisible(false);
        }, erreur -> afficherErreurChargement(erreur));
    }

    private void actualiserCabinets(List<ma.dentalsoft.domain.CabinetMedical> cabinets) {
        Long idSelectionne = filtreCabinet.getSelectedItem() instanceof CabinetOption opt ? opt.id() : null;
        actualisationFiltres = true;
        try {
            nomsCabinets.clear();
            filtreCabinet.removeAllItems();
            filtreCabinet.addItem(new CabinetOption(null, "Tous les cabinets"));
            for (var c : cabinets) {
                if (c != null && c.getId() != null) {
                    nomsCabinets.put(c.getId(), c.getNom());
                    filtreCabinet.addItem(new CabinetOption(c.getId(), c.getNom()));
                }
            }
            filtreCabinet.addItem(new CabinetOption(-1L, "Sans cabinet"));
            for (int i = 0; i < filtreCabinet.getItemCount(); i++) {
                if (java.util.Objects.equals(idSelectionne, filtreCabinet.getItemAt(i).id())) {
                    filtreCabinet.setSelectedIndex(i);
                    break;
                }
            }
        } finally {
            actualisationFiltres = false;
        }
    }

    private void actualiserRoles(List<Role> roles) {
        String codeSelectionne = filtreRole.getSelectedItem() instanceof RoleOption option
                ? option.code() : null;
        actualisationFiltres = true;
        try {
            filtreRole.removeAllItems();
            filtreRole.addItem(new RoleOption(null, "Tous"));
            roles.forEach(role -> filtreRole.addItem(new RoleOption(role.getCode(), role.getLibelle())));
            modele.setRoles(roles);
            for (int i = 0; i < filtreRole.getItemCount(); i++) {
                if (java.util.Objects.equals(codeSelectionne, filtreRole.getItemAt(i).code())) {
                    filtreRole.setSelectedIndex(i);
                    break;
                }
            }
        } finally {
            actualisationFiltres = false;
        }
    }

    private void afficherErreurChargement(Throwable erreur) {
        modele.setUtilisateurs(List.of());
        etat.setText("Impossible de charger les utilisateurs. Vérifiez la connexion puis réessayez.");
        etat.setForeground(ERROR);
        retry.setVisible(true);
    }

    private void ouvrirFormulaire(Utilisateur utilisateur) {
        var dialogue = new UtilisateurDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this), utilisateur,
                chargerRolesCourants(), (form, donnees) -> enregistrer(form, utilisateur, donnees));
        dialogue.setVisible(true);
    }

    private List<Role> chargerRolesCourants() {
        return modele.roles();
    }

    private void enregistrer(
            UtilisateurDialog dialogue, Utilisateur existant, UtilisateurDonnees donnees) {
        controller.executer(dialogue, service -> existant == null
                        ? service.creer(donnees)
                        : service.modifier(existant.getIdUtilisateur(), donnees),
                resultat -> {
                    dialogue.dispose();
                    dernierMessageSucces = existant == null
                            ? "Utilisateur créé avec succès"
                            : "Utilisateur modifié avec succès";
                    charger();
                }, erreur -> {
                    dialogue.afficherErreur(erreur.getMessage());
                });
    }

    private void afficherActions(int row) {
        if (row < 0 || row >= table.getRowCount()) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        Utilisateur utilisateur = modele.utilisateur(modelRow);
        table.setRowSelectionInterval(row, row);
        JPopupMenu menu = new JPopupMenu();
        JMenuItem modifier = new JMenuItem("Modifier");
        modifier.addActionListener(e -> ouvrirFormulaire(utilisateur));
        menu.add(modifier);
        JMenuItem actif = new JMenuItem(utilisateur.isActif() ? "Désactiver" : "Activer");
        actif.addActionListener(e -> modifierActif(utilisateur));
        menu.add(actif);
        JMenuItem reinitialiser = new JMenuItem("Réinitialiser le mot de passe");
        reinitialiser.addActionListener(e -> demanderNouveauMotDePasse(utilisateur));
        menu.add(reinitialiser);
        JMenuItem affecterCabinet = new JMenuItem("Affecter à un cabinet…");
        affecterCabinet.addActionListener(e -> demanderAffectationCabinet(utilisateur));
        menu.add(affecterCabinet);
        JMenuItem historique = new JMenuItem("Historique des connexions");
        historique.addActionListener(e -> new HistoriqueConnexionsDialog(
                javax.swing.SwingUtilities.getWindowAncestor(this), utilisateur, auditController)
                .setVisible(true));
        menu.add(historique);
        menu.addSeparator();
        JMenuItem supprimer = new JMenuItem("Supprimer");
        supprimer.setForeground(ERROR);
        supprimer.addActionListener(e -> confirmerSuppression(utilisateur));
        menu.add(supprimer);
        var rect = table.getCellRect(row, 5, true);
        menu.show(table, rect.x, rect.y + rect.height);
    }

    private void demanderAffectationCabinet(Utilisateur utilisateur) {
        if (nomsCabinets.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Aucun cabinet disponible.", "Cabinets", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<CabinetOption> options = new ArrayList<>();
        options.add(new CabinetOption(null, "— Aucun cabinet —"));
        CabinetOption current = options.get(0);
        for (var entry : nomsCabinets.entrySet()) {
            CabinetOption opt = new CabinetOption(entry.getKey(), entry.getValue());
            options.add(opt);
            if (entry.getKey().equals(utilisateur.getCabinetId())) {
                current = opt;
            }
        }
        Object choix = JOptionPane.showInputDialog(
                this,
                "Sélectionnez le cabinet pour " + utilisateur.getNomComplet() + " :",
                "Affecter à un cabinet",
                JOptionPane.QUESTION_MESSAGE,
                null,
                options.toArray(CabinetOption[]::new),
                current);
        if (!(choix instanceof CabinetOption opt)) {
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                var cabService = ma.dentalsoft.config.ApplicationContext.getInstance()
                        .getBean(ma.dentalsoft.service.api.CabinetService.class);
                cabService.affecterUtilisateurAuCabinet(utilisateur.getIdUtilisateur(), opt.id());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    dernierMessageSucces = "Cabinet mis à jour pour " + utilisateur.getNomComplet();
                    charger();
                } catch (Exception ex) {
                    afficherErreurChargement(ex);
                }
            }
        }.execute();
    }

    private void modifierActif(Utilisateur utilisateur) {
        controller.executer(this,
                service -> service.changerActif(utilisateur.getIdUtilisateur(), !utilisateur.isActif()),
                succes -> {
                    dernierMessageSucces = utilisateur.isActif()
                            ? "Utilisateur désactivé" : "Utilisateur activé";
                    charger();
                }, this::afficherErreurChargement);
    }

    private void demanderNouveauMotDePasse(Utilisateur utilisateur) {
        JPasswordField password = new JPasswordField(24);
        M1UiStyling.styleInput(password);
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(new JLabel("Nouveau mot de passe initial"), BorderLayout.NORTH);
        panel.add(password, BorderLayout.CENTER);
        int choix = JOptionPane.showConfirmDialog(this, panel,
                "Réinitialiser le mot de passe", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return;
        }
        String nouveau = new String(password.getPassword());
        password.setText("");
        controller.executer(this,
                service -> service.reinitialiserMotDePasse(utilisateur.getIdUtilisateur(), nouveau),
                succes -> {
                    dernierMessageSucces = "Mot de passe réinitialisé";
                    charger();
                }, this::afficherErreurChargement);
    }

    private void confirmerSuppression(Utilisateur utilisateur) {
        JButton supprimer = M1UiStyling.dangerButton("Supprimer");
        JButton annuler = ButtonFactory.create("Annuler", ButtonStyles.OUTLINED);
        Object[] options = {annuler, supprimer};
        int choix = JOptionPane.showOptionDialog(this,
                "Supprimer le compte de " + utilisateur.getNomComplet() + " ? Cette action est définitive.",
                "Confirmer la suppression", JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE, null, options, annuler);
        if (choix == 1) {
            controller.executer(this,
                    service -> service.supprimer(utilisateur.getIdUtilisateur()),
                    succes -> {
                        dernierMessageSucces = "Utilisateur supprimé";
                        charger();
                    }, this::afficherErreurChargement);
        }
    }

    private void exporterCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Exporter les utilisateurs");
        chooser.setSelectedFile(new java.io.File("utilisateurs.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        var cible = chooser.getSelectedFile().toPath();
        var utilisateurs = modele.utilisateurs();
        etat.setText("Export en cours…");
        setEnabledRecursif(this, false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws IOException {
                try (BufferedWriter writer = Files.newBufferedWriter(cible, StandardCharsets.UTF_8)) {
                    ecrireCsv(writer, utilisateurs);
                }
                return null;
            }

            @Override
            protected void done() {
                setEnabledRecursif(UtilisateursPanel.this, true);
                try {
                    get();
                    etat.setText("Export CSV terminé.");
                    etat.setForeground(UiColors.SECONDARY);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    etat.setText("L'export CSV a été interrompu.");
                    etat.setForeground(ERROR);
                } catch (java.util.concurrent.ExecutionException e) {
                    etat.setText("L'export CSV a échoué. Vérifiez le fichier de destination.");
                    etat.setForeground(ERROR);
                }
            }
        }.execute();
    }

    static void ecrireCsv(Writer writer, List<Utilisateur> utilisateurs) throws IOException {
        writer.write('\uFEFF');
        writer.write("Nom;Prénom;CIN;Spécialité;Identifiant;E-mail;Rôle;Statut");
        writer.write(System.lineSeparator());
        for (Utilisateur u : utilisateurs) {
            writer.write(csv(u.getNom()));
            writer.write(';');
            writer.write(csv(u.getPrenom()));
            writer.write(';');
            writer.write(csv(u.getCin()));
            writer.write(';');
            writer.write(csv(u instanceof Medecin m ? m.getSpecialite() : ""));
            writer.write(';');
            writer.write(csv(u.getLogin()));
            writer.write(';');
            writer.write(csv(u.getEmail()));
            writer.write(';');
            writer.write(csv(u.getRole().getLibelle()));
            writer.write(';');
            writer.write(csv(u.isActif() ? "Actif" : "Inactif"));
            writer.write(System.lineSeparator());
        }
    }

    private static String csv(String valeur) {
        String safe = valeur == null ? "" : valeur;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private static void setEnabledRecursif(Component component, boolean enabled) {
        component.setEnabled(enabled);
        if (component instanceof java.awt.Container container) {
            for (Component enfant : container.getComponents()) {
                setEnabledRecursif(enfant, enabled);
            }
        }
    }

    private record DonneesEcran(
            List<Role> roles,
            List<Utilisateur> utilisateurs,
            List<ma.dentalsoft.domain.CabinetMedical> cabinets) {}
    private record RoleOption(String code, String libelle) {
        @Override public String toString() { return libelle; }
    }
    private record CabinetOption(Long id, String nom) {
        @Override public String toString() { return nom; }
    }

    private static final class UtilisateurTableModel extends AbstractTableModel {
        private final String[] colonnes = {"Utilisateur", "Identifiant / e-mail", "Cabinet", "Rôle", "Statut", "Actions"};
        private List<Utilisateur> utilisateurs = List.of();
        private List<Role> roles = List.of();

        @Override public int getRowCount() { return utilisateurs.size(); }
        @Override public int getColumnCount() { return colonnes.length; }
        @Override public String getColumnName(int column) { return colonnes[column]; }
        @Override public Object getValueAt(int row, int column) { return utilisateurs.get(row); }
        @Override public boolean isCellEditable(int row, int column) { return column == 5; }

        private void setUtilisateurs(List<Utilisateur> resultat) {
            utilisateurs = List.copyOf(resultat);
            fireTableDataChanged();
        }
        private void setRoles(List<Role> resultat) { roles = List.copyOf(resultat); }
        private List<Role> roles() { return roles; }
        private Utilisateur utilisateur(int row) { return utilisateurs.get(row); }
        private List<Utilisateur> utilisateurs() { return utilisateurs; }
    }

    private final class CabinetRenderer extends JPanel implements TableCellRenderer {
        private final JLabel lbl = new JLabel();

        private CabinetRenderer() {
            super(new FlowLayout(FlowLayout.LEFT, 8, 12));
            lbl.setFont(UiTypography.body());
            add(lbl);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column) {
            Utilisateur u = (Utilisateur) value;
            String nom = u.getCabinetId() == null
                    ? "—"
                    : nomsCabinets.getOrDefault(u.getCabinetId(), "Cabinet #" + u.getCabinetId());
            lbl.setText(nom);
            lbl.setForeground(source.getForeground());
            setBackground(selected ? source.getSelectionBackground() : source.getBackground());
            setOpaque(true);
            return this;
        }
    }

    private final class IdentiteRenderer extends JPanel implements TableCellRenderer {
        private final AvatarBadge avatar = new AvatarBadge(38, false);
        private final JLabel nom = new JLabel();
        private final JLabel detail = new JLabel();

        private IdentiteRenderer() {
            super(new BorderLayout(10, 0));
            setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
            JPanel texts = new JPanel();
            texts.setOpaque(false);
            texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
            nom.setFont(UiTypography.bold(13));
            detail.setFont(UiTypography.caption());
            detail.setForeground(UiColors.SECONDARY);
            texts.add(nom);
            texts.add(detail);
            add(avatar, BorderLayout.WEST);
            add(texts, BorderLayout.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column) {
            Utilisateur u = (Utilisateur) value;
            avatar.setUtilisateur(u);
            nom.setText(u.getNomComplet());
            nom.setForeground(source.getForeground());
            String spec = u instanceof Medecin m && m.getSpecialite() != null
                    ? " · " + m.getSpecialite() : "";
            detail.setText("CIN " + nullToDash(u.getCin()) + spec);
            setBackground(selected ? source.getSelectionBackground() : source.getBackground());
            setOpaque(true);
            return this;
        }
    }

    private static final class ContactRenderer extends JPanel implements TableCellRenderer {
        private final JLabel login = new JLabel();
        private final JLabel email = new JLabel();

        private ContactRenderer() {
            super();
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
            login.setFont(UiTypography.body());
            email.setFont(UiTypography.caption());
            email.setForeground(UiColors.SECONDARY);
            add(login);
            add(email);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column) {
            Utilisateur u = (Utilisateur) value;
            login.setText(u.getLogin());
            login.setForeground(source.getForeground());
            email.setText(nullToDash(u.getEmail()));
            setBackground(selected ? source.getSelectionBackground() : source.getBackground());
            setOpaque(true);
            return this;
        }
    }

    private static final class RoleRenderer implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focus, int row, int column) {
            Utilisateur u = (Utilisateur) value;
            var style = switch (u.getRole().getCode()) {
                case Role.ADMIN -> BadgeStyles.INFO;
                case Role.MEDECIN -> BadgeStyles.SUCCESS;
                default -> BadgeStyles.NEUTRAL;
            };
            return new StatusBadge(u.getRole().getLibelle(), style);
        }
    }

    private static final class ActifRenderer implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focus, int row, int column) {
            Utilisateur u = (Utilisateur) value;
            return new StatusBadge(u.isActif() ? "Actif" : "Inactif",
                    u.isActif() ? BadgeStyles.SUCCESS : BadgeStyles.NEUTRAL);
        }
    }

    private final class ActionsRenderer extends JPanel implements TableCellRenderer {
        private final JButton bouton = ButtonFactory.create("Actions", ButtonStyles.OUTLINED);

        private ActionsRenderer() {
            super(new FlowLayout(FlowLayout.CENTER, 0, 4));
            setOpaque(true);
            add(bouton);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column) {
            setBackground(selected ? source.getSelectionBackground() : source.getBackground());
            return this;
        }
    }

    private final class ActionsEditor extends AbstractCellEditor implements TableCellEditor {
        private final JButton bouton = ButtonFactory.create("Actions", ButtonStyles.OUTLINED);
        private int row;

        private ActionsEditor() {
            bouton.addActionListener(e -> {
                fireEditingStopped();
                afficherActions(row);
            });
        }

        @Override public Object getCellEditorValue() { return null; }
        @Override public Component getTableCellEditorComponent(
                JTable source, Object value, boolean selected, int rowIndex, int column) {
            row = rowIndex;
            return bouton;
        }
    }

    private static String nullToDash(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    @FunctionalInterface
    private interface Enregistrement {
        void sauvegarder(UtilisateurDialog dialogue, UtilisateurDonnees donnees);
    }

    private static final class UtilisateurDialog extends JDialog {
        private final Utilisateur utilisateur;
        private final Enregistrement enregistrement;
        private final JComboBox<Role> role = new JComboBox<>();
        private final JTextField nom = new JTextField(18);
        private final JTextField prenom = new JTextField(18);
        private final JTextField cin = new JTextField(18);
        private final JComboBox<Sexe> sexe = new JComboBox<>(Sexe.values());
        private final JTextField naissance = new JTextField(18);
        private final JTextField telephone = new JTextField(18);
        private final JTextField email = new JTextField(18);
        private final JTextField adresse = new JTextField(18);
        private final JTextField login = new JTextField(18);
        private final JPasswordField motDePasse = new JPasswordField(18);
        private static final String[] SPECIALITES_DENTAIRES = {
                "",
                "Omnipratique",
                "Chirurgie dentaire",
                "Orthodontie",
                "Parodontologie",
                "Endodontie",
                "Implantologie",
                "Prothèse dentaire",
                "Pédodontie",
                "Chirurgie orale et maxillo-faciale",
                "Esthétique dentaire",
                "Radiologie dentaire"
        };
        private final JComboBox<String> specialite = new JComboBox<>(SPECIALITES_DENTAIRES);
        private final JComboBox<String> cnss = new JComboBox<>();
        private final JTextField commission = new JTextField(18);
        private final FormFieldPanel nomField = champ("Nom", nom, true);
        private final FormFieldPanel prenomField = champ("Prénom", prenom, true);
        private final FormFieldPanel cinField = champ("CIN", cin, true);
        private final FormFieldPanel telephoneField = champ("Téléphone", telephone, true);
        private final FormFieldPanel emailField = champ("E-mail", email, true);
        private final FormFieldPanel loginField = champ("Identifiant", login, true);
        private final FormFieldPanel motDePasseField;
        private final FormFieldPanel naissanceField = champ("Date de naissance", naissance, false);
        private final FormFieldPanel adresseField = champ("Adresse", adresse, false);
        private final FormFieldPanel specialiteField = champ("Spécialité", specialite, true);
        private final FormFieldPanel cnssField = champ("Assurance", cnss, true);
        private final FormFieldPanel commissionField = champ("Commission (%)", commission, true);
        private final JLabel erreur = new JLabel(" ");
        private final JPanel specific = new JPanel(new GridBagLayout());

        private UtilisateurDialog(
                java.awt.Window owner,
                Utilisateur utilisateur,
                List<Role> roles,
                Enregistrement enregistrement) {
            super(owner, utilisateur == null ? "Nouvel utilisateur" : "Modifier l'utilisateur",
                    ModalityType.APPLICATION_MODAL);
            this.utilisateur = utilisateur;
            this.enregistrement = enregistrement;
            List.of(nom, prenom, cin, naissance, telephone, email, adresse, login,
                    motDePasse, specialite, cnss, commission, sexe, role)
                    .forEach(M1UiStyling::styleInput);
            this.motDePasseField = champ("Mot de passe initial", creerControleMotDePasse(),
                    utilisateur == null);
            this.motDePasseField.setVisible(utilisateur == null);
            setDefaultCloseOperation(DISPOSE_ON_CLOSE);
            setSize(ma.dentalsoft.ui.theme.UiTheme.fitToScreen(780, 720));
            setLocationRelativeTo(owner);
            remplirRoles(roles);
            configurerSpecialites();
            remplirAssurances();
            construire();
            if (utilisateur != null) {
                remplirUtilisateur(utilisateur);
            }
            role.addActionListener(e -> afficherSpecificites());
            role.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(
                        javax.swing.JList<?> list, Object value, int index,
                        boolean selected, boolean cellHasFocus) {
                    super.getListCellRendererComponent(list, value, index, selected, cellHasFocus);
                    if (value instanceof Role roleValue) {
                        setText(roleValue.getLibelle());
                    }
                    return this;
                }
            });
            afficherSpecificites();
        }

        private void remplirRoles(List<Role> roles) {
            roles.forEach(role::addItem);
        }

        private void configurerSpecialites() {
            specialite.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(
                        javax.swing.JList<?> list, Object value, int index,
                        boolean selected, boolean cellHasFocus) {
                    super.getListCellRendererComponent(list, value, index, selected, cellHasFocus);
                    String texte = value == null ? "" : value.toString();
                    setText(texte.isBlank() ? "— Sélectionner une spécialité —" : texte);
                    return this;
                }
            });
        }

        private void remplirAssurances() {
            cnss.removeAllItems();
            cnss.addItem("");
            try {
                var service = ma.dentalsoft.config.ApplicationContext.getInstance()
                        .getBean(ma.dentalsoft.service.api.AssuranceService.class);
                if (service != null) {
                    var assurances = service.lister();
                    if (assurances != null) {
                        for (var assurance : assurances) {
                            if (assurance != null && assurance.getLibelle() != null
                                    && !assurance.getLibelle().isBlank()) {
                                cnss.addItem(assurance.getLibelle().trim());
                            }
                        }
                    }
                }
            } catch (Exception ex) {
                java.util.logging.Logger.getLogger(UtilisateursPanel.class.getName())
                        .log(java.util.logging.Level.WARNING, "Impossible de charger les assurances", ex);
            }
            cnss.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(
                        javax.swing.JList<?> list, Object value, int index,
                        boolean selected, boolean cellHasFocus) {
                    super.getListCellRendererComponent(list, value, index, selected, cellHasFocus);
                    String texte = value == null ? "" : value.toString();
                    setText(texte.isBlank() ? "— Sélectionner une assurance —" : texte);
                    return this;
                }
            });
        }

        private void construire() {
            JPanel racine = new JPanel(new BorderLayout(12, 12));
            racine.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
            racine.setBackground(UiColors.BACKGROUND);
            JLabel titre = new JLabel(getTitle());
            titre.setFont(UiTypography.sectionTitle());
            titre.setForeground(UiColors.PRIMARY);
            racine.add(titre, BorderLayout.NORTH);

            JPanel formulaire = new JPanel();
            formulaire.setOpaque(false);
            formulaire.setLayout(new BoxLayout(formulaire, BoxLayout.Y_AXIS));
            formulaire.add(bloc("Identité civile et coordonnées",
                    champGrille(nomField, prenomField, cinField, champ("Sexe", sexe, false),
                            naissanceField, telephoneField, emailField, adresseField)));
            JPanel compte = champGrille(loginField, motDePasseField, champ("Rôle", role, true));
            formulaire.add(Box.createVerticalStrut(10));
            formulaire.add(bloc("Compte et sécurité", compte));
            formulaire.add(Box.createVerticalStrut(10));
            formulaire.add(bloc("Spécificités selon le rôle", specific));
            JScrollPane scroll = new JScrollPane(formulaire);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            racine.add(scroll, BorderLayout.CENTER);

            JPanel pied = new JPanel(new BorderLayout());
            pied.setOpaque(false);
            erreur.setForeground(UtilisateursPanel.ERROR);
            pied.add(erreur, BorderLayout.CENTER);
            JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            boutons.setOpaque(false);
            JButton annuler = ButtonFactory.create("Annuler", ButtonStyles.OUTLINED);
            annuler.addActionListener(e -> dispose());
            JButton enregistrer = ButtonFactory.create(
                    utilisateur == null ? "Enregistrer l'utilisateur" : "Enregistrer les modifications",
                    ButtonStyles.SECONDARY);
            enregistrer.setPreferredSize(new Dimension(210, 40));
            enregistrer.addActionListener(e -> sauvegarder());
            boutons.add(annuler);
            boutons.add(enregistrer);
            pied.add(boutons, BorderLayout.EAST);
            racine.add(pied, BorderLayout.SOUTH);
            setContentPane(racine);
        }

        private JComponent creerControleMotDePasse() {
            JPanel conteneur = new JPanel(new BorderLayout(4, 0));
            conteneur.setOpaque(false);
            conteneur.add(motDePasse, BorderLayout.CENTER);
            JButton oeil = ButtonFactory.create("Afficher", ButtonStyles.OUTLINED);
            oeil.addActionListener(e -> {
                boolean afficher = motDePasse.getEchoChar() != (char) 0;
                motDePasse.setEchoChar(afficher ? (char) 0 : '•');
                oeil.setText(afficher ? "Masquer" : "Afficher");
            });
            conteneur.add(oeil, BorderLayout.EAST);
            conteneur.setVisible(utilisateur == null);
            return conteneur;
        }

        private JPanel bloc(String titre, JComponent contenu) {
            CardPanel bloc = M1UiStyling.glassCard(new BorderLayout(0, 10), 14, 10);
            JLabel label = new JLabel(titre);
            label.setFont(UiTypography.bold(14));
            label.setForeground(UiColors.PRIMARY);
            bloc.add(label, BorderLayout.NORTH);
            bloc.add(contenu, BorderLayout.CENTER);
            JPanel wrapper = new JPanel(new BorderLayout());
            wrapper.setOpaque(false);
            wrapper.add(bloc);
            return wrapper;
        }

        private JPanel champGrille(FormFieldPanel... fields) {
            JPanel grille = new JPanel(new GridBagLayout());
            grille.setOpaque(false);
            for (int i = 0; i < fields.length; i++) {
                GridBagConstraints gbc = new GridBagConstraints();
                gbc.gridx = i % 2;
                gbc.gridy = i / 2;
                gbc.weightx = 1;
                gbc.fill = GridBagConstraints.HORIZONTAL;
                gbc.insets = new Insets(5, 5, 5, 9);
                grille.add(fields[i], gbc);
            }
            return grille;
        }

        private void afficherSpecificites() {
            specific.removeAll();
            Role choisi = (Role) role.getSelectedItem();
            if (choisi != null && Role.MEDECIN.equals(choisi.getCode())) {
                specific.add(specialiteField, contrainte(0));
            } else if (choisi != null && Role.SECRETAIRE.equals(choisi.getCode())) {
                specific.add(cnssField, contrainte(0));
                specific.add(commissionField, contrainte(1));
            } else {
                JLabel aucun = new JLabel("Aucune information spécifique pour ce rôle.");
                aucun.setForeground(UiColors.SECONDARY);
                specific.add(aucun, contrainte(0));
            }
            specific.revalidate();
            specific.repaint();
        }

        private GridBagConstraints contrainte(int colonne) {
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = colonne;
            gbc.gridy = 0;
            gbc.weightx = 1;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.insets = new Insets(5, 5, 5, 9);
            return gbc;
        }

        private void remplirUtilisateur(Utilisateur u) {
            nom.setText(u.getNom());
            prenom.setText(u.getPrenom());
            cin.setText(u.getCin());
            sexe.setSelectedItem(u.getSexe());
            naissance.setText(u.getDateNaissance() == null ? "" : DATE.format(u.getDateNaissance()));
            telephone.setText(u.getTelephone());
            email.setText(u.getEmail());
            adresse.setText(u.getAdresse());
            login.setText(u.getLogin());
            for (int i = 0; i < role.getItemCount(); i++) {
                if (role.getItemAt(i).getIdRole().equals(u.getRole().getIdRole())) {
                    role.setSelectedIndex(i);
                    break;
                }
            }
            if (u instanceof Medecin medecin) {
                selectionnerDansCombo(specialite, medecin.getSpecialite());
            } else if (u instanceof Secretaire secretaire) {
                selectionnerDansCombo(cnss, secretaire.getNumCnss());
                commission.setText(secretaire.getCommission() == null
                        ? "" : secretaire.getCommission().toString());
            }
        }

        private void selectionnerDansCombo(JComboBox<String> combo, String valeur) {
            if (valeur == null || valeur.isBlank()) {
                combo.setSelectedIndex(0);
                return;
            }
            String cible = valeur.trim();
            for (int i = 0; i < combo.getItemCount(); i++) {
                if (cible.equalsIgnoreCase(combo.getItemAt(i))) {
                    combo.setSelectedIndex(i);
                    return;
                }
            }
            // Conserver une éventuelle ancienne valeur sans la perdre.
            combo.addItem(cible);
            combo.setSelectedItem(cible);
        }

        private void sauvegarder() {
            effacerErreurs();
            boolean valide = true;
            valide &= exiger(nomField, nom.getText(), "Le nom est obligatoire.");
            valide &= exiger(prenomField, prenom.getText(), "Le prénom est obligatoire.");
            valide &= exiger(cinField, cin.getText(), "Le CIN est obligatoire.");
            valide &= exiger(telephoneField, telephone.getText(), "Le téléphone est obligatoire.");
            valide &= exiger(emailField, email.getText(), "L'e-mail est obligatoire.");
            if (!email.getText().trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                emailField.setError("Adresse e-mail invalide.");
                valide = false;
            }
            valide &= exiger(loginField, login.getText(), "L'identifiant est obligatoire.");
            if (utilisateur == null) {
                valide &= exiger(motDePasseField, new String(motDePasse.getPassword()),
                        "Le mot de passe initial est obligatoire.");
            }
            Role choisi = (Role) role.getSelectedItem();
            if (choisi == null) {
                erreur.setText("Sélectionnez un rôle.");
                valide = false;
            }
            LocalDate date = null;
            if (!naissance.getText().isBlank()) {
                try {
                    date = LocalDate.parse(naissance.getText().trim(), DATE);
                } catch (DateTimeParseException e) {
                    naissanceField.setError("Utilisez le format jj/mm/aaaa.");
                    valide = false;
                }
            }
            String spec = null;
            String numeroCnss = null;
            Double taux = null;
            if (choisi != null && Role.MEDECIN.equals(choisi.getCode())) {
                String specChoisie = specialite.getSelectedItem() == null
                        ? "" : specialite.getSelectedItem().toString().trim();
                valide &= exiger(specialiteField, specChoisie, "La spécialité est obligatoire.");
                spec = specChoisie;
            } else if (choisi != null && Role.SECRETAIRE.equals(choisi.getCode())) {
                String assuranceChoisie = cnss.getSelectedItem() == null
                        ? "" : cnss.getSelectedItem().toString().trim();
                valide &= exiger(cnssField, assuranceChoisie, "L'assurance est obligatoire.");
                valide &= exiger(commissionField, commission.getText(), "La commission est obligatoire.");
                numeroCnss = assuranceChoisie;
                try {
                    taux = Double.valueOf(commission.getText().trim().replace(',', '.'));
                } catch (NumberFormatException e) {
                    commissionField.setError("Saisissez un pourcentage valide.");
                    valide = false;
                }
                if (taux != null && (taux < 0 || taux > 100)) {
                    commissionField.setError("La commission doit être comprise entre 0 et 100 %.");
                    valide = false;
                }
            }
            if (!valide) {
                return;
            }
            var donnees = new UtilisateurDonnees(
                    nom.getText().trim(), prenom.getText().trim(), cin.getText().trim(),
                    (Sexe) sexe.getSelectedItem(), date, telephone.getText().trim(),
                    email.getText().trim(), login.getText().trim(),
                    utilisateur == null ? new String(motDePasse.getPassword()) : null,
                    choisi.getIdRole(), adresse.getText().trim(), spec, numeroCnss, taux);
            erreur.setText(" ");
            enregistrement.sauvegarder(this, donnees);
            motDePasse.setText("");
        }

        private boolean exiger(FormFieldPanel field, String value, String message) {
            if (value == null || value.isBlank()) {
                field.setError(message);
                return false;
            }
            return true;
        }

        private void effacerErreurs() {
            List.of(nomField, prenomField, cinField, telephoneField, emailField, loginField,
                    motDePasseField, naissanceField, adresseField, specialiteField,
                    cnssField, commissionField).forEach(FormFieldPanel::clearError);
            erreur.setText(" ");
        }

        private void afficherErreur(String message) {
            erreur.setText(message == null || message.isBlank()
                    ? "L'opération a échoué." : message);
        }

        private static FormFieldPanel champ(String label, JComponent input, boolean required) {
            return new FormFieldPanel(label, input, required);
        }
    }
}
