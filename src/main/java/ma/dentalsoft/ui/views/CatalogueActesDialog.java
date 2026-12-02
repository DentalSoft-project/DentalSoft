package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.security.SessionManager;
import ma.dentalsoft.service.CatalogueActesService;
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
import javax.swing.JTextField;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class CatalogueActesDialog extends JDialog {
    private final CatalogueActesService service;
    private final TableauActesModel model = new TableauActesModel();
    private final JTable tableau = new JTable(model);
    private final JButton btnDisponibilite = ButtonFactory.create("Archiver", ButtonStyles.OUTLINED);

    public CatalogueActesDialog(Window owner, CatalogueActesService service) throws SQLException {
        super(owner, "Catalogue des actes dentaires", ModalityType.APPLICATION_MODAL);
        this.service = service;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new java.awt.Dimension(850, 430));
        setSize(980, 500);
        setLocationRelativeTo(owner);
        setContentPane(creerContenu());
        actualiserTableau();
    }

    private JPanel creerContenu() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        root.setBackground(UiColors.BACKGROUND);

        JLabel titre = new JLabel("Catalogue des actes dentaires");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);

        JLabel sousTitre = new JLabel("Tarifs d'exemple modifiables selon ceux du cabinet.");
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

        JButton btnAjouter = ButtonFactory.create("Ajouter", ButtonStyles.PRIMARY);
        btnAjouter.addActionListener(event -> afficherFormulaire(null));

        JButton btnModifier = ButtonFactory.create("Modifier", ButtonStyles.OUTLINED);
        btnModifier.addActionListener(event -> {
            Acte selection = acteSelectionne();
            if (selection != null) {
                afficherFormulaire(selection);
            }
        });

        btnDisponibilite.addActionListener(event -> changerDisponibilite());

        JButton btnFermer = ButtonFactory.create("Fermer", ButtonStyles.SECONDARY);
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

    private void afficherFormulaire(Acte acte) {
        JTextField txtLibelle = new JTextField(acte == null ? "" : acte.getLibelle());
        JTextField txtCategorie = new JTextField(acte == null ? "" : acte.getCategorie());
        JTextField txtDescription = new JTextField(acte == null ? "" : acte.getDescription());
        JTextField txtPrix = new JTextField(acte == null ? "" : acte.getPrix().toPlainString());

        JPanel formulaire = new JPanel(new GridLayout(0, 2, 8, 8));
        formulaire.add(new JLabel("Libellé"));
        formulaire.add(txtLibelle);
        formulaire.add(new JLabel("Catégorie"));
        formulaire.add(txtCategorie);
        formulaire.add(new JLabel("Description"));
        formulaire.add(txtDescription);
        formulaire.add(new JLabel("Prix (MAD)"));
        formulaire.add(txtPrix);

        int resultat = JOptionPane.showConfirmDialog(
                this,
                formulaire,
                acte == null ? "Ajouter un acte" : "Modifier un acte",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (resultat != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            BigDecimal prix = new BigDecimal(txtPrix.getText().trim());
            if (acte == null) {
                service.ajouter(txtLibelle.getText(), txtCategorie.getText(),
                        txtDescription.getText(), prix);
            } else {
                service.modifier(acte.getId(), txtLibelle.getText(), txtCategorie.getText(),
                        txtDescription.getText(), prix);
            }
            actualiserTableau();
        } catch (NumberFormatException ex) {
            afficherErreur("Prix invalide", "Veuillez saisir un montant numérique valide.");
        } catch (SQLException ex) {
            afficherErreur("Erreur de stockage", ex.getMessage());
        } catch (RuntimeException ex) {
            afficherErreur("Enregistrement impossible", ex.getMessage());
        }
    }

    private void changerDisponibilite() {
        Acte acte = acteSelectionne();
        if (acte == null) {
            return;
        }
        try {
            service.changerDisponibilite(acte.getId(), !acte.isActif());
            actualiserTableau();
        } catch (SQLException | RuntimeException ex) {
            afficherErreur("Modification impossible", ex.getMessage());
        }
    }

    private void actualiserTableau() throws SQLException {
        model.setActes(service.listerTous());
        actualiserActionDisponibilite();
    }

    private void actualiserActionDisponibilite() {
        Acte acte = acteSelectionne();
        btnDisponibilite.setEnabled(acte != null);
        btnDisponibilite.setText(acte != null && !acte.isActif() ? "Réactiver" : "Archiver");
    }

    private Acte acteSelectionne() {
        int ligne = tableau.getSelectedRow();
        if (ligne < 0) {
            return null;
        }
        return model.getActe(tableau.convertRowIndexToModel(ligne));
    }

    private void afficherErreur(String titre, String message) {
        JOptionPane.showMessageDialog(this, message, titre, JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UiTheme.install();
            if (!SessionManager.hasPermission(Permission.REFERENTIELS_CONSULTER)) {
                JOptionPane.showMessageDialog(
                        null,
                        "Ouvrez le catalogue depuis une session authentifiée disposant des droits requis.",
                        "Accès refusé",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }
            try {
                new CatalogueActesDialog(null, new CatalogueActesService()).setVisible(true);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(
                        null,
                        ex.getMessage(),
                        "Catalogue indisponible",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }

    private static final class TableauActesModel extends AbstractTableModel {
        private static final String[] COLONNES = {"ID", "Acte", "Catégorie", "Description", "Prix (MAD)", "État"};
        private List<Acte> actes = List.of();

        public void setActes(List<Acte> actes) {
            this.actes = List.copyOf(actes);
            fireTableDataChanged();
        }

        public Acte getActe(int ligne) {
            return actes.get(ligne);
        }

        @Override
        public int getRowCount() {
            return actes.size();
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
            Acte acte = actes.get(ligne);
            return switch (colonne) {
                case 0 -> acte.getId();
                case 1 -> acte.getLibelle();
                case 2 -> acte.getCategorie();
                case 3 -> acte.getDescription();
                case 4 -> acte.getPrix().toPlainString();
                case 5 -> acte.isActif() ? "Actif" : "Archivé";
                default -> throw new IndexOutOfBoundsException("Colonne inconnue : " + colonne);
            };
        }
    }
}
