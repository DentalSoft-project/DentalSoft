package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Antecedent;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.service.impl.AntecedentServiceImpl;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.ModernTableStyler;
import ma.dentalsoft.ui.components.PillButton;
import ma.dentalsoft.ui.controllers.AntecedentPatientController;
import ma.dentalsoft.ui.i18n.UiPopups;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.List;

/**
 * Fenêtre modale affichant les antécédents médicaux et allergies d'un patient
 * directement depuis l'écran de consultation (avec ajout / retrait rapide).
 */
public class AntecedentsAllergiesDialog extends JDialog {

    private final long patientId;
    private final AntecedentPatientController patientController = new AntecedentPatientController();
    private final ma.dentalsoft.service.api.AntecedentService referentielService = resoudreReferentielService();

    private static ma.dentalsoft.service.api.AntecedentService resoudreReferentielService() {
        try {
            var bean = ma.dentalsoft.config.ApplicationContext.getInstance()
                    .getBean(ma.dentalsoft.service.api.AntecedentService.class);
            if (bean != null) {
                return bean;
            }
        } catch (Exception ignored) {
            // Repli direct si le bean n'est pas enregistré dans ApplicationContext
        }
        return new AntecedentServiceImpl(new ma.dentalsoft.repository.impl.jdbc_mysql.JdbcAntecedentRepository(), null);
    }

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Antécédent / Allergie", "Catégorie", "Niveau de risque"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JLabel lblAlerte = new JLabel(" ");
    private final DefaultComboBoxModel<Antecedent> cmbModel = new DefaultComboBoxModel<>();
    private final JComboBox<Antecedent> cmbAntecedents = new JComboBox<>(cmbModel);
    private List<Antecedent> antecedentsPatient = List.of();

    public AntecedentsAllergiesDialog(Window owner, long patientId) {
        super(owner, "Antécédents & Allergies du patient", ModalityType.APPLICATION_MODAL);
        this.patientId = patientId;

        setLayout(new BorderLayout(0, 12));
        getContentPane().setBackground(UiColors.BACKGROUND);
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        // En-tête + bandeau d'alerte risque élevé
        JPanel entete = new JPanel(new BorderLayout(0, 6));
        entete.setOpaque(false);
        JLabel titre = new JLabel("Antécédents médicaux & Allergies");
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.PRIMARY);

        lblAlerte.setFont(UiTypography.bold(12));
        lblAlerte.setOpaque(true);
        lblAlerte.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        lblAlerte.setBackground(new Color(0xEFF6FF));
        lblAlerte.setForeground(UiColors.PRIMARY);

        entete.add(titre, BorderLayout.NORTH);
        entete.add(lblAlerte, BorderLayout.SOUTH);

        // Tableau des antécédents/allergies du patient
        CardPanel cardTable = new CardPanel(new BorderLayout(0, 8), 14, 12);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane sp = new JScrollPane(table);
        ModernTableStyler.apply(table, sp);
        sp.setPreferredSize(new Dimension(580, 220));
        cardTable.add(sp, BorderLayout.CENTER);

        // Barre d'ajout / retrait rapide
        JPanel barreAjout = new JPanel(new BorderLayout(8, 0));
        barreAjout.setOpaque(false);
        barreAjout.add(cmbAntecedents, BorderLayout.CENTER);

        JButton btnAjouter = new PillButton("+ Associer", PillButton.Style.TEAL_PRIMARY);
        btnAjouter.addActionListener(e -> associerSelection());

        JButton btnRetirer = new PillButton("Retirer", PillButton.Style.DANGER_SOFT);
        btnRetirer.addActionListener(e -> dissocierSelection());

        JButton btnFermer = new PillButton("Fermer", PillButton.Style.OUTLINED);
        btnFermer.addActionListener(e -> dispose());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        actions.add(btnAjouter);
        actions.add(btnRetirer);
        actions.add(btnFermer);
        barreAjout.add(actions, BorderLayout.EAST);

