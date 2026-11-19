package ma.dentalsoft.ui.views;

import ma.dentalsoft.session.SessionManager;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Panneau générique : tableau + boutons Ajouter / Modifier / Supprimer / Rafraîchir. */
public abstract class AbstractCrudPanel<T> extends JPanel {

    private final DefaultTableModel model;
    private final JTable table;
    private List<T> donnees = new ArrayList<>();

    protected AbstractCrudPanel(String[] colonnes) {
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        model = new DefaultTableModel(colonnes, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(26);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton btnAjouter = new JButton("Ajouter");
        JButton btnModifier = new JButton("Modifier");
        JButton btnSupprimer = new JButton("Supprimer");
        JButton btnRafraichir = new JButton("Rafraîchir");

        btnAjouter.addActionListener(e -> ajouterAction());
        btnModifier.addActionListener(e -> modifierAction());
        btnSupprimer.addActionListener(e -> supprimerAction());
        btnRafraichir.addActionListener(e -> rafraichir());

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        boutons.add(btnAjouter);
        boutons.add(btnModifier);
        boutons.add(btnSupprimer);
        boutons.add(btnRafraichir);
        add(boutons, BorderLayout.SOUTH);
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
        try {
            donnees = charger();
            model.setRowCount(0);
            for (T t : donnees) model.addRow(ligne(t));
        } catch (RuntimeException ex) {
            erreur(ex);
        }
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
        JPanel p = new JPanel(new GridLayout(0, 2, 8, 8));
        for (int i = 0; i < labels.length; i++) {
            p.add(new JLabel(labels[i]));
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