package ma.dentalsoft.ui.views;

import com.formdev.flatlaf.FlatClientProperties;
import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.security.SessionManager;
import ma.dentalsoft.service.CatalogueActesService;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.ScrollablePagePanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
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
import javax.swing.RowFilter;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

public class CatalogueActesDialog extends JDialog {
    private final CatalogueActesService service;
    private final boolean lectureSeule;
    private final TableauActesModel model = new TableauActesModel();
    private final JTable tableau = new JTable(model);
    private final TableRowSorter<TableauActesModel> sorter = new TableRowSorter<>(model);
    private final JTextField champRecherche = new JTextField(22);
    private final JTextField txtPrixApplique = new JTextField(10);
    private final JButton btnSelectionner = ButtonFactory.create("Sélectionner cet acte", ButtonStyles.PRIMARY);
    private final JButton btnAjouter = ButtonFactory.create("+ Ajouter", ButtonStyles.PRIMARY);
    private final JButton btnModifier = ButtonFactory.create("Modifier", ButtonStyles.OUTLINED);
    private final JButton btnDisponibilite = ButtonFactory.create("Archiver", ButtonStyles.OUTLINED);
    private final JButton btnFermer = ButtonFactory.create("Fermer", ButtonStyles.OUTLINED);
    private boolean operationEnCours;
    private Acte acteChoisi;
    private BigDecimal prixAppliqueChoisi;

    public CatalogueActesDialog(Window owner, CatalogueActesService service) throws SQLException {
        this(owner, service, false);
    }

