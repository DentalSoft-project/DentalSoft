package ma.dentalsoft.ui.views;

import ma.dentalsoft.dto.NotificationDTO;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.badges.BadgeStyle;
import ma.dentalsoft.ui.components.badges.BadgeStyles;
import ma.dentalsoft.ui.components.badges.StatusBadge;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.MessageController;
import ma.dentalsoft.ui.controllers.NotificationController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Centre de notifications unifié du cabinet : affiche uniquement les événements
 * métier importants du workflow (clôture de consultation, facturation, paiements,
 * rendez-vous, salle d'attente, appels patients) avec accès direct à l'écran concerné.
 */
public final class MessagesPanel extends JPanel {

    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final SessionManager session;
    private final NotificationController notificationController;
    private final IntConsumer onUnreadCountChanged;
    private final Consumer<String> onNavigate;

    private final JComboBox<String> filtreType = new JComboBox<>(new String[]{
            "Tous les événements", "Facturation", "Paiement", "Rendez-vous", "Salle d'attente", "Appel patient"
    });
    private final JCheckBox chkNonLues = new JCheckBox("Non lues uniquement");
    private final NotificationTableModel tableModel = new NotificationTableModel();
    private final JTable tableNotifications = new JTable(tableModel);

    private final JLabel lblDetailObjet = new JLabel("Sélectionnez une notification pour consulter les détails");
    private final JLabel lblDetailMeta = new JLabel(" ");
    private final JTextArea txtDetailContenu = new JTextArea();
    private final JButton btnActionContextuelle = ButtonFactory.create("Ouvrir", ButtonStyles.PRIMARY);
    private final JLabel lblStatut = new JLabel(" ");

    private List<NotificationDTO> toutesNotifications = List.of();
    private List<NotificationDTO> notificationsFiltrees = List.of();
    private String cibleNavigationContextuelle;

    public MessagesPanel(SessionManager session, IntConsumer onUnreadCountChanged) {
        this(session, null, new NotificationController(), onUnreadCountChanged, null);
    }

    public MessagesPanel(SessionManager session, MessageController controller, IntConsumer onUnreadCountChanged) {
        this(session, controller, new NotificationController(), onUnreadCountChanged, null);
    }

    public MessagesPanel(
            SessionManager session,
            MessageController ignoredMessageController,
            NotificationController notificationController,
            IntConsumer onUnreadCountChanged,
            Consumer<String> onNavigate) {
        this.session = Objects.requireNonNull(session, "session");
        this.notificationController = notificationController != null
                ? notificationController : new NotificationController();
        this.onUnreadCountChanged = onUnreadCountChanged;
        this.onNavigate = onNavigate;
        initUi();
        charger();
    }

    public static int compterNonLus(Long userId) {
        return 0;
    }

    public void rafraichir() {
        charger();
    }

    private void initUi() {
        setLayout(new BorderLayout());
        setBackground(UiColors.BACKGROUND);

        JButton btnMarquerLue = ButtonFactory.create("Marquer comme lue", ButtonStyles.OUTLINED);
        JButton btnToutLu = ButtonFactory.create("Tout marquer lu", ButtonStyles.OUTLINED);
        JButton btnActualiser = ButtonFactory.create("Actualiser", ButtonStyles.SECONDARY);

        btnMarquerLue.addActionListener(e -> marquerSelectionLue());
        btnToutLu.addActionListener(e -> toutMarquerLu());
        btnActualiser.addActionListener(e -> charger());

        JPanel entete = ma.dentalsoft.ui.components.ScrollablePagePanel.creerEntetePage(
                "Notifications",
                "Clôtures de consultations, factures, paiements, RDV et salle d'attente",
                btnMarquerLue,
                btnToutLu,
                btnActualiser);

        CardPanel barreFiltres = new CardPanel(new ma.dentalsoft.ui.components.WrapLayout(FlowLayout.LEFT, 10, 6), 10, 8);
        JLabel lblType = new JLabel("Catégorie :");
        lblType.setFont(UiTypography.label());
        lblType.setForeground(UiColors.SECONDARY);
        filtreType.setPreferredSize(new Dimension(200, 36));
        filtreType.addActionListener(e -> appliquerFiltres(null));
        chkNonLues.setOpaque(false);
        chkNonLues.setFont(UiTypography.body());
        chkNonLues.addActionListener(e -> appliquerFiltres(null));
        barreFiltres.add(lblType);
        barreFiltres.add(filtreType);
        barreFiltres.add(chkNonLues);

        tableNotifications.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableStyler.applyTo(tableNotifications);
        tableNotifications.setRowHeight(36);
        var cm = tableNotifications.getColumnModel();
        cm.getColumn(0).setPreferredWidth(95);
        cm.getColumn(1).setPreferredWidth(135);
        cm.getColumn(2).setPreferredWidth(340);
        cm.getColumn(3).setPreferredWidth(140);
        cm.getColumn(0).setCellRenderer(new EtatCellRenderer());
        cm.getColumn(1).setCellRenderer(new TypeCellRenderer());

        tableNotifications.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                afficherSelection();
            }
        });

        CardPanel carteListe = new CardPanel(new BorderLayout(0, 10), 14, 12);
        JLabel titreListe = new JLabel("Événements récents");
        titreListe.setFont(UiTypography.sectionTitle());
        titreListe.setForeground(UiColors.PRIMARY);
        carteListe.add(titreListe, BorderLayout.NORTH);

        JScrollPane scrollTable = new JScrollPane(tableNotifications);
        scrollTable.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        scrollTable.getViewport().setBackground(UiColors.SURFACE);
        scrollTable.setPreferredSize(new Dimension(0, 290));
        ma.dentalsoft.ui.components.ScrollablePagePanel.configurerTableResponsive(tableNotifications, scrollTable, 700);
        carteListe.add(scrollTable, BorderLayout.CENTER);
        carteListe.setPreferredSize(new Dimension(0, 345));

        CardPanel carteDetail = new CardPanel(new BorderLayout(0, 10), 16, 14);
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
        txtDetailContenu.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        btnActionContextuelle.setVisible(false);
        btnActionContextuelle.addActionListener(e -> {
            if (cibleNavigationContextuelle != null && onNavigate != null) {
                onNavigate.accept(cibleNavigationContextuelle);
            }
        });
        JPanel piedDetail = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        piedDetail.setOpaque(false);
        piedDetail.add(btnActionContextuelle);

        JScrollPane scrollDetail = new JScrollPane(txtDetailContenu);
        scrollDetail.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        scrollDetail.setPreferredSize(new Dimension(0, 110));

        carteDetail.add(enteteDetail, BorderLayout.NORTH);
        carteDetail.add(scrollDetail, BorderLayout.CENTER);
        carteDetail.add(piedDetail, BorderLayout.SOUTH);
        carteDetail.setPreferredSize(new Dimension(0, 230));

        var corps = new ma.dentalsoft.ui.components.ScrollablePagePanel();
        corps.addSection(entete, 12);
        corps.addSection(barreFiltres, 12);
        corps.addSection(carteListe, 14);
        corps.addSection(carteDetail, 0);
        add(ma.dentalsoft.ui.components.ScrollablePagePanel.wrap(corps), BorderLayout.CENTER);

        lblStatut.setFont(UiTypography.caption());
        lblStatut.setForeground(UiColors.SECONDARY);
        lblStatut.setBorder(BorderFactory.createEmptyBorder(6, 20, 8, 20));
        add(lblStatut, BorderLayout.SOUTH);
    }

    private void charger() {
        charger(null);
    }

    private void charger(Long selectionId) {
        if (!session.estValide()) {
            return;
        }
        lblStatut.setText("Chargement des notifications…");
        new SwingWorker<List<NotificationDTO>, Void>() {
            @Override
            protected List<NotificationDTO> doInBackground() throws Exception {
                return notificationController.listerMesNotifications(false);
            }

            @Override
            protected void done() {
                try {
                    List<NotificationDTO> res = get();
                    toutesNotifications = res == null ? List.of() : res;
                    int nonLues = (int) toutesNotifications.stream().filter(n -> !n.isLue()).count();
                    appliquerFiltres(selectionId);
                    if (onUnreadCountChanged != null) {
                        onUnreadCountChanged.accept(nonLues);
                    }
                } catch (Exception ex) {
                    lblStatut.setText("Impossible de charger les notifications.");
                }
            }
        }.execute();
    }

    private void appliquerFiltres(Long selectionId) {
        String typeFiltre = (String) filtreType.getSelectedItem();
        boolean nonLuesUniquement = chkNonLues.isSelected();

        List<NotificationDTO> filtrees = new ArrayList<>();
        for (NotificationDTO n : toutesNotifications) {
            if (nonLuesUniquement && n.isLue()) {
                continue;
            }
            if (typeFiltre != null && !"Tous les événements".equals(typeFiltre)) {
                if (!typeFiltre.equalsIgnoreCase(libelleType(n.type()))) {
                    continue;
                }
            }
            filtrees.add(n);
        }

        notificationsFiltrees = filtrees;
        tableModel.setNotifications(filtrees);

        long nonLues = toutesNotifications.stream().filter(n -> !n.isLue()).count();
        lblStatut.setText(nonLues + " non lue(s) · " + filtrees.size() + " affichée(s) sur "
                + toutesNotifications.size() + " notification(s)");

        if (selectionId != null) {
            for (int i = 0; i < filtrees.size(); i++) {
                if (Objects.equals(filtrees.get(i).id(), selectionId)) {
                    tableNotifications.setRowSelectionInterval(i, i);
                    return;
                }
            }
        }
    }

    private void afficherSelection() {
        int row = tableNotifications.getSelectedRow();
        if (row < 0 || row >= notificationsFiltrees.size()) {
            return;
        }
        NotificationDTO n = notificationsFiltrees.get(tableNotifications.convertRowIndexToModel(row));
        lblDetailObjet.setText(n.objet() == null || n.objet().isBlank() ? "Notification" : n.objet());
        String date = n.dateNotification() == null ? "—" : FMT_DATE.format(n.dateNotification());
        String priorite = n.priorite() == null || n.priorite().isBlank() ? "" : "  ·  Priorité : " + n.priorite();
        lblDetailMeta.setText(libelleType(n.type()) + priorite + "  ·  " + date);
        txtDetailContenu.setText(n.message() == null ? "" : n.message());
        txtDetailContenu.setCaretPosition(0);

        configurerActionContextuelle(n.type());
        if (!n.isLue()) {
            marquerCommeLueAsync(n.id());
        }
    }

    private void configurerActionContextuelle(String type) {
        cibleNavigationContextuelle = null;
        if (onNavigate == null || type == null) {
            btnActionContextuelle.setVisible(false);
            return;
        }
        switch (type.toUpperCase()) {
            case "FACTURATION" -> {
                cibleNavigationContextuelle = "CAISSE";
                btnActionContextuelle.setText("Ouvrir Facturation & Encaisser →");
                btnActionContextuelle.setVisible(true);
            }
            case "PAIEMENT" -> {
                cibleNavigationContextuelle = "CAISSE";
                btnActionContextuelle.setText("Ouvrir Paiements & Caisse →");
                btnActionContextuelle.setVisible(true);
            }
            case "FILE_ATTENTE", "APPEL_PATIENT" -> {
                cibleNavigationContextuelle = "FILE_ATTENTE";
                btnActionContextuelle.setText("Ouvrir la Salle d'attente →");
                btnActionContextuelle.setVisible(true);
            }
            case "RDV" -> {
                cibleNavigationContextuelle = "AGENDA";
                btnActionContextuelle.setText("Ouvrir l'Agenda →");
                btnActionContextuelle.setVisible(true);
            }
            default -> btnActionContextuelle.setVisible(false);
        }
    }

    private void marquerSelectionLue() {
        int row = tableNotifications.getSelectedRow();
        if (row < 0 || row >= notificationsFiltrees.size()) {
            return;
        }
        NotificationDTO n = notificationsFiltrees.get(tableNotifications.convertRowIndexToModel(row));
        if (!n.isLue()) {
            marquerCommeLueAsync(n.id());
        }
    }

    private void marquerCommeLueAsync(Long notificationId) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                notificationController.marquerCommeLue(notificationId);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    charger(notificationId);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(MessagesPanel.this,
                            "Erreur : " + ex.getMessage(), "Notifications", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void toutMarquerLu() {
        List<Long> ids = toutesNotifications.stream()
                .filter(n -> !n.isLue())
                .map(NotificationDTO::id)
                .toList();
        if (ids.isEmpty()) {
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                for (Long id : ids) {
                    try {
                        notificationController.marquerCommeLue(id);
                    } catch (Exception ex) {
                        java.util.logging.Logger.getLogger(MessagesPanel.class.getName())
                                .log(java.util.logging.Level.WARNING, "Échec du marquage de notification comme lue", ex);
                    }
                }
                return null;
            }

            @Override
            protected void done() {
                charger();
            }
        }.execute();
    }

    private static String libelleType(String type) {
        if (type == null || type.isBlank()) {
            return "Système";
        }
        return switch (type.toUpperCase()) {
            case "FACTURATION", "FACTURE", "ATTENTE_PAIEMENT" -> "Facturation";
            case "PAIEMENT", "ENCAISSEMENT" -> "Paiement";
            case "FILE_ATTENTE" -> "Salle d'attente";
            case "APPEL_PATIENT" -> "Appel patient";
            case "RDV" -> "Rendez-vous";
            default -> type;
        };
    }

    private static BadgeStyle stylePourType(String libelle) {
        if (libelle == null) return BadgeStyles.NEUTRAL;
        return switch (libelle) {
            case "Facturation" -> BadgeStyles.WARNING;
            case "Paiement" -> BadgeStyles.SUCCESS;
            case "Appel patient", "Salle d'attente" -> BadgeStyles.INFO;
            case "Rendez-vous" -> BadgeStyles.INFO;
            default -> BadgeStyles.NEUTRAL;
        };
    }

    private static final class NotificationTableModel extends AbstractTableModel {
        private static final String[] COLONNES = {"État", "Catégorie", "Événement", "Date & Heure"};
        private List<NotificationDTO> items = List.of();

        void setNotifications(List<NotificationDTO> items) {
            this.items = new ArrayList<>(items);
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return items.size(); }
        @Override public int getColumnCount() { return COLONNES.length; }
        @Override public String getColumnName(int col) { return COLONNES[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            NotificationDTO n = items.get(row);
            return switch (col) {
                case 0 -> n.isLue() ? "Lue" : "Non lue";
                case 1 -> libelleType(n.type());
                case 2 -> (n.objet() == null || n.objet().isBlank() ? "Notification" : n.objet())
                        + (n.message() == null || n.message().isBlank() ? "" : " — " + n.message());
                case 3 -> n.dateNotification() == null ? "—" : FMT_DATE.format(n.dateNotification());
                default -> "";
            };
        }
    }

    private static final class EtatCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            String texte = value == null ? "—" : value.toString();
            BadgeStyle style = "Non lue".equals(texte) ? BadgeStyles.DANGER : BadgeStyles.NEUTRAL;
            var conteneur = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
            conteneur.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            conteneur.add(new StatusBadge(texte, style));
            return conteneur;
        }
    }

    private static final class TypeCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            String texte = value == null ? "—" : value.toString();
            var conteneur = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
            conteneur.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            conteneur.add(new StatusBadge(texte, stylePourType(texte)));
            return conteneur;
        }
    }
}