        add(entete, BorderLayout.NORTH);
        add(cardTable, BorderLayout.CENTER);
        add(barreAjout, BorderLayout.SOUTH);

        pack();
        setMinimumSize(new Dimension(640, 400));
        setLocationRelativeTo(owner);

        chargerDonnees();
    }

    private void chargerDonnees() {
        lblAlerte.setText("Chargement des antécédents et allergies...");
        new SwingWorker<Donnees, Void>() {
            @Override
            protected Donnees doInBackground() throws Exception {
                List<Antecedent> duPatient = patientController.listerParPatient(patientId);
                List<Antecedent> catalogue = referentielService.lister();
                return new Donnees(duPatient, catalogue);
            }

            @Override
            protected void done() {
                try {
                    Donnees d = get();
                    antecedentsPatient = d.duPatient();
                    model.setRowCount(0);
                    long nbEleves = 0;
                    for (Antecedent a : antecedentsPatient) {
                        String risque = a.getNiveauRisque() == null ? "FAIBLE" : a.getNiveauRisque().toUpperCase();
                        if ("ELEVE".equals(risque) || "ÉLEVÉ".equals(risque)) {
                            nbEleves++;
                        }
                        model.addRow(new Object[]{
                                a.getNom(),
                                a.getCategorie() != null ? a.getCategorie() : "Général",
                                risque
                        });
                    }
                    cmbModel.removeAllElements();
                    for (Antecedent a : d.catalogue()) {
                        cmbModel.addElement(a);
                    }
                    if (antecedentsPatient.isEmpty()) {
                        lblAlerte.setBackground(new Color(0xECFDF5));
                        lblAlerte.setForeground(new Color(0x047857));
                        lblAlerte.setText("Aucun antécédent ni allergie signalé pour ce patient.");
                    } else if (nbEleves > 0) {
                        lblAlerte.setBackground(new Color(0xFEF2F2));
                        lblAlerte.setForeground(new Color(0xB91C1C));
                        lblAlerte.setText("⚠ Vigilance clinique : " + nbEleves
                                + " antécédent(s) / allergie(s) à risque ÉLEVÉ (" + antecedentsPatient.size() + " au total).");
                    } else {
                        lblAlerte.setBackground(new Color(0xFFFBEB));
                        lblAlerte.setForeground(new Color(0xB45309));
                        lblAlerte.setText(antecedentsPatient.size() + " antécédent(s) / allergie(s) enregistré(s) pour ce patient.");
                    }
                } catch (Exception ex) {
                    lblAlerte.setBackground(new Color(0xFEF2F2));
                    lblAlerte.setForeground(new Color(0xB91C1C));
                    lblAlerte.setText("Erreur de chargement : " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void associerSelection() {
        Antecedent choix = (Antecedent) cmbAntecedents.getSelectedItem();
        if (choix == null || choix.getId() == null) {
            return;
        }
        Utilisateur u = SessionManager.getInstance().getUtilisateur();
        Long userId = u != null ? u.getIdUtilisateur() : null;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                patientController.affecter(patientId, choix.getId(), userId);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    chargerDonnees();
                } catch (Exception ex) {
                    UiPopups.error(AntecedentsAllergiesDialog.this,
                            "Impossible d'associer l'antécédent : " + ex.getMessage(),
                            "Antécédents/Allergies");
                }
            }
        }.execute();
    }

    private void dissocierSelection() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= antecedentsPatient.size()) {
            UiPopups.warning(this, "Sélectionnez un antécédent à retirer.", "Antécédents/Allergies");
            return;
        }
        Antecedent cible = antecedentsPatient.get(table.convertRowIndexToModel(row));
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                patientController.dissocier(patientId, cible.getId());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    chargerDonnees();
                } catch (Exception ex) {
                    UiPopups.error(AntecedentsAllergiesDialog.this,
                            "Impossible de retirer l'antécédent : " + ex.getMessage(),
                            "Antécédents/Allergies");
                }
            }
        }.execute();
    }

    private record Donnees(List<Antecedent> duPatient, List<Antecedent> catalogue) {}
}
