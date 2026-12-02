package ma.dentalsoft.ui.views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import ma.dentalsoft.domain.ActiveSession;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.badges.BadgeStyles;
import ma.dentalsoft.ui.components.badges.StatusBadge;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.controllers.SessionAuditController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

/** Liste des sessions courantes et fermeture Admin, sans édition des données. */
public final class SessionsActivesPanel extends JPanel {
    private static final DateTimeFormatter DATE_HEURE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color ERROR = new Color(0xB42318);

    private final SessionAuditController controller;
    private final SessionsModel model = new SessionsModel();
    private final JTable table = new JTable(model);
    private final JLabel etat = new JLabel("Chargement des sessions…");
    private final JButton actualiser = ButtonFactory.create("Actualiser", ButtonStyles.OUTLINED);

    public SessionsActivesPanel(SessionAuditController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 24, 24, 24));
        add(creerEntete(), BorderLayout.NORTH);
        add(creerContenu(), BorderLayout.CENTER);
        configurerTable();
        actualiser.addActionListener(e -> actualiser());
        actualiser();
    }

    private JPanel creerEntete() {
        JPanel entete = new JPanel(new BorderLayout(12, 8));
        entete.setOpaque(false);
        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new javax.swing.BoxLayout(titres, javax.swing.BoxLayout.Y_AXIS));
        JLabel fil = new JLabel("Administration  >  Sessions actives");
        fil.setFont(UiTypography.caption());
        fil.setForeground(UiColors.SECONDARY);
        JLabel titre = new JLabel("Sessions actives");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        titres.add(fil);
        titres.add(titre);
        entete.add(titres, BorderLayout.WEST);
        entete.add(actualiser, BorderLayout.EAST);
        return entete;
    }

    private CardPanel creerContenu() {
        CardPanel carte = M1UiStyling.glassCard(new BorderLayout(0, 10), 14, 12);
        JScrollPane scroll = new JScrollPane(table);
        M1UiStyling.styleScrollPane(scroll);
        carte.add(scroll, BorderLayout.CENTER);
        carte.add(etat, BorderLayout.SOUTH);
        return carte;
    }

    private void configurerTable() {
        table.setFillsViewportHeight(true);
        M1UiStyling.styleTable(table);
        table.getColumnModel().getColumn(1).setCellRenderer(new RoleRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(new FermerRenderer());
        table.getColumnModel().getColumn(4).setCellEditor(new FermerEditor());
    }

    private void actualiser() {
        etat.setText("Chargement des sessions…");
        etat.setForeground(UiColors.SECONDARY);
        controller.executer(this, service -> service.sessionsActives(), sessions -> {
            sessions.sort(java.util.Comparator.comparing(ActiveSession::debut).reversed());
            model.setSessions(sessions);
            etat.setText(sessions.isEmpty()
                    ? "Aucune session active."
                    : sessions.size() + " session(s) active(s)");
            etat.setForeground(UiColors.SECONDARY);
        }, erreur -> {
            model.setSessions(List.of());
            etat.setText("Impossible de charger les sessions. Vérifiez la connexion puis réessayez.");
            etat.setForeground(ERROR);
        });
    }

    private void confirmerFermeture(int row) {
        if (row < 0 || row >= table.getRowCount()) {
            return;
        }
        ActiveSession cible = model.session(table.convertRowIndexToModel(row));
        int choix = JOptionPane.showConfirmDialog(this,
                "Fermer la session de " + cible.nom() + " ?",
                "Confirmer la fermeture", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        controller.executer(this, service -> {
            service.fermerSessionParAdmin(cible.idSession());
            return null;
        }, ignore -> {
            etat.setText("La session a été fermée.");
            etat.setForeground(UiColors.SECONDARY);
            actualiser();
        }, erreur -> {
            etat.setText(erreur instanceof ma.dentalsoft.shared.AccesRefuseException
                    ? "Accès réservé à un administrateur."
                    : "Impossible de fermer cette session. Elle a peut-être déjà été terminée.");
            etat.setForeground(ERROR);
        });
    }

    private static String duree(long secondes) {
        Duration duration = Duration.ofSeconds(Math.max(0, secondes));
        long heures = duration.toHours();
        long minutes = duration.toMinutesPart();
        long secs = duration.toSecondsPart();
        if (heures > 0) {
            return heures + " h " + minutes + " min";
        }
        if (minutes > 0) {
            return minutes + " min " + secs + " s";
        }
        return secs + " s";
    }

    private static final class SessionsModel extends AbstractTableModel {
        private final String[] colonnes = {"Utilisateur", "Rôle", "Connexion", "Durée", "Action"};
        private List<ActiveSession> sessions = List.of();

        @Override public int getRowCount() { return sessions.size(); }
        @Override public int getColumnCount() { return colonnes.length; }
        @Override public String getColumnName(int column) { return colonnes[column]; }
        @Override public Object getValueAt(int row, int column) {
            ActiveSession session = sessions.get(row);
            return switch (column) {
                case 0 -> session.nom();
                case 1 -> session.role();
                case 2 -> session.debut() == null ? "—" : session.debut().format(DATE_HEURE);
                case 3 -> duree(session.dureeSecondes());
                case 4 -> "";
                default -> "";
            };
        }
        @Override public boolean isCellEditable(int row, int column) { return column == 4; }
        private void setSessions(List<ActiveSession> sessions) {
            this.sessions = List.copyOf(sessions);
            fireTableDataChanged();
        }
        private ActiveSession session(int row) { return sessions.get(row); }
    }

    private static final class RoleRenderer implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean selected, boolean focus, int row, int column) {
            return new StatusBadge(String.valueOf(value), BadgeStyles.INFO);
        }
    }

    private final class FermerRenderer extends JPanel implements TableCellRenderer {
        private final JButton bouton = ButtonFactory.create("Fermer la session", ButtonStyles.OUTLINED);
        private FermerRenderer() {
            super(new FlowLayout(FlowLayout.CENTER, 0, 3));
            setOpaque(true);
            add(bouton);
        }
        @Override public Component getTableCellRendererComponent(
                JTable source, Object value, boolean selected, boolean focus, int row, int column) {
            setBackground(selected ? source.getSelectionBackground() : source.getBackground());
            return this;
        }
    }

    private final class FermerEditor extends AbstractCellEditor implements TableCellEditor {
        private final JButton bouton = ButtonFactory.create("Fermer la session", ButtonStyles.OUTLINED);
        private int row;
        private FermerEditor() {
            bouton.addActionListener(e -> {
                int selected = row;
                fireEditingStopped();
                confirmerFermeture(selected);
            });
        }
        @Override public Object getCellEditorValue() { return null; }
        @Override public Component getTableCellEditorComponent(
                JTable source, Object value, boolean selected, int rowIndex, int column) {
            row = rowIndex;
            return bouton;
        }
    }
}
