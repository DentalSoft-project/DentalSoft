package ma.dentalsoft.ui.views;

import ma.dentalsoft.config.BackupSettings;
import ma.dentalsoft.domain.Sauvegarde;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcJournalAuditRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcSauvegardeRepository;
import ma.dentalsoft.service.api.SauvegardeService;
import ma.dentalsoft.service.impl.JournalAuditServiceImpl;
import ma.dentalsoft.service.impl.SauvegardeServiceImpl;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.ScrollablePagePanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Écran des sauvegardes : création d'un dump MySQL et historique. */
public class SauvegardePanel extends JPanel {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final SauvegardeService service;
    private final DefaultTableModel model;
    private final JButton btnCreer = ButtonFactory.create("+ Créer une sauvegarde", ButtonStyles.PRIMARY);
    private final JButton btnRafraichir = ButtonFactory.create("Actualiser", ButtonStyles.OUTLINED);
    private final JLabel statut = new JLabel(" ");

    public SauvegardePanel() {
        this.service = new SauvegardeServiceImpl(
                new JdbcSauvegardeRepository(),
                new JournalAuditServiceImpl(new JdbcJournalAuditRepository()),
                BackupSettings.load());

        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

        btnCreer.addActionListener(e -> lancerSauvegarde());
        btnRafraichir.addActionListener(e -> charger());

        add(ScrollablePagePanel.creerEntetePage(
                "Sauvegardes",
                "Création de sauvegardes MySQL et historique des exports",
                btnCreer,
                btnRafraichir), BorderLayout.NORTH);

        model = new DefaultTableModel(
                new String[]{"ID", "Fichier", "Taille (Ko)", "Date de création", "Chemin"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableStyler.applyTo(table);

        JScrollPane scroll = new JScrollPane(table);
        ScrollablePagePanel.configurerTableResponsive(table, scroll, 680);

        statut.setFont(UiTypography.caption());
        statut.setForeground(UiColors.SECONDARY);

        CardPanel carte = new CardPanel(new BorderLayout(0, 12), 16, 20);
        carte.add(scroll, BorderLayout.CENTER);
        carte.add(statut, BorderLayout.SOUTH);
        add(carte, BorderLayout.CENTER);

        charger();
    }

    /** Identifiant de l'utilisateur connecté, pour l'audit (RG6). */
    private Long utilisateurCourant() {
        var u = SessionManager.getInstance().getUtilisateur();
        return u != null ? u.getIdUtilisateur() : null;
    }

    private void charger() {
        btnRafraichir.setEnabled(false);
        statut.setText("Chargement des sauvegardes…");
        new SwingWorker<List<Sauvegarde>, Void>() {
            @Override
            protected List<Sauvegarde> doInBackground() {
                return service.lister();
            }

            @Override
            protected void done() {
                btnRafraichir.setEnabled(true);
                try {
                    List<Sauvegarde> liste = get();
                    model.setRowCount(0);
                    for (Sauvegarde s : liste) {
                        model.addRow(new Object[]{s.getId(), s.getNomFichier(), s.getTailleKo(),
                                s.getDateCreation() != null ? s.getDateCreation().format(FORMAT) : "",
                                s.getCheminAcces()});
                    }
                    statut.setText(liste.size() + " sauvegarde(s) enregistrée(s).");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    statut.setText("Chargement interrompu.");
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    statut.setText("Erreur : " + cause.getMessage());
                    JOptionPane.showMessageDialog(SauvegardePanel.this, cause.getMessage(),
                            "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void lancerSauvegarde() {
        btnCreer.setEnabled(false);
        statut.setText("Sauvegarde en cours...");
        final Long userId = utilisateurCourant(); // lu ici, sur le thread d'affichage

        // mysqldump peut durer : on ne bloque pas le thread d'affichage.
        new SwingWorker<Sauvegarde, Void>() {
            @Override protected Sauvegarde doInBackground() {
                return service.creer(userId);
            }

            @Override protected void done() {
                btnCreer.setEnabled(true);
                try {
                    Sauvegarde s = get();
                    statut.setText("Sauvegarde créée : " + s.getNomFichier() + " (" + s.getTailleKo() + " Ko)");
                    charger();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    statut.setText("Sauvegarde interrompue.");
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    statut.setText("Échec de la sauvegarde.");
                    JOptionPane.showMessageDialog(SauvegardePanel.this, cause.getMessage(),
                            "Erreur de sauvegarde", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
