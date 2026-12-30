package ma.dentalsoft.ui.views;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import ma.dentalsoft.domain.AuditEvent;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.ScrollablePagePanel;
import ma.dentalsoft.ui.components.WrapLayout;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.controllers.SessionAuditController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

/**
 * Journal d'audit en lecture seule, réservé aux administrateurs,
 * avec filtres par listes déroulantes (Date/Période, Heure, Action, Utilisateur).
 */
public final class JournalAuditPanel extends JPanel {
    private static final DateTimeFormatter DATE_HEURE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final String TOUTES_DATES = "Toutes les dates";
    private static final String DATE_AUJOURDHUI = "Aujourd'hui";
    private static final String DATE_HIER = "Hier";
    private static final String DATE_7J = "7 derniers jours";
    private static final String DATE_30J = "30 derniers jours";

    private static final String TOUTE_JOURNEE = "Toute la journée";
    private static final String HEURE_MATIN = "Matin (00h – 12h)";
    private static final String HEURE_APRES_MIDI = "Après-midi (12h – 18h)";
    private static final String HEURE_SOIR = "Soir (18h – 24h)";

    private static final String TOUTES_ACTIONS = "Toutes les actions";
    private static final String TOUS_UTILISATEURS = "Tous les utilisateurs";
    private static final Color ERROR = UiColors.DANGER;

    private final SessionAuditController controller;
    private final JournalModel model = new JournalModel();
    private final JTable table = new JTable(model);
    private final JLabel etat = new JLabel("Chargement du journal…");
    private final JButton actualiser = ButtonFactory.create("Actualiser", ButtonStyles.SECONDARY);

    private final JComboBox<String> comboDate = new JComboBox<>(new String[]{
            TOUTES_DATES, DATE_AUJOURDHUI, DATE_HIER, DATE_7J, DATE_30J
    });
    private final JComboBox<String> comboHeure = new JComboBox<>(creerPlagesHoraires());
    private final JComboBox<String> comboAction = new JComboBox<>(new String[]{TOUTES_ACTIONS});
    private final JComboBox<String> comboUtilisateur = new JComboBox<>(new String[]{TOUS_UTILISATEURS});
    private final JButton btnReinitialiser = ButtonFactory.create("Réinitialiser", ButtonStyles.OUTLINED);

    private List<AuditEvent> tousLesEvents = List.of();
    private boolean majCombosEnCours;

    public JournalAuditPanel(SessionAuditController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(0, 12));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel haut = new JPanel(new BorderLayout(0, 10));
        haut.setOpaque(false);
        haut.add(creerEntete(), BorderLayout.NORTH);
        haut.add(creerBarreFiltres(), BorderLayout.SOUTH);
        add(haut, BorderLayout.NORTH);

        CardPanel carte = new CardPanel(new BorderLayout(0, 10), 14, 16);
        JScrollPane scroll = new JScrollPane(table);
        M1UiStyling.styleScrollPane(scroll);
        ScrollablePagePanel.configurerTableResponsive(table, scroll, 820);
        carte.add(scroll, BorderLayout.CENTER);
        carte.add(etat, BorderLayout.SOUTH);
        add(carte, BorderLayout.CENTER);

        table.setFillsViewportHeight(true);
        M1UiStyling.styleTable(table);
        var cm = table.getColumnModel();
        cm.getColumn(0).setPreferredWidth(155);
        cm.getColumn(1).setPreferredWidth(105);
        cm.getColumn(2).setPreferredWidth(180);
        cm.getColumn(3).setPreferredWidth(145);
        cm.getColumn(4).setPreferredWidth(320);

        actualiser.addActionListener(e -> actualiser());
        btnReinitialiser.addActionListener(e -> reinitialiserFiltres());
        Runnable onFilterChange = () -> {
            if (!majCombosEnCours) {
                appliquerFiltres();
            }
        };
        comboDate.addActionListener(e -> onFilterChange.run());
        comboHeure.addActionListener(e -> onFilterChange.run());
        comboAction.addActionListener(e -> onFilterChange.run());
        comboUtilisateur.addActionListener(e -> onFilterChange.run());