    public CatalogueActesDialog(Window owner, CatalogueActesService service, boolean lectureSeule)
            throws SQLException {
        super(owner, "Catalogue des actes dentaires", ModalityType.APPLICATION_MODAL);
        this.service = service;
        this.lectureSeule = lectureSeule;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(860, 480));
        setSize(UiTheme.fitToScreen(980, 540));
        setLocationRelativeTo(owner);
        setContentPane(creerContenu());
        if (UiTheme.isDarkMode()) {
            UiTheme.applyThemeToTree(getContentPane());
        }
        actualiserTableau();
    }

    /** Retourne l'acte sélectionné en mode consultation, ou {@code null} si annulé. */
    public Acte getActeChoisi() {
        return acteChoisi;
    }

    /** Retourne le prix unitaire appliqué choisi pour cette intervention, ou {@code null} si annulé. */
    public BigDecimal getPrixAppliqueChoisi() {
        return prixAppliqueChoisi;
    }

    private JPanel creerContenu() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBorder(BorderFactory.createEmptyBorder(16, 20, 18, 20));
        root.setBackground(UiColors.BACKGROUND);

        String sousTitreTexte = lectureSeule
                ? "Sélectionnez un acte et ajustez si besoin le prix appliqué à cette consultation (sans modifier le catalogue)."
                : "Tarifs de référence du cabinet.";
        root.add(ScrollablePagePanel.creerEntetePage("Catalogue des actes dentaires", sousTitreTexte),
                BorderLayout.NORTH);

        champRecherche.setPreferredSize(new Dimension(260, 36));
        champRecherche.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Rechercher un acte ou une catégorie…");
        champRecherche.putClientProperty("JComponent.roundRect", Boolean.TRUE);
        champRecherche.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, Boolean.TRUE);
        champRecherche.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrer(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrer(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrer(); }
        });

        tableau.setRowSorter(sorter);
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableStyler.applyTo(tableau);
        tableau.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                actualiserActionDisponibilite();
            }
        });
        if (lectureSeule) {
            tableau.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getClickCount() == 2 && btnSelectionner.isEnabled()) {
                        confirmerSelectionConsultation();
                    }
                }
            });
        }

        JScrollPane scroll = new JScrollPane(tableau);
        ScrollablePagePanel.configurerTableResponsive(tableau, scroll, 700);

        JPanel barreFiltre = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        barreFiltre.setOpaque(false);
        barreFiltre.add(champRecherche);

        CardPanel carte = new CardPanel(new BorderLayout(0, 12), 16, 20);
        carte.add(barreFiltre, BorderLayout.NORTH);
        carte.add(scroll, BorderLayout.CENTER);
        root.add(carte, BorderLayout.CENTER);

        btnSelectionner.addActionListener(event -> confirmerSelectionConsultation());
        btnAjouter.addActionListener(event -> afficherFormulaire(null));
        btnModifier.addActionListener(event -> {
            Acte selection = acteSelectionne();
            if (selection != null) {
                afficherFormulaire(selection);
            }
        });
        btnDisponibilite.addActionListener(event -> changerDisponibilite());
        btnFermer.addActionListener(event -> dispose());

        JPanel pied = new JPanel(new BorderLayout(12, 0));
        pied.setOpaque(false);

        if (lectureSeule) {
            JPanel zonePrix = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            zonePrix.setOpaque(false);
            JLabel lblPrix = new JLabel("Prix appliqué (MAD) :");
            lblPrix.setFont(UiTypography.label());
            lblPrix.setForeground(UiColors.TEXT);
            txtPrixApplique.setPreferredSize(new Dimension(120, 36));
            txtPrixApplique.putClientProperty("JComponent.roundRect", Boolean.TRUE);
            txtPrixApplique.setToolTipText("Tarif appliqué uniquement à cette intervention (ne modifie pas le catalogue)");
            zonePrix.add(lblPrix);
            zonePrix.add(txtPrixApplique);
            pied.add(zonePrix, BorderLayout.WEST);
        }

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        if (lectureSeule) {
            actions.add(btnSelectionner);
        } else {
            actions.add(btnAjouter);
            actions.add(btnModifier);
            actions.add(btnDisponibilite);
        }
        actions.add(btnFermer);
        pied.add(actions, BorderLayout.EAST);

        root.add(pied, BorderLayout.SOUTH);
        return root;
    }

    private void filtrer() {
        String texte = champRecherche.getText();
        if (texte == null || texte.isBlank()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(texte.trim())));
        }
    }

    private void confirmerSelectionConsultation() {
        Acte selection = acteSelectionne();
        if (selection == null) {
            return;
        }
        String textePrix = txtPrixApplique.getText() == null ? "" : txtPrixApplique.getText().trim().replace(',', '.');
        try {
            BigDecimal prix = textePrix.isEmpty()
                    ? selection.getPrix()
                    : new BigDecimal(textePrix);
            if (prix.compareTo(BigDecimal.ZERO) < 0) {
                afficherErreur("Prix invalide", "Le prix appliqué doit être positif ou nul.");
                return;
            }
            if (prix.stripTrailingZeros().scale() > 2) {
                afficherErreur("Prix invalide", "Le prix appliqué ne peut pas dépasser deux décimales.");
                return;
            }
            this.acteChoisi = selection;
            this.prixAppliqueChoisi = prix.setScale(2, RoundingMode.HALF_UP);
            dispose();
        } catch (NumberFormatException ex) {
            afficherErreur("Prix invalide", "Veuillez saisir un montant numérique valide (ex : 350.00).");
        }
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
            BigDecimal prix = new BigDecimal(txtPrix.getText().trim().replace(',', '.'));
            String libelle = txtLibelle.getText();
            String categorie = txtCategorie.getText();
            String description = txtDescription.getText();
            executerOperation("Enregistrement impossible", () -> {
                if (acte == null) {
                    service.ajouter(libelle, categorie, description, prix);
                } else {
                    service.modifier(acte.getId(), libelle, categorie, description, prix);
                }
                return service.listerTous();
            });
        } catch (NumberFormatException ex) {
            afficherErreur("Prix invalide", "Veuillez saisir un montant numérique valide.");
        } catch (RuntimeException ex) {
            afficherErreur("Enregistrement impossible", ex.getMessage());
        }
    }

    private void changerDisponibilite() {
        Acte acte = acteSelectionne();
        if (acte == null) {
            return;
        }
        executerOperation("Modification impossible", () -> {
            service.changerDisponibilite(acte.getId(), !acte.isActif());
            return service.listerTous();
        });
    }

    private void actualiserTableau() {
        executerOperation("Catalogue indisponible",
                lectureSeule ? service::listerActifs : service::listerTous);
    }

    private void executerOperation(String titreErreur, Callable<List<Acte>> operation) {
        if (operationEnCours) {
            return;
        }
        setOperationEnCours(true);
        new SwingWorker<List<Acte>, Void>() {
            @Override
            protected List<Acte> doInBackground() throws Exception {
                return operation.call();
            }

            @Override
            protected void done() {
                try {
                    model.setActes(get());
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
        btnAjouter.setEnabled(!lectureSeule && !enCours);
        btnModifier.setEnabled(!lectureSeule && !enCours && acteSelectionne() != null);
        btnFermer.setEnabled(!enCours);
        actualiserActionDisponibilite();
    }

    private void actualiserActionDisponibilite() {
        Acte acte = acteSelectionne();
        btnDisponibilite.setEnabled(!lectureSeule && !operationEnCours && acte != null);
        btnModifier.setEnabled(!lectureSeule && !operationEnCours && acte != null);
        btnDisponibilite.setText(acte != null && !acte.isActif() ? "Réactiver" : "Archiver");
        if (lectureSeule) {
            btnSelectionner.setEnabled(!operationEnCours && acte != null);
            txtPrixApplique.setEnabled(!operationEnCours && acte != null);
            txtPrixApplique.setText(acte == null
                    ? ""
                    : acte.getPrix().setScale(2, RoundingMode.HALF_UP).toPlainString());
        }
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
