package ma.dentalsoft.ui.views;

import ma.dentalsoft.config.BackupSettings;
import ma.dentalsoft.domain.Sauvegarde;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcJournalAuditRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcSauvegardeRepository;
import ma.dentalsoft.service.api.SauvegardeService;
import ma.dentalsoft.service.impl.JournalAuditServiceImpl;
import ma.dentalsoft.service.impl.SauvegardeServiceImpl;
import ma.dentalsoft.session.SessionManager;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ExecutionException;

/** Écran des sauvegardes : création d'un dump MySQL et historique. */
public class SauvegardePanel extends JPanel {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final SauvegardeService service;
    private final DefaultTableModel model;
    private final JButton btnCreer = new JButton("Créer une sauvegarde");
    private final JLabel statut = new JLabel(" ");

    public SauvegardePanel() {
        this.service = new SauvegardeServiceImpl(
                new JdbcSauvegardeRepository(),
                new JournalAuditServiceImpl(new JdbcJournalAuditRepository()),
                BackupSettings.load());

        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        model = new DefaultTableModel(
                new String[]{"ID", "Fichier", "Taille (Ko)", "Date de création", "Chemin"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(26);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton btnRafraichir = new JButton("Rafraîchir");
        btnCreer.addActionListener(e -> lancerSauvegarde());
        btnRafraichir.addActionListener(e -> charger());

        JPanel bas = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bas.add(btnCreer);
        bas.add(btnRafraichir);
        bas.add(statut);
        add(bas, BorderLayout.SOUTH);

        charger();
    }

    /** Identifiant de l'utilisateur connecté, pour l'audit (RG6). */
    private Long utilisateurCourant() {
        var u = SessionManager.getInstance().getUtilisateur();
        return u != null ? u.getIdUtilisateur() : null;
    }

    private void charger() {
        try {
            model.setRowCount(0);
            for (Sauvegarde s : service.lister()) {
                model.addRow(new Object[]{s.getId(), s.getNomFichier(), s.getTailleKo(),
                        s.getDateCreation() != null ? s.getDateCreation().format(FORMAT) : "",
                        s.getCheminAcces()});
            }
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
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
                    statut.setText("Sauvegarde créée : " + s.getNomFichier());
                    charger();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    statut.setText(" ");
                    JOptionPane.showMessageDialog(SauvegardePanel.this,
                            ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage(),
                            "Échec de la sauvegarde", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}