        actualiser();
    }

    private static String[] creerPlagesHoraires() {
        List<String> plages = new ArrayList<>();
        plages.add(TOUTE_JOURNEE);
        plages.add(HEURE_MATIN);
        plages.add(HEURE_APRES_MIDI);
        plages.add(HEURE_SOIR);
        for (int h = 8; h < 20; h++) {
            plages.add(String.format("%02d:00 – %02d:00", h, h + 1));
        }
        return plages.toArray(String[]::new);
    }

    private JPanel creerEntete() {
        return ScrollablePagePanel.creerEntetePage(
                "Logs et audit",
                "Traçabilité des actions système — filtrage rapide par date, créneau horaire, action et utilisateur",
                actualiser);
    }

    private CardPanel creerBarreFiltres() {
        CardPanel barre = new CardPanel(new WrapLayout(FlowLayout.LEFT, 10, 6), 12, 16);

        comboDate.setPreferredSize(new Dimension(155, 36));
        comboHeure.setPreferredSize(new Dimension(168, 36));
        comboAction.setPreferredSize(new Dimension(185, 36));
        comboUtilisateur.setPreferredSize(new Dimension(155, 36));

        barre.add(labelFiltre("Date :"));
        barre.add(comboDate);
        barre.add(labelFiltre("Heure :"));
        barre.add(comboHeure);
        barre.add(labelFiltre("Action :"));
        barre.add(comboAction);
        barre.add(labelFiltre("Utilisateur :"));
        barre.add(comboUtilisateur);
        barre.add(btnReinitialiser);
        return barre;
    }

    private static JLabel labelFiltre(String texte) {
        JLabel lbl = new JLabel(texte);
        lbl.setFont(UiTypography.label());
        lbl.setForeground(UiColors.SECONDARY);
        return lbl;
    }

    public void actualiser() {
        etat.setText("Chargement du journal…");
        etat.setForeground(UiColors.SECONDARY);
        controller.executer(this, service -> service.journalAudit(), events -> {
            tousLesEvents = events == null ? List.of() : List.copyOf(events);
            actualiserOptionsCombos();
            appliquerFiltres();
        }, erreur -> {
            tousLesEvents = List.of();
            model.setEvents(List.of());
            etat.setText("Impossible de charger le journal. Vérifiez la connexion puis réessayez.");
            etat.setForeground(ERROR);
        });
    }

    private void actualiserOptionsCombos() {
        String selDate = (String) comboDate.getSelectedItem();
        String selAction = (String) comboAction.getSelectedItem();
        String selUser = (String) comboUtilisateur.getSelectedItem();

        TreeSet<LocalDate> datesDistinctes = new TreeSet<>(Comparator.reverseOrder());
        TreeSet<String> actions = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        TreeSet<String> utilisateurs = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

        for (AuditEvent ev : tousLesEvents) {
            if (ev.horodatage() != null) {
                datesDistinctes.add(ev.horodatage().toLocalDate());
            }
            if (ev.action() != null && !ev.action().isBlank()) {
                actions.add(ev.action().trim());
            }
            utilisateurs.add(ev.utilisateurId() == null ? "Système" : "Utilisateur #" + ev.utilisateurId());
        }

        majCombosEnCours = true;
        try {
            comboDate.removeAllItems();
            comboDate.addItem(TOUTES_DATES);
            comboDate.addItem(DATE_AUJOURDHUI);
            comboDate.addItem(DATE_HIER);
            comboDate.addItem(DATE_7J);
            comboDate.addItem(DATE_30J);
            for (LocalDate d : datesDistinctes) {
                comboDate.addItem(d.format(DATE_FMT));
            }
            restaurerSelection(comboDate, selDate);

            comboAction.removeAllItems();
            comboAction.addItem(TOUTES_ACTIONS);
            for (String a : actions) {
                comboAction.addItem(a);
            }
            restaurerSelection(comboAction, selAction);

            comboUtilisateur.removeAllItems();
            comboUtilisateur.addItem(TOUS_UTILISATEURS);
            for (String u : utilisateurs) {
                comboUtilisateur.addItem(u);
            }
            restaurerSelection(comboUtilisateur, selUser);
        } finally {
            majCombosEnCours = false;
        }
    }

    private static void restaurerSelection(JComboBox<String> combo, String ancienne) {
        if (ancienne != null) {
            for (int i = 0; i < combo.getItemCount(); i++) {
                if (ancienne.equals(combo.getItemAt(i))) {
                    combo.setSelectedIndex(i);
                    return;
                }
            }
        }
        combo.setSelectedIndex(0);
    }

    private void reinitialiserFiltres() {
        majCombosEnCours = true;
        try {
            comboDate.setSelectedIndex(0);
            comboHeure.setSelectedIndex(0);
            comboAction.setSelectedIndex(0);
            comboUtilisateur.setSelectedIndex(0);
        } finally {
            majCombosEnCours = false;
        }
        appliquerFiltres();
    }

    private void appliquerFiltres() {
        String dateChoisie = (String) comboDate.getSelectedItem();
        String heureChoisie = (String) comboHeure.getSelectedItem();
        String actionChoisie = (String) comboAction.getSelectedItem();
        String userChoisi = (String) comboUtilisateur.getSelectedItem();

        boolean filtrerAction = actionChoisie != null && !TOUTES_ACTIONS.equals(actionChoisie);
        boolean filtrerUser = userChoisi != null && !TOUS_UTILISATEURS.equals(userChoisi);
        LocalDate aujourdhui = LocalDate.now();

        List<AuditEvent> filtres = new ArrayList<>();
        for (AuditEvent ev : tousLesEvents) {
            if (filtrerAction && (ev.action() == null || !ev.action().trim().equalsIgnoreCase(actionChoisie))) {
                continue;
            }
            String userLabel = ev.utilisateurId() == null ? "Système" : "Utilisateur #" + ev.utilisateurId();
            if (filtrerUser && !userLabel.equalsIgnoreCase(userChoisi)) {
                continue;
            }
            LocalDateTime ts = ev.horodatage();
            if (!correspondDate(ts, dateChoisie, aujourdhui)) {
                continue;
            }
            if (!correspondHeure(ts, heureChoisie)) {
                continue;
            }
            filtres.add(ev);
        }

        model.setEvents(filtres);
        etat.setForeground(UiColors.SECONDARY);
        if (tousLesEvents.isEmpty()) {
            etat.setText("Aucune action enregistrée.");
        } else if (filtres.size() == tousLesEvents.size()) {
            etat.setText(filtres.size() + " événement(s)");
        } else {
            etat.setText(filtres.size() + " / " + tousLesEvents.size() + " événement(s) affiché(s)");
        }
    }

    private static boolean correspondDate(LocalDateTime ts, String filtre, LocalDate aujourdhui) {
        if (filtre == null || TOUTES_DATES.equals(filtre)) {
            return true;
        }
        if (ts == null) {
            return false;
        }
        LocalDate d = ts.toLocalDate();
        return switch (filtre) {
            case DATE_AUJOURDHUI -> d.equals(aujourdhui);
            case DATE_HIER -> d.equals(aujourdhui.minusDays(1));
            case DATE_7J -> !d.isBefore(aujourdhui.minusDays(6));
            case DATE_30J -> !d.isBefore(aujourdhui.minusDays(29));
            default -> d.format(DATE_FMT).equals(filtre);
        };
    }

    private static boolean correspondHeure(LocalDateTime ts, String filtre) {
        if (filtre == null || TOUTE_JOURNEE.equals(filtre)) {
            return true;
        }
        if (ts == null) {
            return false;
        }
        int h = ts.getHour();
        return switch (filtre) {
            case HEURE_MATIN -> h < 12;
            case HEURE_APRES_MIDI -> h >= 12 && h < 18;
            case HEURE_SOIR -> h >= 18;
            default -> {
                if (filtre.length() >= 2) {
                    try {
                        int debutH = Integer.parseInt(filtre.substring(0, 2));
                        yield h == debutH;
                    } catch (NumberFormatException ignored) {
                        yield true;
                    }
                }
                yield true;
            }
        };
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
                case 1 -> event.utilisateurId() == null ? "Système" : "Utilisateur #" + event.utilisateurId();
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
