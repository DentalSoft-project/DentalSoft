package ma.dentalsoft.ui.views;

import ma.dentalsoft.dto.MedicamentDTO;
import ma.dentalsoft.dto.MedicamentSaisieDTO;
import ma.dentalsoft.security.SessionManager;
import ma.dentalsoft.service.MedicamentService;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTheme;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;

public final class CatalogueMedicamentsDialog extends JDialog {
    private final MedicamentService service;
    private final TableauMedicamentsModel model = new TableauMedicamentsModel();
    private final JTable tableau = new JTable(model);
    private final JButton btnAjouter = ButtonFactory.create("Ajouter", ButtonStyles.PRIMARY);
    private final JButton btnModifier = ButtonFactory.create("Modifier", ButtonStyles.OUTLINED);
    private final JButton btnDisponibilite = ButtonFactory.create("Archiver", ButtonStyles.OUTLINED);
    private final JButton btnFermer = ButtonFactory.create("Fermer", ButtonStyles.SECONDARY);
    private boolean operationEnCours;

    public CatalogueMedicamentsDialog(Window owner, MedicamentService service) throws SQLException {
        super(owner, "Catalogue des médicaments", ModalityType.APPLICATION_MODAL);
        UiTheme.install();
        this.service = service;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new java.awt.Dimension(760, 420));
        setSize(ma.dentalsoft.ui.theme.UiTheme.fitToScreen(900, 500));
        setLocationRelativeTo(owner);
        setContentPane(creerContenu());
        actualiserTableau();
    }

    private JPanel creerContenu() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        root.setBackground(UiColors.BACKGROUND);

        JLabel titre = new JLabel("Catalogue des médicaments");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sousTitre = new JLabel("Les médicaments archivés restent visibles dans les anciennes ordonnances.");
        sousTitre.setFont(UiTypography.body());
        sousTitre.setForeground(UiColors.SECONDARY);
        JPanel entete = new JPanel(new GridLayout(2, 1, 0, 4));
        entete.setOpaque(false);
        entete.add(titre);
        entete.add(sousTitre);
        root.add(entete, BorderLayout.NORTH);

        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableau.setRowHeight(28);
        tableau.setFillsViewportHeight(true);
        tableau.getSelectionModel().addListSelectionListener(event -> actualiserActionDisponibilite());
        root.add(new JScrollPane(tableau), BorderLayout.CENTER);

        btnAjouter.addActionListener(event -> afficherFormulaire(null));
        btnModifier.addActionListener(event -> {
            MedicamentDTO selection = medicamentSelectionne();
            if (selection != null) {
                afficherFormulaire(selection);
            }
        });
        btnDisponibilite.addActionListener(event -> changerDisponibilite());
        btnFermer.addActionListener(event -> dispose());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(btnAjouter);
        actions.add(btnModifier);
        actions.add(btnDisponibilite);
        actions.add(btnFermer);
        root.add(actions, BorderLayout.SOUTH);
        return root;
    }

    private void afficherFormulaire(MedicamentDTO medicament) {
        JTextField txtNom = new JTextField(medicament == null ? "" : medicament.nom());
        JTextField txtForme = new JTextField(medicament == null ? "" : medicament.forme());
        JTextField txtDosage = new JTextField(medicament == null ? "" : medicament.dosage());
        JTextField txtDescription = new JTextField(medicament == null ? "" : medicament.description());
        JPanel formulaire = new JPanel(new GridLayout(0, 2, 8, 8));
        formulaire.add(new JLabel("Nom"));
        formulaire.add(txtNom);
        formulaire.add(new JLabel("Forme"));
        formulaire.add(txtForme);
        formulaire.add(new JLabel("Dosage"));
        formulaire.add(txtDosage);
        formulaire.add(new JLabel("Description"));
        formulaire.add(txtDescription);

        int resultat = JOptionPane.showConfirmDialog(this, formulaire,
                medicament == null ? "Ajouter un médicament" : "Modifier un médicament",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (resultat != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            MedicamentSaisieDTO saisie = new MedicamentSaisieDTO(
                    txtNom.getText(), txtForme.getText(), txtDosage.getText(), txtDescription.getText());
            executerOperation("Enregistrement impossible", () -> {
                if (medicament == null) {
                    service.ajouter(saisie);
                } else {
                    service.modifier(medicament.id(), saisie);
                }
                return service.listerTous();
            });
        } catch (RuntimeException ex) {
            afficherErreur("Enregistrement impossible", ex.getMessage());
        }
    }

    private void changerDisponibilite() {
        MedicamentDTO medicament = medicamentSelectionne();
        if (medicament == null) {
            return;
        }
        executerOperation("Modification impossible", () -> {
            service.changerDisponibilite(medicament.id(), !medicament.actif());
            return service.listerTous();
        });
    }

    private void actualiserTableau() {
        executerOperation("Catalogue indisponible", service::listerTous);
    }

    private void executerOperation(String titreErreur, Callable<List<MedicamentDTO>> operation) {
        if (operationEnCours) {
            return;
        }
        setOperationEnCours(true);
        new SwingWorker<List<MedicamentDTO>, Void>() {
            @Override
            protected List<MedicamentDTO> doInBackground() throws Exception {
                return operation.call();
            }

            @Override
            protected void done() {
                try {
                    model.setMedicaments(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    afficherErreur(titreErreur, "L'opération a été interrompue.");
                } catch (ExecutionException ex) {
                    afficherErreur(titreErreur, messageErreur(ex.getCause()));
                } finally {
                    setOperationEnCours(false);
                }
            }
        }.execute();
    }

    private void setOperationEnCours(boolean enCours) {
        operationEnCours = enCours;
        btnAjouter.setEnabled(!enCours);
        btnModifier.setEnabled(!enCours && medicamentSelectionne() != null);
        btnFermer.setEnabled(!enCours);
        actualiserActionDisponibilite();
    }

    private void actualiserActionDisponibilite() {
        MedicamentDTO medicament = medicamentSelectionne();
        btnDisponibilite.setEnabled(!operationEnCours && medicament != null);
        btnModifier.setEnabled(!operationEnCours && medicament != null);
        btnDisponibilite.setText(medicament != null && !medicament.actif() ? "Réactiver" : "Archiver");
    }

    private MedicamentDTO medicamentSelectionne() {
        int ligne = tableau.getSelectedRow();
        return ligne < 0 ? null : model.getMedicament(tableau.convertRowIndexToModel(ligne));
    }

    private void afficherErreur(String titre, String message) {
        JOptionPane.showMessageDialog(this, message, titre, JOptionPane.ERROR_MESSAGE);
    }

    private String messageErreur(Throwable erreur) {
        if (erreur == null) {
            return "Une erreur inattendue est survenue.";
        }
        Throwable cause = erreur;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        if (cause instanceof SQLException) {
            return "La base de données est indisponible. Vérifiez la connexion et réessayez.";
        }
        String message = cause.getMessage();
        return message == null || message.isBlank() ? cause.getClass().getSimpleName() : message;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UiTheme.install();
            SessionManager.login("demo", "MEDECIN", 1L);
            try {
                new CatalogueMedicamentsDialog(null,
                        ma.dentalsoft.config.ApplicationContext.getInstance().getMedicamentService())
                        .setVisible(true);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(null, ex.getMessage(),
                        "Catalogue indisponible", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static final class TableauMedicamentsModel extends AbstractTableModel {
        private static final String[] COLONNES = {"ID", "Nom", "Forme", "Dosage", "Description", "État"};
        private List<MedicamentDTO> medicaments = List.of();

        private void setMedicaments(List<MedicamentDTO> medicaments) {
            this.medicaments = List.copyOf(medicaments);
            fireTableDataChanged();
        }

        private MedicamentDTO getMedicament(int ligne) {
            return medicaments.get(ligne);
        }

        @Override
        public int getRowCount() {
            return medicaments.size();
        }

        @Override
        public int getColumnCount() {
            return COLONNES.length;
        }

        @Override
        public String getColumnName(int colonne) {
            return COLONNES[colonne];
        }

        @Override
        public Object getValueAt(int ligne, int colonne) {
            MedicamentDTO medicament = medicaments.get(ligne);
            return switch (colonne) {
                case 0 -> medicament.id();
                case 1 -> medicament.nom();
                case 2 -> medicament.forme();
                case 3 -> medicament.dosage();
                case 4 -> medicament.description();
                case 5 -> medicament.actif() ? "Actif" : "Archivé";
                default -> throw new IndexOutOfBoundsException("Colonne inconnue : " + colonne);
            };
        }
    }
}
