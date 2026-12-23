package ma.dentalsoft.ui.views;

import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.MessageController;
import ma.dentalsoft.ui.controllers.MessageController.DestinataireOption;
import ma.dentalsoft.ui.controllers.MessageController.MessageItem;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;

/**
 * Messagerie interne du cabinet (Admin, Médecin, Secrétaire) s'appuyant sur {@link MessageController}.
 */
public final class MessagesPanel extends JPanel {

    private final SessionManager session;
    private final MessageController controller;
    private final IntConsumer onUnreadCountChanged;

    private final DefaultTableModel recusModel = modeleNonEditable("État", "De", "Objet", "Date");
    private final DefaultTableModel envoyesModel = modeleNonEditable("À", "Objet", "Date", "État");
    private final JTable tableRecus = new JTable(recusModel);
    private final JTable tableEnvoyes = new JTable(envoyesModel);
    private final JLabel lblDetailObjet = new JLabel("Sélectionnez un message pour le lire");
    private final JLabel lblDetailMeta = new JLabel(" ");
    private final JTextArea txtDetailContenu = new JTextArea();
    private final JLabel lblStatut = new JLabel(" ");
    private final JTabbedPane onglets = new JTabbedPane();

    private List<MessageItem> recus = List.of();
    private List<MessageItem> envoyes = List.of();

    public MessagesPanel(SessionManager session, IntConsumer onUnreadCountChanged) {
        this(session, new MessageController(), onUnreadCountChanged);
    }

    public MessagesPanel(SessionManager session, MessageController controller, IntConsumer onUnreadCountChanged) {
        this.session = Objects.requireNonNull(session, "session");
        this.controller = Objects.requireNonNull(controller, "controller");
        this.onUnreadCountChanged = onUnreadCountChanged;
        initUi();
        charger();
    }

    public static int compterNonLus(Long userId) {
        return new MessageController().compterNonLus(userId);
    }

    private void initUi() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel titre = new JLabel("Messagerie interne");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sous = new JLabel("Échangez rapidement entre l'administration, les médecins et le secrétariat.");
        sous.setFont(UiTypography.body());
        sous.setForeground(UiColors.SECONDARY);

        JPanel titres = new JPanel(new BorderLayout(0, 2));
        titres.setOpaque(false);
        titres.add(titre, BorderLayout.NORTH);
        titres.add(sous, BorderLayout.SOUTH);

        JButton btnNouveau = ButtonFactory.create("+ Nouveau message", ButtonStyles.PRIMARY);
        JButton btnMarquerLu = ButtonFactory.create("Marquer comme lu", ButtonStyles.OUTLINED);
        JButton btnSupprimer = ButtonFactory.create("Supprimer", ButtonStyles.DANGER);
        JButton btnActualiser = ButtonFactory.create("Actualiser", ButtonStyles.SECONDARY);

        btnNouveau.addActionListener(e -> ouvrirComposition());
        btnMarquerLu.addActionListener(e -> marquerSelectionLu());
        btnSupprimer.addActionListener(e -> supprimerSelection());
        btnActualiser.addActionListener(e -> charger());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(btnNouveau);
        actions.add(btnMarquerLu);
        actions.add(btnSupprimer);
        actions.add(btnActualiser);

        JPanel entete = new JPanel(new BorderLayout(12, 0));
        entete.setOpaque(false);
        entete.add(titres, BorderLayout.WEST);
        entete.add(actions, BorderLayout.EAST);
        add(entete, BorderLayout.NORTH);

        tableRecus.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableEnvoyes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableStyler.applyTo(tableRecus);
        TableStyler.applyTo(tableEnvoyes);

