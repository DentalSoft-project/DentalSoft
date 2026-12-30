package ma.dentalsoft.ui.views;

import com.formdev.flatlaf.FlatClientProperties;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.ScrollablePagePanel;
import ma.dentalsoft.ui.components.WrapLayout;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Panneau générique stylisé : recherche, tableau et actions Ajouter / Modifier / Supprimer / Actualiser. */
public abstract class AbstractCrudPanel<T> extends JPanel {

    private final DefaultTableModel model;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField champRecherche = new JTextField(20);
    private final JLabel lblEtat = new JLabel(" ");
    private final JButton btnAjouter = ButtonFactory.create("+ Ajouter", ButtonStyles.PRIMARY);
    private final JButton btnModifier = ButtonFactory.create("Modifier", ButtonStyles.OUTLINED);
    private final JButton btnSupprimer = ButtonFactory.create("Supprimer", ButtonStyles.DANGER);
    private final JButton btnRafraichir = ButtonFactory.create("Actualiser", ButtonStyles.OUTLINED);
    private List<T> donnees = new ArrayList<>();
    private boolean chargementEnCours;

    protected AbstractCrudPanel(String[] colonnes) {
        setLayout(new BorderLayout(0, 12));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(12, 4, 4, 4));

        model = new DefaultTableModel(colonnes, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(model);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableStyler.applyTo(table);

        champRecherche.setPreferredSize(new Dimension(240, 36));
        champRecherche.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Rechercher…");
        champRecherche.putClientProperty("JComponent.roundRect", Boolean.TRUE);
        champRecherche.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, Boolean.TRUE);
        champRecherche.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrerTableau(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrerTableau(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrerTableau(); }
        });

        btnAjouter.addActionListener(e -> ajouterAction());
        btnModifier.addActionListener(e -> modifierAction());
        btnSupprimer.addActionListener(e -> supprimerAction());
        btnRafraichir.addActionListener(e -> rafraichir());

        table.getSelectionModel().addListSelectionListener(e -> actualiserEtatBoutons());

        JPanel barreHaut = new JPanel(new BorderLayout(10, 6));
        barreHaut.setOpaque(false);

        JPanel zoneRecherche = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        zoneRecherche.setOpaque(false);
        zoneRecherche.add(champRecherche);
        barreHaut.add(zoneRecherche, BorderLayout.WEST);

        JPanel boutons = new JPanel(new WrapLayout(FlowLayout.RIGHT, 8, 2));
        boutons.setOpaque(false);
        boutons.add(btnAjouter);
        boutons.add(btnModifier);
        boutons.add(btnSupprimer);
        boutons.add(btnRafraichir);
        barreHaut.add(boutons, BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(table);
        ScrollablePagePanel.configurerTableResponsive(table, scroll, 640);

        lblEtat.setFont(UiTypography.caption());
        lblEtat.setForeground(UiColors.SECONDARY);

        CardPanel carte = new CardPanel(new BorderLayout(0, 12), 16, 20);
        carte.add(barreHaut, BorderLayout.NORTH);
        carte.add(scroll, BorderLayout.CENTER);
        carte.add(lblEtat, BorderLayout.SOUTH);

        add(carte, BorderLayout.CENTER);
        actualiserEtatBoutons();
    }

    // ---- À implémenter par chaque onglet ----
    protected abstract List<T> charger();
    protected abstract Object[] ligne(T element);
    /** Affiche le formulaire. Retourne l'élément saisi, ou null si l'utilisateur annule. */
    protected abstract T saisir(T existant);
    protected abstract void creer(T element, Long userId);
    protected abstract void mettreAJour(T element, Long userId);
    protected abstract void retirer(T element, Long userId);
    protected abstract String libelleElement(T element);

    /** Identifiant de l'utilisateur connecté, pour l'audit (RG6). */
    protected Long utilisateurCourant() {
        var u = SessionManager.getInstance().getUtilisateur();
        return u != null ? u.getIdUtilisateur() : null;
    }

    public void rafraichir() {
        if (chargementEnCours) {
            return;
        }
        chargementEnCours = true;
        lblEtat.setText("Chargement…");
        actualiserEtatBoutons();
        new SwingWorker<List<T>, Void>() {
            @Override
            protected List<T> doInBackground() {
                return charger();
            }

            @Override
            protected void done() {
                chargementEnCours = false;
                try {
                    donnees = get();
                    model.setRowCount(0);
                    for (T t : donnees) {
                        model.addRow(ligne(t));
                    }
                    filtrerTableau();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    lblEtat.setText("Erreur de chargement");
                    if (cause instanceof RuntimeException re) {
                        erreur(re);
                    } else {
                        JOptionPane.showMessageDialog(AbstractCrudPanel.this,
                                cause.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                    }
                } finally {
                    actualiserEtatBoutons();
                }
            }
        }.execute();
    }

    private void filtrerTableau() {
        String texte = champRecherche.getText();
        if (texte == null || texte.isBlank()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(texte.trim())));
        }
        int visibles = table.getRowCount();
        int total = donnees.size();
        if (visibles == total) {
            lblEtat.setText(total + " élément(s)");
        } else {
            lblEtat.setText(visibles + " sur " + total + " élément(s)");
        }
    }

    private void actualiserEtatBoutons() {
        boolean selectionne = table.getSelectedRow() >= 0;
        btnAjouter.setEnabled(!chargementEnCours);
        btnRafraichir.setEnabled(!chargementEnCours);
        btnModifier.setEnabled(!chargementEnCours && selectionne);
        btnSupprimer.setEnabled(!chargementEnCours && selectionne);
    }

    private void ajouterAction() {
        try {
            T nouveau = saisir(null);
            if (nouveau == null) return;
            creer(nouveau, utilisateurCourant());
            rafraichir();
        } catch (RuntimeException ex) {
            erreur(ex);
        }
    }

    private void modifierAction() {
        T selection = selection();
        if (selection == null) return;
        try {
            T modifie = saisir(selection);
            if (modifie == null) return;
            mettreAJour(modifie, utilisateurCourant());
            rafraichir();
        } catch (RuntimeException ex) {
            erreur(ex);
        }
    }

    private void supprimerAction() {
        T selection = selection();
        if (selection == null) return;
        int choix = JOptionPane.showConfirmDialog(this,
                "Supprimer « " + libelleElement(selection) + " » ?",
                "Confirmation", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choix != JOptionPane.YES_OPTION) return;
        try {
            retirer(selection, utilisateurCourant());
            rafraichir();
        } catch (RuntimeException ex) {
            erreur(ex);
        }
    }

    private T selection() {
        int vue = table.getSelectedRow();
        if (vue < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez d'abord une ligne.",
                    "Information", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return donnees.get(table.convertRowIndexToModel(vue));
    }

    /** Affiche un formulaire libellé/champ ; retourne true si l'utilisateur valide. */
    protected boolean dialogue(String titre, String[] labels, JComponent[] champs) {
        JPanel p = new JPanel(new GridLayout(0, 2, 10, 10));
        p.setBorder(BorderFactory.createEmptyBorder(6, 4, 6, 4));
        for (int i = 0; i < labels.length; i++) {
            JLabel lbl = new JLabel(labels[i]);
            lbl.setFont(UiTypography.label());
            p.add(lbl);
            p.add(champs[i]);
        }
        return JOptionPane.showConfirmDialog(this, p, titre,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    /** Convertit un champ texte en BigDecimal (accepte la virgule). */
    protected static java.math.BigDecimal decimal(JTextField champ) {
        return new java.math.BigDecimal(champ.getText().trim().replace(',', '.'));
    }

    protected void erreur(RuntimeException ex) {
        String message = ex instanceof NumberFormatException
                ? "Valeur numérique invalide (exemple : 250.00)."
                : ex.getMessage();
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}
