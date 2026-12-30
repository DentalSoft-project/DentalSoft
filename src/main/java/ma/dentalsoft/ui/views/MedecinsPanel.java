package ma.dentalsoft.ui.views;

import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcMedecinStatsRepository;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

/**
 * Vue dédiée « Gestion des médecins » sans SQL direct (délègue à {@link JdbcMedecinStatsRepository}).
 */
public final class MedecinsPanel extends JPanel {

    private final JdbcMedecinStatsRepository repository = new JdbcMedecinStatsRepository();
    private final Runnable onOuvrirUtilisateurs;
    private final JTextField txtRecherche = new JTextField(20);
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Praticien", "Login", "Spécialité", "Téléphone", "Email", "RDV", "Consultations", "Statut"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JLabel lblResume = new JLabel(" ");

    public MedecinsPanel(Runnable onOuvrirUtilisateurs) {
        this.onOuvrirUtilisateurs = onOuvrirUtilisateurs;
        initUi();
        charger();
    }

    private void initUi() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel titre = new JLabel("Gestion des médecins");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sous = new JLabel("Répertoire des praticiens dentaires du cabinet et suivi de leur activité.");
        sous.setFont(UiTypography.body());
        sous.setForeground(UiColors.SECONDARY);

        JPanel titres = new JPanel(new BorderLayout(0, 2));
        titres.setOpaque(false);
        titres.add(titre, BorderLayout.NORTH);
        titres.add(sous, BorderLayout.SOUTH);

        JButton btnGerer = ButtonFactory.create("+ Ajouter / Modifier un médecin", ButtonStyles.PRIMARY);
        btnGerer.addActionListener(e -> {
            if (onOuvrirUtilisateurs != null) {
                onOuvrirUtilisateurs.run();
            }
        });
        JButton btnActualiser = ButtonFactory.create("Actualiser", ButtonStyles.SECONDARY);
        btnActualiser.addActionListener(e -> charger());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(new JLabel("Filtrer :"));
        actions.add(txtRecherche);
        actions.add(btnGerer);
        actions.add(btnActualiser);
        txtRecherche.addActionListener(e -> charger());

        JPanel entete = new JPanel(new BorderLayout(12, 0));
        entete.setOpaque(false);
        entete.add(titres, BorderLayout.WEST);
        entete.add(actions, BorderLayout.EAST);
        add(entete, BorderLayout.NORTH);

        TableStyler.applyTo(table);
        CardPanel carte = new CardPanel(new BorderLayout(0, 10), 16, 14);
        carte.add(new JScrollPane(table), BorderLayout.CENTER);
        lblResume.setFont(UiTypography.caption());
        lblResume.setForeground(UiColors.SECONDARY);
        carte.add(lblResume, BorderLayout.SOUTH);
        add(carte, BorderLayout.CENTER);
    }

    private void charger() {
        String filtre = txtRecherche.getText();
        new SwingWorker<List<Object[]>, Void>() {
            @Override
            protected List<Object[]> doInBackground() {
                return repository.listerMedecinsAvecActivite(filtre);
            }

            @Override
            protected void done() {
                try {
                    List<Object[]> rows = get();
                    model.setRowCount(0);
                    for (Object[] r : rows) {
                        model.addRow(r);
                    }
                    lblResume.setText(rows.size() + " médecin(s) enregistré(s).");
                } catch (Exception ex) {
                    java.util.logging.Logger.getLogger(MedecinsPanel.class.getName())
                            .log(java.util.logging.Level.WARNING, "Impossible de charger la liste des médecins", ex);
                }
            }
        }.execute();
    }
}
