package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.CabinetMedical;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Secretaire;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.service.api.UtilisateurService;
import ma.dentalsoft.ui.controllers.CabinetController;
import ma.dentalsoft.ui.theme.UiColors;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Écran Administrateur de gestion multi-cabinet et d'affectation médecin ↔ secrétaires.
 * Aucun SQL dans l'interface : passe exclusivement par CabinetController et UtilisateurService.
 */
public class CabinetsPanel extends JPanel {

    private final CabinetController cabinetController;
    private final UtilisateurService utilisateurService;

    private final DefaultTableModel cabinetModel = new DefaultTableModel(
            new String[]{"ID", "Nom du cabinet", "Email", "Téléphone", "Adresse"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable cabinetTable = new JTable(cabinetModel);
    private List<CabinetMedical> cabinets = new ArrayList<>();

    private final JComboBox<UserItem> comboMedecins = new JComboBox<>();
    private final JComboBox<UserItem> comboSecretaires = new JComboBox<>();
    private final DefaultListModel<UserItem> assocModel = new DefaultListModel<>();
    private final JList<UserItem> assocList = new JList<>(assocModel);

    private final JComboBox<UserItem> comboUtilisateurCabinet = new JComboBox<>();
    private final JComboBox<CabinetMedical> comboTargetCabinet = new JComboBox<>();

    private final JLabel statusLabel = new JLabel(" ");
    private Map<Long, Utilisateur> usersById = new HashMap<>();

    public CabinetsPanel(CabinetController cabinetController, UtilisateurService utilisateurService) {
        this.cabinetController = cabinetController;
        this.utilisateurService = utilisateurService;

        setLayout(new BorderLayout(16, 16));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        add(creerEnTete(), BorderLayout.NORTH);
        add(creerCorps(), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        rafraichirTout();
    }

    private JPanel creerEnTete() {
        JPanel header = new JPanel(new BorderLayout(12, 6));
        header.setOpaque(false);

        JPanel titles = new JPanel(new BorderLayout(0, 4));
        titles.setOpaque(false);
        JLabel title = new JLabel("Gestion multi-cabinets & équipes");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(UiColors.PRIMARY);
        JLabel sub = new JLabel("Administrez plusieurs cabinets médicaux et associez plusieurs secrétaires à chaque médecin.");
        sub.setForeground(UiColors.SECONDARY);
        titles.add(title, BorderLayout.NORTH);
        titles.add(sub, BorderLayout.SOUTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton btnNouveau = createPrimaryButton("+ Nouveau cabinet");
        btnNouveau.addActionListener(e -> ouvrirDialogCabinet(null));
        JButton btnModifier = createSecondaryButton("Modifier");
        btnModifier.addActionListener(e -> {
            int row = cabinetTable.getSelectedRow();
            if (row < 0 || row >= cabinets.size()) {
                JOptionPane.showMessageDialog(this, "Sélectionnez un cabinet à modifier.");
                return;
            }
            ouvrirDialogCabinet(cabinets.get(row));
        });
        JButton btnRefresh = createSecondaryButton("Actualiser");
        btnRefresh.addActionListener(e -> rafraichirTout());

        actions.add(btnNouveau);
        actions.add(btnModifier);
        actions.add(btnRefresh);

        header.add(titles, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JSplitPane creerCorps() {
        JPanel leftCard = createCardPanel(new BorderLayout(8, 8));
        JLabel lblCab = new JLabel("Cabinets médicaux");
        lblCab.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblCab.setForeground(UiColors.PRIMARY);
        leftCard.add(lblCab, BorderLayout.NORTH);

        cabinetTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        cabinetTable.setRowHeight(32);
        leftCard.add(new JScrollPane(cabinetTable), BorderLayout.CENTER);

        // Affectation d'un utilisateur à un cabinet
        JPanel assignBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        assignBar.setOpaque(false);
        assignBar.add(new JLabel("Utilisateur :"));
        comboUtilisateurCabinet.setPreferredSize(new Dimension(180, 30));
        assignBar.add(comboUtilisateurCabinet);
        assignBar.add(new JLabel("Cabinet :"));
        comboTargetCabinet.setPreferredSize(new Dimension(160, 30));
        assignBar.add(comboTargetCabinet);
        JButton btnAffecter = createPrimaryButton("Affecter");
        btnAffecter.addActionListener(e -> affecterUtilisateur());
        assignBar.add(btnAffecter);
        leftCard.add(assignBar, BorderLayout.SOUTH);

        // Panneau droit : associations médecin <-> secrétaires (1-N)
        JPanel rightCard = createCardPanel(new BorderLayout(10, 10));
        JLabel lblTeam = new JLabel("Secrétaires par médecin (multi-secrétaires)");
        lblTeam.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTeam.setForeground(UiColors.PRIMARY);

        JPanel topMed = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        topMed.setOpaque(false);
        topMed.add(new JLabel("Médecin :"));
        comboMedecins.setPreferredSize(new Dimension(220, 30));
        comboMedecins.addActionListener(e -> chargerSecretairesDuMedecinSelectionne());
        topMed.add(comboMedecins);

        JPanel northRight = new JPanel(new BorderLayout(4, 6));
        northRight.setOpaque(false);
        northRight.add(lblTeam, BorderLayout.NORTH);
        northRight.add(topMed, BorderLayout.SOUTH);
        rightCard.add(northRight, BorderLayout.NORTH);

        assocList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        assocList.setFixedCellHeight(30);
        rightCard.add(new JScrollPane(assocList), BorderLayout.CENTER);

        JPanel bottomRight = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bottomRight.setOpaque(false);
        comboSecretaires.setPreferredSize(new Dimension(190, 30));
        JButton btnAddSec = createPrimaryButton("+ Associer");
        btnAddSec.addActionListener(e -> associerSecretaire());
        JButton btnDelSec = createSecondaryButton("Retirer");
        btnDelSec.addActionListener(e -> dissocierSecretaire());
        bottomRight.add(comboSecretaires);
        bottomRight.add(btnAddSec);
        bottomRight.add(btnDelSec);
        rightCard.add(bottomRight, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftCard, rightCard);
        split.setResizeWeight(0.55);
        split.setBorder(null);
        split.setOpaque(false);
        return split;
    }

    public void rafraichirTout() {
        statusLabel.setText("Chargement des cabinets et des utilisateurs...");
        new SwingWorker<LoadResult, Void>() {
            @Override
            protected LoadResult doInBackground() throws Exception {
                List<CabinetMedical> cabs = cabinetController.listerCabinets();
                List<Utilisateur> users = utilisateurService != null ? utilisateurService.rechercher(null, null) : List.of();
                return new LoadResult(cabs, users);
            }

            @Override
            protected void done() {
                try {
                    LoadResult res = get();
                    cabinets = res.cabinets();
                    cabinetModel.setRowCount(0);
                    DefaultComboBoxModel<CabinetMedical> cabCombo = new DefaultComboBoxModel<>();
                    for (CabinetMedical c : cabinets) {
                        cabinetModel.addRow(new Object[]{
                                c.getId(), c.getNom(),
                                c.getEmail() != null ? c.getEmail() : "",
                                c.getTelephone1() != null ? c.getTelephone1() : "",
                                c.getAdresse() != null ? c.getAdresse() : ""
                        });
                        cabCombo.addElement(c);
                    }
                    comboTargetCabinet.setModel(cabCombo);

                    usersById.clear();
                    DefaultComboBoxModel<UserItem> medModel = new DefaultComboBoxModel<>();
                    DefaultComboBoxModel<UserItem> secModel = new DefaultComboBoxModel<>();
                    DefaultComboBoxModel<UserItem> allModel = new DefaultComboBoxModel<>();
                    for (Utilisateur u : res.users()) {
                        usersById.put(u.getIdUtilisateur(), u);
                        UserItem item = new UserItem(u.getIdUtilisateur(),
                                u.getNomComplet() + " (" + u.getRole().getCode() + ")");
                        allModel.addElement(item);
                        if (u instanceof Medecin) medModel.addElement(item);
                        if (u instanceof Secretaire) secModel.addElement(item);
                    }
                    comboUtilisateurCabinet.setModel(allModel);
                    comboMedecins.setModel(medModel);
                    comboSecretaires.setModel(secModel);
                    statusLabel.setText(cabinets.size() + " cabinet(s) chargé(s).");
                    chargerSecretairesDuMedecinSelectionne();
                } catch (Exception ex) {
                    statusLabel.setText("Erreur de chargement : " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void chargerSecretairesDuMedecinSelectionne() {
        UserItem med = (UserItem) comboMedecins.getSelectedItem();
        assocModel.clear();
        if (med == null) return;
        new SwingWorker<List<Long>, Void>() {
            @Override
            protected List<Long> doInBackground() throws Exception {
                return cabinetController.listerSecretairesDuMedecin(med.id());
            }

            @Override
            protected void done() {
                try {
                    assocModel.clear();
                    for (Long secId : get()) {
                        Utilisateur u = usersById.get(secId);
                        String label = u != null ? u.getNomComplet() + " (" + u.getLogin() + ")" : ("Secrétaire #" + secId);
                        assocModel.addElement(new UserItem(secId, label));
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Erreur : " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void affecterUtilisateur() {
        UserItem user = (UserItem) comboUtilisateurCabinet.getSelectedItem();
        CabinetMedical cab = (CabinetMedical) comboTargetCabinet.getSelectedItem();
        if (user == null || cab == null) return;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                cabinetController.affecterUtilisateurAuCabinet(user.id(), cab.getId());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusLabel.setText("Utilisateur affecté au cabinet " + cab.getNom() + ".");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(CabinetsPanel.this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void associerSecretaire() {
        UserItem med = (UserItem) comboMedecins.getSelectedItem();
        UserItem sec = (UserItem) comboSecretaires.getSelectedItem();
        if (med == null || sec == null) return;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                cabinetController.associerSecretaire(med.id(), sec.id());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusLabel.setText("Secrétaire associée au médecin.");
                    chargerSecretairesDuMedecinSelectionne();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(CabinetsPanel.this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void dissocierSecretaire() {
        UserItem med = (UserItem) comboMedecins.getSelectedItem();
        UserItem sec = assocList.getSelectedValue();
        if (med == null || sec == null) return;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                cabinetController.dissocierSecretaire(med.id(), sec.id());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusLabel.setText("Association retirée.");
                    chargerSecretairesDuMedecinSelectionne();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(CabinetsPanel.this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void ouvrirDialogCabinet(CabinetMedical existant) {
        Frame owner = (Frame) SwingUtilities.getWindowAncestor(this);
        JDialog dlg = new JDialog(owner, existant == null ? "Nouveau cabinet médical" : "Modifier le cabinet", true);
        dlg.setLayout(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;

        JTextField tfNom = new JTextField(existant != null ? existant.getNom() : "", 24);
        JTextField tfEmail = new JTextField(existant != null && existant.getEmail() != null ? existant.getEmail() : "", 24);
        JTextField tfTel = new JTextField(existant != null && existant.getTelephone1() != null ? existant.getTelephone1() : "", 24);
        JTextField tfAdresse = new JTextField(existant != null && existant.getAdresse() != null ? existant.getAdresse() : "", 24);

        ajouterChamp(form, g, 0, "Nom * :", tfNom);
        ajouterChamp(form, g, 1, "Email :", tfEmail);
        ajouterChamp(form, g, 2, "Téléphone :", tfTel);
        ajouterChamp(form, g, 3, "Adresse :", tfAdresse);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        JButton btnAnnuler = createSecondaryButton("Annuler");
        btnAnnuler.addActionListener(e -> dlg.dispose());
        JButton btnSave = createPrimaryButton("Enregistrer");
        btnSave.addActionListener(e -> {
            CabinetMedical c = existant != null ? existant : new CabinetMedical();
            c.setNom(tfNom.getText());
            c.setEmail(tfEmail.getText());
            c.setTelephone1(tfTel.getText());
            c.setAdresse(tfAdresse.getText());
            btnSave.setEnabled(false);
            new SwingWorker<CabinetMedical, Void>() {
                @Override
                protected CabinetMedical doInBackground() throws Exception {
                    return existant == null
                            ? cabinetController.creerCabinet(c)
                            : cabinetController.modifierCabinet(c);
                }

                @Override
                protected void done() {
                    btnSave.setEnabled(true);
                    try {
                        get();
                        dlg.dispose();
                        rafraichirTout();
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(dlg, ex.getMessage(), "Validation", JOptionPane.WARNING_MESSAGE);
                    }
                }
            }.execute();
        });
        footer.add(btnAnnuler);
        footer.add(btnSave);

        dlg.add(form, BorderLayout.CENTER);
        dlg.add(footer, BorderLayout.SOUTH);
        dlg.pack();
        dlg.setLocationRelativeTo(this);
        dlg.setVisible(true);
    }

    private static void ajouterChamp(JPanel form, GridBagConstraints g, int row, String label, JTextField field) {
        g.gridx = 0; g.gridy = row; g.weightx = 0;
        form.add(new JLabel(label), g);
        g.gridx = 1; g.weightx = 1;
        form.add(field, g);
    }

    private static JButton createPrimaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setBackground(UiColors.PRIMARY);
        btn.setForeground(java.awt.Color.WHITE);
        btn.setFocusPainted(false);
        return btn;
    }

    private static JButton createSecondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFocusPainted(false);
        return btn;
    }

    private static JPanel createCardPanel(java.awt.LayoutManager layout) {
        JPanel card = new JPanel(layout);
        card.setBackground(UiColors.SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiColors.BORDER, 1, true),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        return card;
    }

    private record LoadResult(List<CabinetMedical> cabinets, List<Utilisateur> users) {}
    private record UserItem(Long id, String label) {
        @Override public String toString() { return label; }
    }
}
