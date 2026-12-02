package ma.dentalsoft.ui.views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import ma.dentalsoft.domain.AuditEvent;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.controllers.SessionAuditController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

/** Journal d'audit en lecture seule, réservé aux administrateurs par le service. */
public final class JournalAuditPanel extends JPanel {
    private static final DateTimeFormatter DATE_HEURE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final Color ERROR = new Color(0xB42318);

    private final SessionAuditController controller;
    private final JournalModel model = new JournalModel();
    private final JTable table = new JTable(model);
    private final JLabel etat = new JLabel("Chargement du journal…");
    private final JButton actualiser = ButtonFactory.create("Actualiser", ButtonStyles.OUTLINED);

    public JournalAuditPanel(SessionAuditController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 24, 24, 24));
        add(creerEntete(), BorderLayout.NORTH);

        CardPanel carte = M1UiStyling.glassCard(new BorderLayout(0, 10), 14, 12);
        JScrollPane scroll = new JScrollPane(table);
        M1UiStyling.styleScrollPane(scroll);
        carte.add(scroll, BorderLayout.CENTER);
        carte.add(etat, BorderLayout.SOUTH);
        add(carte, BorderLayout.CENTER);

        table.setFillsViewportHeight(true);
        M1UiStyling.styleTable(table);
        actualiser.addActionListener(e -> actualiser());
        actualiser();
    }

    private JPanel creerEntete() {
        JPanel entete = new JPanel(new BorderLayout(12, 8));
        entete.setOpaque(false);
        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new javax.swing.BoxLayout(titres, javax.swing.BoxLayout.Y_AXIS));
        JLabel fil = new JLabel("Administration  >  Logs et audit");
        fil.setFont(UiTypography.caption());
        fil.setForeground(UiColors.SECONDARY);
        JLabel titre = new JLabel("Logs et audit");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        titres.add(fil);
        titres.add(titre);
        entete.add(titres, BorderLayout.WEST);
        entete.add(actualiser, BorderLayout.EAST);
        return entete;
    }

    private void actualiser() {
        etat.setText("Chargement du journal…");
        etat.setForeground(UiColors.SECONDARY);
        controller.executer(this, service -> service.journalAudit(), events -> {
            model.setEvents(events);
            etat.setText(events.isEmpty()
                    ? "Aucune action enregistrée."
                    : events.size() + " événement(s)");
            etat.setForeground(UiColors.SECONDARY);
        }, erreur -> {
            model.setEvents(List.of());
            etat.setText("Impossible de charger le journal. Vérifiez la connexion puis réessayez.");
            etat.setForeground(ERROR);
        });
    }

    private static final class JournalModel extends AbstractTableModel {
        private final String[] colonnes = {"Date et heure", "Utilisateur", "Action", "Ressource", "Détail"};
        private List<AuditEvent> events = List.of();

        @Override public int getRowCount() { return events.size(); }
        @Override public int getColumnCount() { return colonnes.length; }
        @Override public String getColumnName(int column) { return colonnes[column]; }
        @Override public Object getValueAt(int row, int column) {
            AuditEvent event = events.get(row);
            return switch (column) {
                case 0 -> event.horodatage() == null ? "—" : event.horodatage().format(DATE_HEURE);
                case 1 -> event.utilisateurId() == null ? "Système" : event.utilisateurId();
                case 2 -> event.action();
                case 3 -> event.ressource();
                case 4 -> event.detail();
                default -> "";
            };
        }
        private void setEvents(List<AuditEvent> events) {
            this.events = List.copyOf(events);
            fireTableDataChanged();
        }
    }
}
