package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.JournalAudit;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcJournalAuditRepository;
import ma.dentalsoft.service.api.JournalAuditService;
import ma.dentalsoft.service.impl.JournalAuditServiceImpl;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;

/** Journal d'audit en lecture seule (RG6). */
public class LogsPanel extends JPanel {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final JournalAuditService service =
            new JournalAuditServiceImpl(new JdbcJournalAuditRepository());
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;

    public LogsPanel() {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        model = new DefaultTableModel(
                new String[]{"Date", "Utilisateur", "Action", "Ressource", "Détail"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(26);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JTextField filtre = new JTextField(20);
        filtre.getDocument().addDocumentListener(new DocumentListener() {
            private void maj() {
                String t = filtre.getText().trim();
                sorter.setRowFilter(t.isEmpty() ? null
                        : RowFilter.regexFilter("(?i)" + Pattern.quote(t)));
            }
            @Override public void insertUpdate(DocumentEvent e) { maj(); }
            @Override public void removeUpdate(DocumentEvent e) { maj(); }
            @Override public void changedUpdate(DocumentEvent e) { maj(); }
        });

        JButton btnRafraichir = new JButton("Rafraîchir");
        btnRafraichir.addActionListener(e -> charger());

        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        haut.add(new JLabel("Filtrer :"));
        haut.add(filtre);
        haut.add(btnRafraichir);
        add(haut, BorderLayout.NORTH);

        charger();
    }

    public void charger() {
        try {
            List<JournalAudit> logs = service.lister();
            model.setRowCount(0);
            for (JournalAudit j : logs) {
                model.addRow(new Object[]{
                        j.getDateAction() != null ? j.getDateAction().format(FORMAT) : "",
                        j.getUtilisateurId() != null ? "#" + j.getUtilisateurId() : "—",
                        j.getAction(), j.getRessource(), j.getDetail()});
            }
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }
}