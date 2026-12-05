package ma.dentalsoft.ui.views;

import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.service.api.RendezVousService;
import ma.dentalsoft.ui.controllers.RendezVousController;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Panneau de gestion des rendez-vous.
 * Affiche la liste des RDV dans un tableau et permet de changer les statuts.
 */
public class RendezVousPanel extends JPanel {

    private final RendezVousController controller;
    private final Long medecinId; // Pour l'instant, on filtre par médecin

    // Composants
    private JTable tableRdv;
    private DefaultTableModel tableModel;
    private JButton btnNouveau; // <-- AJOUTÉ
    private JButton btnRafraichir;
    private JButton btnConfirmer;
    private JButton btnAnnuler;
    private JButton btnMarquerArrivee;
    private JLabel lblInfo;

    // Données
    private List<RendezVousRow> rdvList;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public RendezVousPanel(RendezVousController controller, Long medecinId) {
        this.controller = controller;
        this.medecinId = medecinId;
        initComponents();
        chargerDonnees();
    }

    private void initComponents() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // --- Barre d'outils ---
        JPanel panelHaut = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));

        btnNouveau = new JButton("Nouveau RDV"); // <-- AJOUTÉ
        btnRafraichir = new JButton("Rafraîchir");
        btnConfirmer = new JButton("Confirmer");
        btnAnnuler = new JButton("Annuler");
        btnMarquerArrivee = new JButton("Marquer arrivée");
        lblInfo = new JLabel("Chargement...");

        panelHaut.add(btnNouveau); // <-- AJOUTÉ
        panelHaut.add(btnRafraichir);
        panelHaut.add(btnConfirmer);
        panelHaut.add(btnAnnuler);
        panelHaut.add(btnMarquerArrivee);
        panelHaut.add(Box.createHorizontalStrut(20));
        panelHaut.add(lblInfo);

        // --- Tableau ---
        String[] colonnes = {"ID", "Patient", "Médecin", "Début", "Fin", "Motif", "Statut"};
        tableModel = new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tableRdv = new JTable(tableModel);
        tableRdv.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scrollPane = new JScrollPane(tableRdv);

        // --- Ajout ---
        add(panelHaut, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        // --- Écouteurs ---

        // Écouteur pour le bouton Nouveau RDV
        btnNouveau.addActionListener(e -> {
            // Récupérer le service depuis le contrôleur
            RendezVousService service = controller.getService();

            // Ouvrir le dialogue
            // TODO: Remplacer 1L par le vrai ID du dossier patient sélectionné
            RendezVousDialog dialog = new RendezVousDialog(
                    (JFrame) SwingUtilities.getWindowAncestor(this),
                    service,
                    medecinId,
                    1L
            );
            dialog.setVisible(true);

            // Rafraîchir après la fermeture du dialogue
            chargerDonnees();
        });

        btnRafraichir.addActionListener(e -> chargerDonnees());

        btnConfirmer.addActionListener(e -> {
            int row = tableRdv.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Sélectionnez un RDV.", "Attention", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Long rdvId = (Long) tableModel.getValueAt(row, 0);
            controller.changerStatut(rdvId, "CONFIRME");
            chargerDonnees();
        });

        btnAnnuler.addActionListener(e -> {
            int row = tableRdv.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Sélectionnez un RDV.", "Attention", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Long rdvId = (Long) tableModel.getValueAt(row, 0);
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Voulez-vous vraiment annuler ce RDV ?", "Confirmation", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                controller.changerStatut(rdvId, "ANNULE");
                chargerDonnees();
            }
        });

        btnMarquerArrivee.addActionListener(e -> {
            int row = tableRdv.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Sélectionnez un RDV.", "Attention", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Long rdvId = (Long) tableModel.getValueAt(row, 0);
            controller.marquerArrivee(rdvId);
            chargerDonnees();
        });
    }

    private void chargerDonnees() {
        lblInfo.setText("Chargement...");
        btnRafraichir.setEnabled(false);

        // Pour l'instant, on charge les RDV du mois en cours
        LocalDate debut = LocalDate.now().withDayOfMonth(1);
        LocalDate fin = debut.plusMonths(1).minusDays(1);

        SwingWorker<List<RendezVousRow>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<RendezVousRow> doInBackground() {
                return controller.chargerRendezVous(medecinId, debut, fin);
            }

            @Override
            protected void done() {
                try {
                    rdvList = get();
                    tableModel.setRowCount(0);
                    for (RendezVousRow r : rdvList) {
                        tableModel.addRow(new Object[]{
                                r.getId(),
                                r.getNomPatient() + " " + r.getPrenomPatient(),
                                r.getNomMedecin(),
                                r.getDebut().format(DATE_FORMAT),
                                r.getFin().format(DATE_FORMAT),
                                r.getMotif(),
                                r.getStatut()
                        });
                    }
                    lblInfo.setText(rdvList.size() + " RDV(s) trouvé(s).");
                } catch (Exception e) {
                    lblInfo.setText("Erreur de chargement.");
                    JOptionPane.showMessageDialog(RendezVousPanel.this,
                            "Erreur : " + e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                } finally {
                    btnRafraichir.setEnabled(true);
                }
            }
        };
        worker.execute();
    }
}