package ma.dentalsoft.ui.views;

import ma.dentalsoft.config.JdbcConnectionFactory;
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
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Vue dédiée « Gestion des médecins » pour l'Administrateur : liste les praticiens,
 * leur spécialité, statut, coordonnées et volume d'activité (RDV / consultations).
 */
public final class MedecinsPanel extends JPanel {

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
        String filtre = txtRecherche.getText() == null ? "" : txtRecherche.getText().trim().toLowerCase();
        new SwingWorker<List<Object[]>, Void>() {
            @Override
            protected List<Object[]> doInBackground() {
                List<Object[]> rows = new ArrayList<>();
                String sql = """
                        SELECT u.id_utilisateur, CONCAT('Dr. ', u.prenom, ' ', u.nom) AS nom_complet,
                               u.login, COALESCE(u.specialite, 'Chirurgie dentaire') AS spec,
                               COALESCE(u.telephone, '—') AS tel, COALESCE(u.email, '—') AS email,
                               u.actif,
                               (SELECT COUNT(*) FROM rdv r WHERE r.medecin_id = u.id_utilisateur AND r.statut NOT IN ('ANNULE','ANNULEE')) AS nb_rdv,
                               (SELECT COUNT(*) FROM consultation_module c WHERE c.medecin_id = u.id_utilisateur AND c.statut <> 'ANNULEE') AS nb_cons
                        FROM utilisateurs u
                        JOIN roles ro ON ro.id_role = u.id_role
                        WHERE ro.code = 'MEDECIN'
                        ORDER BY u.nom, u.prenom
                        """;
                try (Connection cn = JdbcConnectionFactory.getConnection();
                     PreparedStatement ps = cn.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String nom = rs.getString("nom_complet");
                        String spec = rs.getString("spec");
                        if (!filtre.isEmpty()
                                && !nom.toLowerCase().contains(filtre)
                                && !spec.toLowerCase().contains(filtre)) {
                            continue;
                        }
                        rows.add(new Object[]{
                                rs.getLong("id_utilisateur"),
                                nom,
                                rs.getString("login"),
                                spec,
                                rs.getString("tel"),
                                rs.getString("email"),
                                rs.getInt("nb_rdv"),
                                rs.getInt("nb_cons"),
                                rs.getBoolean("actif") ? "Actif" : "Inactif"
                        });
                    }
                } catch (SQLException ignored) {
                    // Ignore
                }
                return rows;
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
                } catch (Exception ignored) {
                    // Ignore
                }
            }
        }.execute();
    }
}
