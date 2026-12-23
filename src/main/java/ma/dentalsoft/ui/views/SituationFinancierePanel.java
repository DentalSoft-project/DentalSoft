package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Role;
import ma.dentalsoft.dto.SituationFinanciereDTO;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.badges.BadgeStyle;
import ma.dentalsoft.ui.components.badges.BadgeStyles;
import ma.dentalsoft.ui.components.badges.StatusBadge;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.SituationFinanciereController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Écran Swing M6 : consultation des situations financières des dossiers patients
 * et réinitialisation réservée au Médecin (F11.6, F11.7, F11.8).
 */
public class SituationFinancierePanel extends JPanel {

    private static final Color COULEUR_DANGER = new Color(0xA52331);
    private static final Color COULEUR_SUCCES = new Color(0x086A58);

    private final SituationFinanciereController controller;
    private final SessionManager session;

    private final JButton boutonActualiser = ButtonFactory.create("Actualiser", ButtonStyles.OUTLINED);
    private final JButton boutonReinitialiser = ButtonFactory.create("Réinitialiser (Médecin)", ButtonStyles.OUTLINED);

    private final JLabel kpiNombreDossiers = creerValeurKpi();
    private final JLabel kpiTotalActes = creerValeurKpi();
    private final JLabel kpiTotalPaye = creerValeurKpi();
    private final JLabel kpiTotalCredit = creerValeurKpi();

    private final JTextField champRecherche = new JTextField(16);
    private final JComboBox<String> filtreSolde = new JComboBox<>(
            new String[]{"Toutes", "Avec solde dû", "Soldées"});
    private final JButton boutonChercherDossier = ButtonFactory.create("Rechercher dossier #", ButtonStyles.SECONDARY);

    private final SituationTableModel modeleTable = new SituationTableModel();
    private final JTable table = new JTable(modeleTable);

    private final JLabel bandeauEtat = new JLabel(" ");

    private List<SituationFinanciereDTO> toutesSituations = List.of();
    private SituationFinanciereDTO selection;
    private boolean chargementEnCours;

    public SituationFinancierePanel(SituationFinanciereController controller, SessionManager session) {
        this.controller = Objects.requireNonNull(controller, "controller est obligatoire");
        this.session = Objects.requireNonNull(session, "session est obligatoire");
        construireInterface();
        configurerEvenements();
        chargerSituations(null);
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
        haut.add(creerCartesKpi());
        haut.add(Box.createVerticalStrut(12));
        haut.add(creerBarreFiltres());
        add(haut, BorderLayout.NORTH);

        add(creerCarteTableau(), BorderLayout.CENTER);

        bandeauEtat.setFont(UiTypography.caption());
        bandeauEtat.setForeground(UiColors.SECONDARY);
        bandeauEtat.setBorder(new EmptyBorder(4, 2, 0, 2));
        add(bandeauEtat, BorderLayout.SOUTH);
    }

    private JPanel creerEntete() {
        JPanel entete = new JPanel(new BorderLayout(12, 0));
        entete.setOpaque(false);

        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        JLabel titre = new JLabel("Situations financières patients");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sousTitre = new JLabel("Suivi par dossier : total des actes, cumul payé et crédit (reste dû)");
        sousTitre.setFont(UiTypography.caption());
        sousTitre.setForeground(UiColors.SECONDARY);
        titres.add(titre);
        titres.add(Box.createVerticalStrut(2));
        titres.add(sousTitre);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(boutonActualiser);
        if (estMedecin()) {
            actions.add(boutonReinitialiser);
        }

        entete.add(titres, BorderLayout.WEST);
        entete.add(actions, BorderLayout.EAST);
        return entete;
    }

    private JPanel creerCartesKpi() {
        JPanel grille = new JPanel(new GridLayout(1, 4, 12, 0));
        grille.setOpaque(false);
        grille.add(creerCarteKpi("Dossiers suivis", kpiNombreDossiers, UiColors.PRIMARY));
        grille.add(creerCarteKpi("Total actes", kpiTotalActes, UiColors.TEXT));
        grille.add(creerCarteKpi("Total payé", kpiTotalPaye, COULEUR_SUCCES));
        grille.add(creerCarteKpi("Crédit global (reste dû)", kpiTotalCredit, UiColors.WARNING));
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
        lbl.setFont(UiTypography.bold(18));
        return lbl;
    }

