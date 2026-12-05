package ma.dentalsoft.ui.views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Window;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import ma.dentalsoft.domain.AuditEvent;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.controllers.SessionAuditController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

/** Historique de connexions en lecture seule pour un utilisateur. */
public final class HistoriqueConnexionsDialog extends JDialog {
    private static final DateTimeFormatter DATE_HEURE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final Color ERROR = new Color(0xB42318);

    private final SessionAuditController controller;
    private final Utilisateur utilisateur;
    private final HistoriqueModel model = new HistoriqueModel();
    private final JLabel etat = new JLabel("Chargement de l'historique…");
    private final JButton actualiser = ButtonFactory.create("Actualiser", ButtonStyles.OUTLINED);

    public HistoriqueConnexionsDialog(
            Window owner, Utilisateur utilisateur, SessionAuditController controller) {
        super(owner, "Historique des connexions", ModalityType.MODELESS);
        this.utilisateur = utilisateur;
        this.controller = controller;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(760, 470);
        setMinimumSize(new Dimension(620, 360));
        setLocationRelativeTo(owner);
        construire();
        actualiser();
    }

    private void construire() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(UiColors.BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JPanel entete = new JPanel(new BorderLayout(8, 8));
        entete.setOpaque(false);
        JPanel titres = new JPanel(new BorderLayout(0, 4));
        titres.setOpaque(false);
        JLabel fil = new JLabel("Administration  >  Utilisateurs  >  Historique");
        fil.setFont(UiTypography.caption());
        fil.setForeground(UiColors.SECONDARY);
        JLabel titre = new JLabel("Historique des connexions");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel compte = new JLabel(utilisateur.getNomComplet() + " · " + utilisateur.getLogin());
        compte.setForeground(UiColors.SECONDARY);
        JPanel empile = new JPanel();
        empile.setOpaque(false);
        empile.setLayout(new javax.swing.BoxLayout(empile, javax.swing.BoxLayout.Y_AXIS));
        empile.add(fil);
        empile.add(titre);
        empile.add(compte);
        titres.add(empile, BorderLayout.CENTER);
        actualiser.addActionListener(e -> actualiser());
        entete.add(titres, BorderLayout.CENTER);
        entete.add(actualiser, BorderLayout.EAST);

        CardPanel carte = M1UiStyling.glassCard(new BorderLayout(0, 10), 12, 10);
        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);
        M1UiStyling.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        M1UiStyling.styleScrollPane(scroll);
        carte.add(scroll, BorderLayout.CENTER);
        carte.add(etat, BorderLayout.SOUTH);
        root.add(entete, BorderLayout.NORTH);
        root.add(carte, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void actualiser() {
        etat.setText("Chargement de l'historique…");
        etat.setForeground(UiColors.SECONDARY);
        controller.executer(this,
                service -> service.historiqueConnexions(utilisateur.getIdUtilisateur()),
                events -> {
                    events.sort(Comparator.comparing(AuditEvent::horodatage).reversed());
                    model.setEvents(events);
                    etat.setText(events.isEmpty()
                            ? "Aucune connexion enregistrée."
                            : events.size() + " événement(s) · du plus récent au plus ancien");
                    etat.setForeground(UiColors.SECONDARY);
                }, erreur -> {
                    model.setEvents(List.of());
                    etat.setText("Impossible de charger l'historique. Vérifiez la connexion puis réessayez.");
                    etat.setForeground(ERROR);
                });
    }

    private static final class HistoriqueModel extends AbstractTableModel {
        private final String[] colonnes = {"Date et heure", "Événement", "Ressource"};
        private List<AuditEvent> events = List.of();

        @Override public int getRowCount() { return events.size(); }
        @Override public int getColumnCount() { return colonnes.length; }
        @Override public String getColumnName(int column) { return colonnes[column]; }
        @Override public Object getValueAt(int row, int column) {
            AuditEvent event = events.get(row);
            return switch (column) {
                case 0 -> event.horodatage() == null ? "—" : event.horodatage().format(DATE_HEURE);
                case 1 -> libelleAction(event.action());
                case 2 -> event.ressource() == null ? "—" : event.ressource();
                default -> "";
            };
        }
        private void setEvents(List<AuditEvent> events) {
            this.events = List.copyOf(events);
            fireTableDataChanged();
        }
        private static String libelleAction(String action) {
            return switch (action) {
                case "CONNEXION" -> "Connexion";
                case "DECONNEXION" -> "Déconnexion";
                case "SESSION_EXPIREE" -> "Session expirée";
                case "SESSION_FERMEE_ADMIN" -> "Session fermée par un administrateur";
                default -> action;
            };
        }
    }
}
