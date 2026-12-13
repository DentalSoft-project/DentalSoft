package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Role;
import ma.dentalsoft.dto.NotificationDTO;
import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.badges.BadgeStyle;
import ma.dentalsoft.ui.components.badges.BadgeStyles;
import ma.dentalsoft.ui.components.badges.StatusBadge;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.NotificationController;
import ma.dentalsoft.ui.controllers.StatistiqueController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Écran Swing M6 : tableau de bord opérationnel du jour (F13.1, RG-12)
 * et centre de notifications utilisateur (F13.3, F13.4).
 */
public class DashboardPanel extends JPanel {

    private static final DateTimeFormatter FORMAT_DATE_HEURE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color COULEUR_DANGER = new Color(0xA52331);
    private static final Color COULEUR_SUCCES = new Color(0x086A58);

    private final SessionManager session;
    private final StatistiqueController statistiqueController;
    private final NotificationController notificationController;

    private final JButton boutonActualiser = ButtonFactory.create("Actualiser", ButtonStyles.OUTLINED);
    private final JCheckBox caseNonLues = new JCheckBox("Non lues uniquement");
    private final JButton boutonMarquerLue = ButtonFactory.create("Marquer comme lue", ButtonStyles.SECONDARY);
    private final StatusBadge badgeNonLues = new StatusBadge("0 non lue", BadgeStyles.NEUTRAL);

    private final JLabel kpiRdvJour = creerValeurKpi();
    private final JLabel kpiAttente = creerValeurKpi();
    private final JLabel kpiImpayes = creerValeurKpi();
    private final JLabel kpiEncaissements = creerValeurKpi();
    private final JLabel kpiCharges = creerValeurKpi();
    private final JLabel kpiSolde = creerValeurKpi();

    private final NotificationTableModel modeleNotifications = new NotificationTableModel();
    private final JTable tableNotifications = new JTable(modeleNotifications);
    private final JLabel bandeauEtat = new JLabel(" ");

    private boolean chargementEnCours;

    public DashboardPanel(SessionManager session,
                          StatistiqueController statistiqueController,
                          NotificationController notificationController) {
        this.session = Objects.requireNonNull(session, "session est obligatoire");
        this.statistiqueController = Objects.requireNonNull(
                statistiqueController, "statistiqueController est obligatoire");
        this.notificationController = Objects.requireNonNull(
                notificationController, "notificationController est obligatoire");
        construireInterface();
        configurerEvenements();
        chargerTableauDeBord();
    }

    private void construireInterface() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(new EmptyBorder(18, 20, 16, 20));

        JPanel haut = new JPanel();
        haut.setOpaque(false);
        haut.setLayout(new BoxLayout(haut, BoxLayout.Y_AXIS));
        haut.add(creerEntete());
        haut.add(Box.createVerticalStrut(12));
        haut.add(creerKpisPrincipaux());
        if (estMedecin()) {
            haut.add(Box.createVerticalStrut(10));
            haut.add(creerKpisMedecin());
        }
        add(haut, BorderLayout.NORTH);

        add(creerCarteNotifications(), BorderLayout.CENTER);