    private CardPanel creerBarreFiltres() {
        CardPanel barre = new CardPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        barre.setBorder(new EmptyBorder(6, 12, 6, 12));

        JLabel lblRecherche = new JLabel("Dossier # / Statut :");
        lblRecherche.setFont(UiTypography.body());
        lblRecherche.setForeground(UiColors.TEXT);
        champRecherche.setPreferredSize(new Dimension(180, 32));
        champRecherche.setToolTipText("Filtrer par ID dossier ou statut, ou saisir un ID dossier précis");

        JLabel lblSolde = new JLabel("Solde :");
        lblSolde.setFont(UiTypography.body());
        lblSolde.setForeground(UiColors.TEXT);
        filtreSolde.setPreferredSize(new Dimension(150, 32));

        barre.add(lblRecherche);
        barre.add(champRecherche);
        barre.add(boutonChercherDossier);
        barre.add(lblSolde);
        barre.add(filtreSolde);
        return barre;
    }

    private CardPanel creerCarteTableau() {
        CardPanel carte = new CardPanel(new BorderLayout(0, 8));
        carte.setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel titre = new JLabel("Liste des situations financières");
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.PRIMARY);
        carte.add(titre, BorderLayout.NORTH);

        TableStyler.applyTo(table);
        table.setRowHeight(34);
        table.getColumnModel().getColumn(5).setCellRenderer(new StatutBadgeRenderer());

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        scroll.getViewport().setBackground(UiColors.SURFACE);
        carte.add(scroll, BorderLayout.CENTER);
        return carte;
    }

    private void configurerEvenements() {
        boutonActualiser.addActionListener(e -> chargerSituations(
                selection == null ? null : selection.id()));
        boutonReinitialiser.addActionListener(e -> confirmerEtReinitialiser());
        boutonChercherDossier.addActionListener(e -> rechercherDossierPrecis());

        filtreSolde.addActionListener(e -> appliquerFiltres());
        champRecherche.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { appliquerFiltres(); }
            @Override public void removeUpdate(DocumentEvent e) { appliquerFiltres(); }
            @Override public void changedUpdate(DocumentEvent e) { appliquerFiltres(); }
        });

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = table.getSelectedRow();
                selection = (row >= 0 && row < modeleTable.getRowCount())
                        ? modeleTable.getSituation(row)
                        : null;
                mettreAJourActions();
            }
        });
    }

    public void chargerSituations(Long selectionId) {
        setEtat(EtatEcran.CHARGEMENT, "Chargement des situations financières...");
        executerAsync(
                controller::listerSituationsFinancieres,
                situations -> {
                    this.toutesSituations = situations == null ? List.of() : situations;
                    mettreAJourKpis();
                    appliquerFiltres();
                    if (selectionId != null) {
                        selectionnerParId(selectionId);
                    }
                    if (this.toutesSituations.isEmpty()) {
                        setEtat(EtatEcran.VIDE, "Aucune situation financière enregistrée.");
                    } else {
                        setEtat(EtatEcran.SUCCES, this.toutesSituations.size() + " situation(s) financière(s) chargée(s).");
                    }
                },
                () -> setEtat(EtatEcran.ERREUR, "Impossible de charger les situations financières."));
    }

    private void rechercherDossierPrecis() {
        String saisie = champRecherche.getText() == null ? "" : champRecherche.getText().trim();
        if (saisie.isEmpty()) {
            chargerSituations(null);
            return;
        }
        long dossierId;
        try {
            dossierId = Long.parseLong(saisie);
        } catch (NumberFormatException ex) {
            setEtat(EtatEcran.SAISIE_INVALIDE, "Saisissez un identifiant numérique de dossier (ex. 1).");
            return;
        }
        setEtat(EtatEcran.CHARGEMENT, "Recherche du dossier #" + dossierId + "...");
        executerAsync(
                () -> controller.obtenirParDossier(dossierId),
                sf -> {
                    modeleTable.setSituations(List.of(sf));
                    table.setRowSelectionInterval(0, 0);
                    setEtat(EtatEcran.SUCCES, "Situation financière trouvée pour le dossier #" + dossierId + ".");
                },
                null);
    }

    private void confirmerEtReinitialiser() {
        if (selection == null) {
            return;
        }
        SituationFinanciereDTO cible = selection;
        int choix = JOptionPane.showConfirmDialog(this,
                "Réinitialiser la situation financière #" + cible.id()
                        + " (dossier #" + cible.dossierId() + ") à 0,00 DH ?\n"
                        + "Cette opération est réservée au Médecin et sera journalisée.",
                "Confirmation de réinitialisation",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        setEtat(EtatEcran.CHARGEMENT, "Réinitialisation en cours...");
        executerAsync(
                () -> controller.reinitialiserSituationFinanciere(cible.id()),
                sf -> {
                    setEtat(EtatEcran.SUCCES, "Situation financière #" + sf.id() + " réinitialisée.");
                    chargerSituations(sf.id());
                },
                null);
    }

    private void mettreAJourKpis() {
        BigDecimal actes = BigDecimal.ZERO;
        BigDecimal paye = BigDecimal.ZERO;
        BigDecimal credit = BigDecimal.ZERO;
        for (SituationFinanciereDTO sf : toutesSituations) {
            if (sf.totalActes() != null) {
                actes = actes.add(sf.totalActes());
            }
            if (sf.totalPaye() != null) {
                paye = paye.add(sf.totalPaye());
            }
            if (sf.credit() != null) {
                credit = credit.add(sf.credit());
            }
        }
        kpiNombreDossiers.setText(String.valueOf(toutesSituations.size()));
        kpiTotalActes.setText(formaterMontant(actes));
        kpiTotalPaye.setText(formaterMontant(paye));
        kpiTotalCredit.setText(formaterMontant(credit));
    }

    private void appliquerFiltres() {
        String recherche = champRecherche.getText() == null
                ? "" : champRecherche.getText().trim().toLowerCase(Locale.ROOT);
        String filtre = (String) filtreSolde.getSelectedItem();

        List<SituationFinanciereDTO> filtrees = new ArrayList<>();
        for (SituationFinanciereDTO sf : toutesSituations) {
            BigDecimal credit = sf.credit() == null ? BigDecimal.ZERO : sf.credit();
            if ("Avec solde dû".equals(filtre) && credit.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if ("Soldées".equals(filtre) && credit.compareTo(BigDecimal.ZERO) != 0) {
                continue;
            }
            if (!recherche.isEmpty()) {
                String dossier = sf.dossierId() == null ? "" : String.valueOf(sf.dossierId());
                String statut = sf.statut() == null ? "" : sf.statut().toLowerCase(Locale.ROOT);
                if (!dossier.contains(recherche) && !statut.contains(recherche)) {
                    continue;
                }
            }
            filtrees.add(sf);
        }
        modeleTable.setSituations(filtrees);
    }

    private void selectionnerParId(Long sfId) {
        for (int i = 0; i < modeleTable.getRowCount(); i++) {
            if (Objects.equals(modeleTable.getSituation(i).id(), sfId)) {
                table.setRowSelectionInterval(i, i);
                return;
            }
        }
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
        boutonChercherDossier.setEnabled(!chargementEnCours);
        mettreAJourActions();
    }

    private void mettreAJourActions() {
        boutonReinitialiser.setEnabled(!chargementEnCours && selection != null && estMedecin());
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
                            ? cause.getMessage() : "Erreur inattendue lors de l'opération.";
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

    private static String formaterMontant(BigDecimal montant) {
        if (montant == null) {
            return "0,00 DH";
        }
        return DisplayFormats.formatAmount(montant.setScale(2, RoundingMode.HALF_UP));
    }

    @FunctionalInterface
    private interface TacheAsync<T> {
        T executer() throws Exception;
    }

    private static final class SituationTableModel extends AbstractTableModel {
        private static final String[] COLONNES = {
                "ID SF", "Dossier #", "Total Actes", "Total Payé", "Crédit (Reste dû)", "Statut", "Promo"
        };
        private List<SituationFinanciereDTO> situations = List.of();

        void setSituations(List<SituationFinanciereDTO> situations) {
            this.situations = new ArrayList<>(situations);
            fireTableDataChanged();
        }

        SituationFinanciereDTO getSituation(int row) {
            return situations.get(row);
        }

        @Override public int getRowCount() { return situations.size(); }
        @Override public int getColumnCount() { return COLONNES.length; }
        @Override public String getColumnName(int col) { return COLONNES[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            SituationFinanciereDTO sf = situations.get(row);
            return switch (col) {
                case 0 -> "#" + sf.id();
                case 1 -> "#" + sf.dossierId();
                case 2 -> formaterMontant(sf.totalActes());
                case 3 -> formaterMontant(sf.totalPaye());
                case 4 -> formaterMontant(sf.credit());
                case 5 -> sf.statut() == null ? "—" : sf.statut();
                case 6 -> sf.enPromo() == null || sf.enPromo().isBlank() ? "Non" : sf.enPromo();
                default -> "";
            };
        }
    }

    private static final class StatutBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            String texte = value == null ? "—" : value.toString();
            BadgeStyle style = switch (texte.toUpperCase(Locale.ROOT)) {
                case "SOLDEE", "A_JOUR", "ACTIF" -> BadgeStyles.SUCCESS;
                case "EN_RETARD", "IMPAYEE", "BLOQUE" -> BadgeStyles.DANGER;
                case "EN_COURS", "PARTIELLE" -> BadgeStyles.WARNING;
                default -> BadgeStyles.INFO;
            };
            var badge = new StatusBadge(texte, style);
            var conteneur = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
            conteneur.setBackground(isSelected ? UiColors.SELECTION_BACKGROUND : UiColors.SURFACE);
            conteneur.add(badge);
            return conteneur;
        }
    }
}
