package ma.dentalsoft.ui.views;

import ma.dentalsoft.ui.controllers.IndisponibiliteController;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Panneau pour gérer les jours d'indisponibilité du médecin.
 */
public class IndisponibilitePanel extends JPanel {

    private final IndisponibiliteController controller;
    private final Long medecinId;

    private JTable table;
    private DefaultTableModel tableModel;
    private JButton btnAjouter;
    private JButton btnSupprimer;
    private JLabel lblInfo;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public IndisponibilitePanel(IndisponibiliteController controller, Long medecinId) {
        this.controller = controller;
        this.medecinId = medecinId;
        initComponents();
        chargerDonnees();
    }

    private void initComponents() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // --- Barre d'outils ---
        JPanel panelHaut = new JPanel(new FlowLayout(FlowLayout.LEFT));
        btnAjouter = new JButton("Ajouter un jour");
        btnSupprimer = new JButton("Supprimer");
        lblInfo = new JLabel("Chargement...");

        panelHaut.add(btnAjouter);
        panelHaut.add(btnSupprimer);
        panelHaut.add(Box.createHorizontalStrut(20));
        panelHaut.add(lblInfo);

        // --- Tableau ---
        String[] colonnes = {"ID", "Date", "Motif"};
        tableModel = new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(table);

        // --- Ajout ---
        add(panelHaut, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        // --- Écouteurs ---
        btnAjouter.addActionListener(e -> {
            String dateStr = JOptionPane.showInputDialog(this, "Date (jj/mm/aaaa) :");
            if (dateStr == null || dateStr.isBlank()) return;

            String motif = JOptionPane.showInputDialog(this, "Motif (optionnel) :");

            try {
                LocalDate date = LocalDate.parse(dateStr.trim(), DATE_FORMAT);
                controller.ajouter(medecinId, date, motif);
                JOptionPane.showMessageDialog(this, "Jour ajouté avec succès.");
                chargerDonnees();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erreur : " + ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnSupprimer.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Sélectionnez un jour.", "Attention", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Long id = (Long) tableModel.getValueAt(row, 0);
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Supprimer ce jour ?", "Confirmation", JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    controller.supprimer(id);
                    JOptionPane.showMessageDialog(this, "Jour supprimé.");
                    chargerDonnees();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Erreur : " + ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
    }

    private void chargerDonnees() {
        // TODO: Ajouter une méthode dans le service pour lister les jours indisponibles
        // Pour l'instant, on affiche un message.
        lblInfo.setText("Liste des jours indisponibles (fonctionnalité à compléter).");
        tableModel.setRowCount(0);
    }
}