        tableRecus.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                afficherSelection(true);
            }
        });
        tableEnvoyes.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                afficherSelection(false);
            }
        });

        onglets.addTab("Boîte de réception", new JScrollPane(tableRecus));
        onglets.addTab("Messages envoyés", new JScrollPane(tableEnvoyes));

        CardPanel carteListe = new CardPanel(new BorderLayout(0, 8), 14, 14);
        carteListe.add(onglets, BorderLayout.CENTER);
        lblStatut.setFont(UiTypography.caption());
        lblStatut.setForeground(UiColors.SECONDARY);
        carteListe.add(lblStatut, BorderLayout.SOUTH);

        CardPanel carteDetail = new CardPanel(new BorderLayout(0, 10), 18, 14);
        lblDetailObjet.setFont(UiTypography.sectionTitle());
        lblDetailObjet.setForeground(UiColors.PRIMARY);
        lblDetailMeta.setFont(UiTypography.caption());
        lblDetailMeta.setForeground(UiColors.SECONDARY);

        JPanel enteteDetail = new JPanel(new BorderLayout(0, 4));
        enteteDetail.setOpaque(false);
        enteteDetail.add(lblDetailObjet, BorderLayout.NORTH);
        enteteDetail.add(lblDetailMeta, BorderLayout.SOUTH);

        txtDetailContenu.setEditable(false);
        txtDetailContenu.setLineWrap(true);
        txtDetailContenu.setWrapStyleWord(true);
        txtDetailContenu.setFont(UiTypography.body());
        txtDetailContenu.setBackground(UiColors.SURFACE);
        txtDetailContenu.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        carteDetail.add(enteteDetail, BorderLayout.NORTH);
        carteDetail.add(new JScrollPane(txtDetailContenu), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, carteListe, carteDetail);
        split.setResizeWeight(0.55);
        split.setBorder(BorderFactory.createEmptyBorder());
        add(split, BorderLayout.CENTER);
    }

    private void charger() {
        Long userId = session.getUtilisateur() == null ? null : session.getUtilisateur().getIdUtilisateur();
        if (userId == null) {
            return;
        }
        lblStatut.setText("Chargement…");
        new SwingWorker<List<List<MessageItem>>, Void>() {
            @Override
            protected List<List<MessageItem>> doInBackground() {
                try {
                    return List.of(controller.listerRecus(userId), controller.listerEnvoyes(userId));
                } catch (SQLException ignored) {
                    return List.of(List.of(), List.of());
                }
            }

            @Override
            protected void done() {
                try {
                    var res = get();
                    recus = res.get(0);
                    envoyes = res.get(1);
                    recusModel.setRowCount(0);
                    int nonLus = 0;
                    for (MessageItem m : recus) {
                        if (!m.lu()) {
                            nonLus++;
                        }
                        recusModel.addRow(new Object[]{m.lu() ? "Lu" : "● Non lu", m.correspondant(), m.objet(), m.date()});
                    }
                    envoyesModel.setRowCount(0);
                    for (MessageItem m : envoyes) {
                        envoyesModel.addRow(new Object[]{m.correspondant(), m.objet(), m.date(), m.lu() ? "Lu" : "Non lu"});
                    }
                    lblStatut.setText(nonLus + " non lu(s) · " + recus.size() + " reçu(s) · " + envoyes.size() + " envoyé(s)");
                    if (onUnreadCountChanged != null) {
                        onUnreadCountChanged.accept(nonLus);
                    }
                } catch (Exception ex) {
                    lblStatut.setText("Impossible de charger les messages.");
                }
            }
        }.execute();
    }

    private void afficherSelection(boolean depuisRecus) {
        JTable t = depuisRecus ? tableRecus : tableEnvoyes;
        List<MessageItem> source = depuisRecus ? recus : envoyes;
        int row = t.getSelectedRow();
        if (row < 0 || row >= source.size()) {
            return;
        }
        MessageItem m = source.get(row);
        lblDetailObjet.setText(m.objet());
        lblDetailMeta.setText((depuisRecus ? "De : " : "À : ") + m.correspondant() + "  ·  " + m.date());
        txtDetailContenu.setText(m.contenu());
        txtDetailContenu.setCaretPosition(0);
    }

    private void marquerSelectionLu() {
        int row = tableRecus.getSelectedRow();
        if (row < 0 || row >= recus.size()) {
            return;
        }
        MessageItem m = recus.get(row);
        if (m.lu()) {
            return;
        }
        try {
            controller.marquerCommeLu(m.id());
            charger();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Erreur : " + ex.getMessage(), "Messages", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void supprimerSelection() {
        boolean dansRecus = onglets.getSelectedIndex() == 0;
        JTable t = dansRecus ? tableRecus : tableEnvoyes;
        List<MessageItem> source = dansRecus ? recus : envoyes;
        int row = t.getSelectedRow();
        if (row < 0 || row >= source.size()) {
            return;
        }
        MessageItem m = source.get(row);
        int confirm = JOptionPane.showConfirmDialog(
                this, "Supprimer le message « " + m.objet() + " » ?", "Confirmation", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.supprimer(m.id());
            lblDetailObjet.setText("Sélectionnez un message pour le lire");
            lblDetailMeta.setText(" ");
            txtDetailContenu.setText("");
            charger();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Erreur : " + ex.getMessage(), "Messages", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ouvrirComposition() {
        Long monId = session.getUtilisateur() == null ? null : session.getUtilisateur().getIdUtilisateur();
        if (monId == null) {
            return;
        }
        List<DestinataireOption> destinataires;
        try {
            destinataires = controller.listerDestinatairesActifs(monId);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Impossible de lister les destinataires : " + ex.getMessage(),
                    "Messages", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (destinataires.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Aucun autre utilisateur actif trouvé.", "Messages", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JComboBox<DestinataireOption> comboDest = new JComboBox<>(destinataires.toArray(new DestinataireOption[0]));
        JTextField txtObjet = new JTextField(28);
        JTextArea txtCorps = new JTextArea(6, 28);
        txtCorps.setLineWrap(true);
        txtCorps.setWrapStyleWord(true);

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0; gbc.gridy = 0; form.add(new JLabel("Destinataire :"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0; form.add(comboDest, gbc);
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.0; form.add(new JLabel("Objet :"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0; form.add(txtObjet, gbc);
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.0; gbc.anchor = GridBagConstraints.NORTHWEST; form.add(new JLabel("Message :"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0; gbc.fill = GridBagConstraints.BOTH; form.add(new JScrollPane(txtCorps), gbc);

        int choix = JOptionPane.showConfirmDialog(this, form, "Nouveau message interne",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return;
        }
        String objet = txtObjet.getText().trim();
        String corps = txtCorps.getText().trim();
        if (objet.isEmpty() || corps.isEmpty()) {
            JOptionPane.showMessageDialog(this, "L'objet et le contenu sont obligatoires.",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        DestinataireOption dest = (DestinataireOption) comboDest.getSelectedItem();
        try {
            controller.envoyer(monId, dest.id(), objet, corps);
            charger();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Envoi impossible : " + ex.getMessage(),
                    "Messages", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static DefaultTableModel modeleNonEditable(String... colonnes) {
        return new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
