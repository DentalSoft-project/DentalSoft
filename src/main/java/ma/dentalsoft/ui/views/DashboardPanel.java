package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.dto.NotificationDTO;
import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.NotificationController;
import ma.dentalsoft.ui.controllers.StatistiqueController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Tableau de bord principal (ACCUEIL) pour le Médecin et la Secrétaire :
 * affiche les indicateurs du jour (RDV, salle d'attente, recettes, impayés, solde)
 * les raccourcis de navigation et le centre de notifications de l'utilisateur connecté.
 */
public class DashboardPanel extends JPanel {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final SessionManager session;
    private final StatistiqueController statistiqueController;
    private final NotificationController notificationController;
    private final Consumer<String> navigationCallback;

    private final JLabel lblRdvJour = new JLabel("—");
    private final JLabel lblPatientsAttente = new JLabel("—");
    private final JLabel lblRecettesJour = new JLabel("—");
    private final JLabel lblImpayes = new JLabel("—");
    private final JLabel lblCharges = new JLabel("—");
    private final JLabel lblSolde = new JLabel("—");
    private final JLabel lblStatut = new JLabel(" ");

    private DefaultTableModel notifModel;
    private JTable tableNotifs;
    private JButton btnMarquerLue;
    private JButton btnRafraichir;
    private List<NotificationDTO> notifications = List.of();

    public DashboardPanel(
            SessionManager session,
            StatistiqueController statistiqueController,
            NotificationController notificationController,
            Consumer<String> navigationCallback) {
        this.session = Objects.requireNonNull(session, "session");
        this.statistiqueController = statistiqueController;
        this.notificationController = notificationController;
        this.navigationCallback = navigationCallback;

        initComponents();
        chargerDonnees();
    }

    private void initComponents() {
        setLayout(new BorderLayout(0, 16));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        String prenom = session.getUtilisateur() == null ? "" : session.getUtilisateur().getPrenom();
        JLabel titre = new JLabel("Tableau de bord — Bienvenue, " + prenom + " !");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sousTitre = new JLabel(
                "Synthèse quotidienne de l'activité du cabinet YOU SMILE et notifications personnelles.");
        sousTitre.setFont(UiTypography.body());
        sousTitre.setForeground(UiColors.SECONDARY);

        JPanel titres = new JPanel(new GridLayout(2, 1, 0, 2));
        titres.setOpaque(false);
        titres.add(titre);
        titres.add(sousTitre);

        btnRafraichir = ButtonFactory.create("Actualiser", ButtonStyles.SECONDARY);
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        entete.add(titres, BorderLayout.WEST);
        JPanel enteteDroite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        enteteDroite.setOpaque(false);
        enteteDroite.add(btnRafraichir);
        entete.add(enteteDroite, BorderLayout.EAST);

        JPanel grilleKpi = new JPanel(new GridLayout(2, 3, 12, 12));
        grilleKpi.setOpaque(false);
        grilleKpi.add(creerCarteKpi("Rendez-vous du jour", lblRdvJour));
        grilleKpi.add(creerCarteKpi("Patients en salle d'attente", lblPatientsAttente));
        grilleKpi.add(creerCarteKpi("Recettes encaissées (jour)", lblRecettesJour));
        grilleKpi.add(creerCarteKpi("Factures impayées", lblImpayes));
        grilleKpi.add(creerCarteKpi("Charges du jour", lblCharges));
        grilleKpi.add(creerCarteKpi("Solde net du jour", lblSolde));

        CardPanel raccourcis = new CardPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        JLabel lblAcces = new JLabel("Accès rapide : ");
        lblAcces.setFont(UiTypography.bold(12));
        lblAcces.setForeground(UiColors.PRIMARY);
        raccourcis.add(lblAcces);
        ajouterRaccourci(raccourcis, "Patients", "PATIENTS", Permission.PATIENTS_CONSULTER);
        ajouterRaccourci(raccourcis, "Rendez-vous", "RDV", Permission.RDV_CONSULTER);
        ajouterRaccourci(raccourcis, "AgendaFX", "AGENDA", Permission.AGENDA_CONSULTER);
        ajouterRaccourci(raccourcis, "Consultations", "CONSULTATIONS", Permission.CONSULTATIONS_CONSULTER);
        ajouterRaccourci(raccourcis, "Caisse / Facturation", "CAISSE", Permission.CAISSE_CONSULTER);

        JPanel haut = new JPanel(new BorderLayout(0, 12));
        haut.setOpaque(false);
        haut.add(entete, BorderLayout.NORTH);
        haut.add(grilleKpi, BorderLayout.CENTER);
        haut.add(raccourcis, BorderLayout.SOUTH);
        add(haut, BorderLayout.NORTH);

        CardPanel carteNotifs = new CardPanel(new BorderLayout(0, 10));
        JPanel barreNotif = new JPanel(new BorderLayout());
        barreNotif.setOpaque(false);
        JLabel titreNotifs = new JLabel("Mes notifications");
        titreNotifs.setFont(UiTypography.sectionTitle());
        titreNotifs.setForeground(UiColors.PRIMARY);
        barreNotif.add(titreNotifs, BorderLayout.WEST);

        JPanel actionsNotif = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsNotif.setOpaque(false);
        lblStatut.setFont(UiTypography.caption());
        lblStatut.setForeground(UiColors.SECONDARY);
        btnMarquerLue = ButtonFactory.create("Marquer comme lue", ButtonStyles.OUTLINED);
        btnMarquerLue.setEnabled(false);
        actionsNotif.add(lblStatut);
        actionsNotif.add(btnMarquerLue);
        barreNotif.add(actionsNotif, BorderLayout.EAST);

        notifModel = new DefaultTableModel(
                new String[]{"ID", "Date", "Priorité", "Objet", "Message", "État"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tableNotifs = new JTable(notifModel);
        tableNotifs.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableStyler.applyTo(tableNotifs);

        carteNotifs.add(barreNotif, BorderLayout.NORTH);
        carteNotifs.add(new JScrollPane(tableNotifs), BorderLayout.CENTER);
        add(carteNotifs, BorderLayout.CENTER);

        btnRafraichir.addActionListener(e -> chargerDonnees());
        tableNotifs.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                NotificationDTO n = notificationSelectionnee();
                btnMarquerLue.setEnabled(n != null && !n.isLue());
            }
        });
        btnMarquerLue.addActionListener(e -> marquerSelectionLue());
    }

    private void ajouterRaccourci(CardPanel panel, String libelle, String clePage, Permission requise) {
        if (navigationCallback != null && session.peut(requise)) {
            JButton bouton = ButtonFactory.create(libelle, ButtonStyles.OUTLINED);
            bouton.addActionListener(e -> navigationCallback.accept(clePage));
            panel.add(bouton);
        }
    }

    private CardPanel creerCarteKpi(String libelle, JLabel valeur) {
        CardPanel carte = new CardPanel(new BorderLayout(0, 4));
        JLabel titre = new JLabel(libelle);
        titre.setFont(UiTypography.caption());
        titre.setForeground(UiColors.SECONDARY);
        valeur.setFont(UiTypography.sectionTitle());
        valeur.setForeground(UiColors.PRIMARY);
        carte.add(titre, BorderLayout.NORTH);
        carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }

    private NotificationDTO notificationSelectionnee() {
        int row = tableNotifs.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int idx = tableNotifs.convertRowIndexToModel(row);
        return idx >= 0 && idx < notifications.size() ? notifications.get(idx) : null;
    }

    private void chargerDonnees() {
        if (statistiqueController == null && notificationController == null) {
            lblStatut.setText("Mode hors-ligne.");
            return;
        }
        btnRafraichir.setEnabled(false);
        lblStatut.setText("Chargement…");
        new SwingWorker<DashboardSnapshot, Void>() {
            @Override
            protected DashboardSnapshot doInBackground() throws Exception {
                StatistiqueDTO stats = null;
                if (statistiqueController != null && session.peut(Permission.GERER_CAISSE)) {
                    stats = statistiqueController.obtenirTableauDeBordDuJour();
                }
                List<NotificationDTO> notifs = notificationController != null
                        ? notificationController.listerMesNotifications(false)
                        : List.of();
                return new DashboardSnapshot(stats, notifs);
            }

            @Override
            protected void done() {
                btnRafraichir.setEnabled(true);
                try {
                    DashboardSnapshot snap = get();
                    appliquerStats(snap.stats());
                    appliquerNotifications(snap.notifications());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    lblStatut.setText("Données partiellement indisponibles.");
                }
            }
        }.execute();
    }

    private record DashboardSnapshot(
            StatistiqueDTO stats,
            List<NotificationDTO> notifications
    ) {
    }

    private void appliquerStats(StatistiqueDTO stats) {
        if (stats == null) {
            return;
        }
        lblRdvJour.setText(String.valueOf(stats.rdvDuJour()));
        lblPatientsAttente.setText(String.valueOf(stats.patientsEnAttente()));
        lblRecettesJour.setText(DisplayFormats.formatAmount(stats.totalRecettes()));
        lblImpayes.setText(stats.nombreFacturesImpayees() + " ("
                + DisplayFormats.formatAmount(stats.montantImpayes()) + ")");
        lblCharges.setText(stats.totalCharges() == null
                ? "Réservé Médecin" : DisplayFormats.formatAmount(stats.totalCharges()));
        lblSolde.setText(stats.solde() == null
                ? "Réservé Médecin" : DisplayFormats.formatAmount(stats.solde()));
    }

    private void appliquerNotifications(List<NotificationDTO> liste) {
        this.notifications = liste == null ? List.of() : List.copyOf(liste);
        notifModel.setRowCount(0);
        long nonLues = 0;
        for (NotificationDTO n : notifications) {
            if (!n.isLue()) {
                nonLues++;
            }
            notifModel.addRow(new Object[]{
                    n.id(),
                    n.dateNotification() == null ? "—" : n.dateNotification().format(DATE_FORMAT),
                    n.priorite() == null ? "NORMALE" : n.priorite(),
                    n.objet(),
                    n.message(),
                    n.isLue() ? "Lue" : "Non lue"
            });
        }
        lblStatut.setText(notifications.isEmpty()
                ? "Aucune notification."
                : nonLues + " non lue(s) / " + notifications.size() + " notification(s)");
        btnMarquerLue.setEnabled(false);
    }

    private void marquerSelectionLue() {
        NotificationDTO n = notificationSelectionnee();
        if (n == null || notificationController == null) {
            return;
        }
        new SwingWorker<NotificationDTO, Void>() {
            @Override
            protected NotificationDTO doInBackground() throws Exception {
                return notificationController.marquerCommeLue(n.id());
            }

            @Override
            protected void done() {
                try {
                    get();
                    chargerDonnees();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    JOptionPane.showMessageDialog(DashboardPanel.this,
                            ex.getCause() == null ? "Erreur" : ex.getCause().getMessage(),
                            "Notifications", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