        bandeauEtat.setFont(UiTypography.caption());
        bandeauEtat.setForeground(UiColors.SECONDARY);
        bandeauEtat.setBorder(new EmptyBorder(4, 2, 0, 2));
        add(bandeauEtat, BorderLayout.SOUTH);
    }

    private JPanel creerEntete() {
        JPanel entete = new JPanel(new BorderLayout(12, 0));
        entete.setOpaque(false);

        String prenom = session.estValide() && session.getUtilisateur() != null
                ? session.getUtilisateur().getPrenom()
                : "";
        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        JLabel titre = new JLabel(prenom.isBlank() ? "Tableau de bord" : "Bonjour, " + prenom);
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sousTitre = new JLabel("Synthèse du jour — " + DisplayFormats.formatDate(LocalDate.now()));
        sousTitre.setFont(UiTypography.caption());
        sousTitre.setForeground(UiColors.SECONDARY);
        titres.add(titre);
        titres.add(Box.createVerticalStrut(2));
        titres.add(sousTitre);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(boutonActualiser);

        entete.add(titres, BorderLayout.WEST);
        entete.add(actions, BorderLayout.EAST);
        return entete;
    }

    private JPanel creerKpisPrincipaux() {
        JPanel grille = new JPanel(new GridLayout(1, 4, 12, 0));
        grille.setOpaque(false);
        grille.add(creerCarteKpi("RDV du jour", kpiRdvJour, UiColors.PRIMARY));
        grille.add(creerCarteKpi("Patients en attente", kpiAttente, UiColors.ACCENT));
        grille.add(creerCarteKpi("Factures impayées", kpiImpayes, UiColors.WARNING));
        grille.add(creerCarteKpi("Encaissements du jour", kpiEncaissements, COULEUR_SUCCES));
        return grille;
    }

    private JPanel creerKpisMedecin() {
        JPanel grille = new JPanel(new GridLayout(1, 2, 12, 0));
        grille.setOpaque(false);
        grille.add(creerCarteKpi("Charges du jour (Médecin)", kpiCharges, COULEUR_DANGER));
        grille.add(creerCarteKpi("Solde net du jour (Médecin)", kpiSolde, UiColors.PRIMARY));
        return grille;
    }

    private CardPanel creerCarteKpi(String libelle, JLabel valeur, Color accent) {
        CardPanel carte = new CardPanel(new BorderLayout(0, 6));
        carte.setBorder(new EmptyBorder(12, 14, 12, 14));
        JLabel lbl = new JLabel(libelle);
        lbl.setFont(UiTypography.caption());
        lbl.setForeground(UiColors.SECONDARY);
        valeur.setForeground(accent);
        carte.add(lbl, BorderLayout.NORTH);
        carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }

    private static JLabel creerValeurKpi() {
        JLabel lbl = new JLabel("—");
        lbl.setFont(UiTypography.bold(17));
        return lbl;
    }

    private CardPanel creerCarteNotifications() {
        CardPanel carte = new CardPanel(new BorderLayout(0, 10));
        carte.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel entete = new JPanel(new BorderLayout(8, 0));
        entete.setOpaque(false);

        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        gauche.setOpaque(false);
        JLabel titre = new JLabel("Mes notifications");
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.PRIMARY);
        gauche.add(titre);
        gauche.add(badgeNonLues);

        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        droite.setOpaque(false);
        caseNonLues.setOpaque(false);
        caseNonLues.setFont(UiTypography.body());
        droite.add(caseNonLues);
        droite.add(boutonMarquerLue);

        entete.add(gauche, BorderLayout.WEST);
        entete.add(droite, BorderLayout.EAST);
        carte.add(entete, BorderLayout.NORTH);

        TableStyler.applyTo(tableNotifications);
        tableNotifications.setRowHeight(32);
        tableNotifications.getColumnModel().getColumn(1).setCellRenderer(new PrioriteBadgeRenderer());
        tableNotifications.getColumnModel().getColumn(5).setCellRenderer(new EtatLectureBadgeRenderer());

        JScrollPane scroll = new JScrollPane(tableNotifications);
        scroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        scroll.getViewport().setBackground(UiColors.SURFACE);
        carte.add(scroll, BorderLayout.CENTER);
        return carte;
    }

    private void configurerEvenements() {
        boutonActualiser.addActionListener(e -> chargerTableauDeBord());
        caseNonLues.addActionListener(e -> chargerNotificationsSeulement());
        boutonMarquerLue.addActionListener(e -> marquerSelectionCommeLue());
        tableNotifications.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mettreAJourActions();
            }
        });
    }

    public void chargerTableauDeBord() {
        boolean nonLues = caseNonLues.isSelected();
        setEtat(EtatEcran.CHARGEMENT, "Actualisation du tableau de bord...");
        executerAsync(
                () -> new DonneesDashboard(
                        statistiqueController.obtenirTableauDeBordDuJour(),
                        notificationController.listerMesNotifications(nonLues)),
                donnees -> {
                    afficherStatistiques(donnees.statistiques());
                    afficherNotifications(donnees.notifications());
                    setEtat(EtatEcran.SUCCES, "Tableau de bord actualisé.");
                },
                () -> setEtat(EtatEcran.ERREUR, "Impossible de charger les indicateurs du jour."));
    }

    private void chargerNotificationsSeulement() {
        boolean nonLues = caseNonLues.isSelected();
        setEtat(EtatEcran.CHARGEMENT, "Chargement des notifications...");
        executerAsync(
                () -> notificationController.listerMesNotifications(nonLues),
                notifications -> {
                    afficherNotifications(notifications);
                    setEtat(EtatEcran.SUCCES, "Notifications actualisées.");
                },
                null);
    }

    private void marquerSelectionCommeLue() {
        int row = tableNotifications.getSelectedRow();
        if (row < 0 || row >= modeleNotifications.getRowCount()) {
            return;
        }
        NotificationDTO notif = modeleNotifications.getNotification(row);
        if (notif.isLue()) {
            return;
        }
        setEtat(EtatEcran.CHARGEMENT, "Marquage de la notification comme lue...");
        executerAsync(
                () -> notificationController.marquerCommeLue(notif.id()),
                maj -> {
                    setEtat(EtatEcran.SUCCES, "Notification marquée comme lue.");
                    chargerNotificationsSeulement();
                },
                null);
    }

    private void afficherStatistiques(StatistiqueDTO stats) {
        if (stats == null) {
            return;
        }
        kpiRdvJour.setText(String.valueOf(stats.rdvDuJour()));
        kpiAttente.setText(String.valueOf(stats.patientsEnAttente()));
        kpiImpayes.setText(stats.nombreFacturesImpayees()
                + " (" + formaterMontant(stats.montantImpayes()) + ")");
        kpiEncaissements.setText(formaterMontant(stats.totalRecettes()));
        if (estMedecin()) {
            kpiCharges.setText(stats.totalCharges() == null ? "—" : formaterMontant(stats.totalCharges()));
            if (stats.solde() != null) {
                kpiSolde.setText(formaterMontant(stats.solde()));
                kpiSolde.setForeground(stats.solde().compareTo(BigDecimal.ZERO) >= 0
                        ? COULEUR_SUCCES : COULEUR_DANGER);
            } else {
                kpiSolde.setText("—");
            }
        }
    }

    private void afficherNotifications(List<NotificationDTO> notifications) {
        List<NotificationDTO> liste = notifications == null ? List.of() : notifications;
        modeleNotifications.setNotifications(liste);
        long nonLues = liste.stream().filter(n -> !n.isLue()).count();
        badgeNonLues.setText(nonLues + (nonLues > 1 ? " non lues" : " non lue"));
        badgeNonLues.setBadgeStyle(nonLues > 0 ? BadgeStyles.WARNING : BadgeStyles.NEUTRAL);
        mettreAJourActions();
    }

    private boolean estMedecin() {
        return session.estValide() && session.aLeRole(Role.MEDECIN);
    }

    private void setEtat(EtatEcran etat, String texte) {
        chargementEnCours = etat == EtatEcran.CHARGEMENT;
        bandeauEtat.setText(texte == null || texte.isBlank() ? " " : texte);
        bandeauEtat.setForeground(switch (etat) {
            case ERREUR, SAISIE_INVALIDE -> COULEUR_DANGER;
            case SUCCES -> COULEUR_SUCCES;
            default -> UiColors.SECONDARY;
        });
        boutonActualiser.setEnabled(!chargementEnCours);
        caseNonLues.setEnabled(!chargementEnCours);
        mettreAJourActions();
    }

    private void mettreAJourActions() {
        int row = tableNotifications.getSelectedRow();
        boolean selectionNonLue = !chargementEnCours
                && row >= 0
                && row < modeleNotifications.getRowCount()
                && !modeleNotifications.getNotification(row).isLue();
        boutonMarquerLue.setEnabled(selectionNonLue);
    }

    private <T> void executerAsync(TacheAsync<T> tache, Consumer<T> apresSucces, Runnable apresErreur) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return tache.executer();
            }

            @Override
            protected void done() {
                try {
                    apresSucces.accept(get());
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    String message = cause.getMessage() != null
                            ? cause.getMessage() : "Erreur inattendue lors du chargement.";
                    setEtat(EtatEcran.ERREUR, message);
                    if (apresErreur != null) {
                        apresErreur.run();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private static String formaterDate(LocalDateTime date) {
        return date == null ? "—" : FORMAT_DATE_HEURE.format(date);
    }

    private static String formaterMontant(BigDecimal montant) {
        if (montant == null) {
            return "0,00 DH";
        }
        return DisplayFormats.formatAmount(montant.setScale(2, RoundingMode.HALF_UP));
    }

    private record DonneesDashboard(StatistiqueDTO statistiques, List<NotificationDTO> notifications) {}

    @FunctionalInterface
    private interface TacheAsync<T> {
        T executer() throws Exception;
    }

    private static final class NotificationTableModel extends AbstractTableModel {
        private static final String[] COLONNES = {"Date", "Priorité", "Type", "Objet", "Message", "État"};
        private List<NotificationDTO> notifications = List.of();

        void setNotifications(List<NotificationDTO> notifications) {
            this.notifications = new ArrayList<>(notifications);
            fireTableDataChanged();
        }

        NotificationDTO getNotification(int row) {
            return notifications.get(row);
        }

        @Override public int getRowCount() { return notifications.size(); }
        @Override public int getColumnCount() { return COLONNES.length; }
        @Override public String getColumnName(int col) { return COLONNES[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            NotificationDTO n = notifications.get(row);
            return switch (col) {
                case 0 -> formaterDate(n.dateNotification());
                case 1 -> n.priorite() == null ? "NORMALE" : n.priorite();
                case 2 -> n.type() == null ? "—" : n.type();
                case 3 -> n.objet() == null ? "—" : n.objet();
                case 4 -> n.message() == null ? "—" : n.message();
                case 5 -> n.isLue() ? "Lue" : "Non lue";
                default -> "";
            };
        }
    }

    private static final class PrioriteBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            String texte = value == null ? "NORMALE" : value.toString();
            BadgeStyle style = switch (texte.toUpperCase(Locale.ROOT)) {
                case "HAUTE", "URGENTE", "ELEVEE" -> BadgeStyles.DANGER;
                case "MOYENNE" -> BadgeStyles.WARNING;
                default -> BadgeStyles.INFO;
            };
            var badge = new StatusBadge(texte, style);
            var conteneur = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 5));
            conteneur.setBackground(isSelected ? UiColors.SELECTION_BACKGROUND : UiColors.SURFACE);
            conteneur.add(badge);
            return conteneur;
        }
    }

    private static final class EtatLectureBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            String texte = value == null ? "—" : value.toString();
            var badge = new StatusBadge(texte,
                    "Non lue".equals(texte) ? BadgeStyles.WARNING : BadgeStyles.SUCCESS);
            var conteneur = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 5));
            conteneur.setBackground(isSelected ? UiColors.SELECTION_BACKGROUND : UiColors.SURFACE);
            conteneur.add(badge);
            return conteneur;
        }
    }
}
