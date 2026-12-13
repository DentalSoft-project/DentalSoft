package ma.dentalsoft.ui.views;

import ma.dentalsoft.dto.ChargeDTO;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.forms.FormFieldPanel;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.ChargeController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Écran Swing M6 : gestion des charges du cabinet, réservée au Médecin (F12.2, BF-32).
 */
public class ChargePanel extends JPanel {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMAT_DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color COULEUR_DANGER = new Color(0xA52331);
    private static final Color COULEUR_SUCCES = new Color(0x086A58);

    private final ChargeController controller;

    private final JButton boutonActualiser = ButtonFactory.create("Actualiser", ButtonStyles.OUTLINED);
    private final JButton boutonNouvelle = ButtonFactory.create("+ Nouvelle charge", ButtonStyles.PRIMARY);

    private final JLabel kpiNombre = creerValeurKpi();
    private final JLabel kpiTotal = creerValeurKpi();

    private final JComboBox<String> filtrePeriode = new JComboBox<>(
            new String[]{"Toutes les charges", "Ce mois", "Personnalisée"});
    private final JTextField champDebut = new JTextField(10);
    private final JTextField champFin = new JTextField(10);
    private final JButton boutonFiltrer = ButtonFactory.create("Filtrer", ButtonStyles.SECONDARY);
    private final JTextField champRecherche = new JTextField(18);

    private final ChargeTableModel modeleTable = new ChargeTableModel();
    private final JTable table = new JTable(modeleTable);
    private final JLabel bandeauEtat = new JLabel(" ");

    private List<ChargeDTO> chargesChargees = List.of();
    private boolean chargementEnCours;

    public ChargePanel(ChargeController controller) {
        this.controller = Objects.requireNonNull(controller, "controller est obligatoire");
        construireInterface();
        initialiserDatesMois();
        configurerEvenements();
        chargerCharges();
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
        JLabel titre = new JLabel("Charges du cabinet");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sousTitre = new JLabel("Saisie et suivi des dépenses (loyer, consommables, matériel) — accès Médecin uniquement");
        sousTitre.setFont(UiTypography.caption());
        sousTitre.setForeground(UiColors.SECONDARY);
        titres.add(titre);
        titres.add(Box.createVerticalStrut(2));
        titres.add(sousTitre);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(boutonActualiser);
        actions.add(boutonNouvelle);

        entete.add(titres, BorderLayout.WEST);
        entete.add(actions, BorderLayout.EAST);
        return entete;
    }

    private JPanel creerCartesKpi() {
        JPanel grille = new JPanel(new GridLayout(1, 2, 12, 0));
        grille.setOpaque(false);
        grille.add(creerCarteKpi("Nombre de charges (période)", kpiNombre, UiColors.PRIMARY));
        grille.add(creerCarteKpi("Total des charges", kpiTotal, COULEUR_DANGER));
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
        CardPanel barre = new CardPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        barre.setBorder(new EmptyBorder(6, 12, 6, 12));

        filtrePeriode.setPreferredSize(new Dimension(160, 32));
        champDebut.setPreferredSize(new Dimension(100, 32));
        champFin.setPreferredSize(new Dimension(100, 32));
        champRecherche.setPreferredSize(new Dimension(190, 32));
        champRecherche.setToolTipText("Filtrer par titre ou description");

        barre.add(new JLabel("Période :"));
        barre.add(filtrePeriode);
        barre.add(new JLabel("Du :"));
        barre.add(champDebut);
        barre.add(new JLabel("Au :"));
        barre.add(champFin);
        barre.add(boutonFiltrer);
        barre.add(new JLabel("Recherche :"));
        barre.add(champRecherche);
        return barre;
    }

    private CardPanel creerCarteTableau() {
        CardPanel carte = new CardPanel(new BorderLayout(0, 8));
        carte.setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel titre = new JLabel("Historique des charges");
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.PRIMARY);
        carte.add(titre, BorderLayout.NORTH);

        TableStyler.applyTo(table);
        table.setRowHeight(32);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        scroll.getViewport().setBackground(UiColors.SURFACE);
        carte.add(scroll, BorderLayout.CENTER);
        return carte;
    }

    private void initialiserDatesMois() {
        LocalDate aujourdHui = LocalDate.now();
        champDebut.setText(FORMAT_DATE.format(aujourdHui.withDayOfMonth(1)));
        champFin.setText(FORMAT_DATE.format(aujourdHui));
        mettreAJourChampDates();
    }

    private void mettreAJourChampDates() {
        boolean personnalise = "Personnalisée".equals(filtrePeriode.getSelectedItem());
        champDebut.setEnabled(personnalise && !chargementEnCours);
        champFin.setEnabled(personnalise && !chargementEnCours);
    }

    private void configurerEvenements() {
        boutonActualiser.addActionListener(e -> chargerCharges());
        boutonNouvelle.addActionListener(e -> ouvrirDialogueNouvelleCharge());
        boutonFiltrer.addActionListener(e -> chargerCharges());
        filtrePeriode.addActionListener(e -> {
            mettreAJourChampDates();
            if (!"Personnalisée".equals(filtrePeriode.getSelectedItem())) {
                chargerCharges();
            }
        });
        champRecherche.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { appliquerFiltreTexte(); }
            @Override public void removeUpdate(DocumentEvent e) { appliquerFiltreTexte(); }
            @Override public void changedUpdate(DocumentEvent e) { appliquerFiltreTexte(); }
        });
    }

    public void chargerCharges() {
        String mode = (String) filtrePeriode.getSelectedItem();
        if ("Personnalisée".equals(mode)) {
            LocalDate debut = parserDate(champDebut.getText());
            LocalDate fin = parserDate(champFin.getText());
            if (debut == null || fin == null) {
                setEtat(EtatEcran.SAISIE_INVALIDE, "Saisissez des dates valides au format jj/mm/aaaa.");
                return;
            }
            if (fin.isBefore(debut)) {
                setEtat(EtatEcran.SAISIE_INVALIDE, "La date de fin doit être postérieure ou égale à la date de début.");
                return;
            }
            chargerChargesAsync(() -> controller.listerChargesParPeriode(debut, fin));
        } else if ("Ce mois".equals(mode)) {
            LocalDate aujourdHui = LocalDate.now();
            LocalDate debutMois = aujourdHui.withDayOfMonth(1);
            chargerChargesAsync(() -> controller.listerChargesParPeriode(debutMois, aujourdHui));
        } else {
            chargerChargesAsync(controller::listerToutesCharges);
        }
    }

    private void chargerChargesAsync(TacheAsync<List<ChargeDTO>> tache) {
        setEtat(EtatEcran.CHARGEMENT, "Chargement des charges...");
        executerAsync(
                tache,
                charges -> {
                    this.chargesChargees = charges == null ? List.of() : charges;
                    appliquerFiltreTexte();
                    if (this.chargesChargees.isEmpty()) {
                        setEtat(EtatEcran.VIDE, "Aucune charge enregistrée pour cette période.");
                    } else {
                        setEtat(EtatEcran.SUCCES, this.chargesChargees.size() + " charge(s) chargée(s).");
                    }
                },
                null);
    }

    private void appliquerFiltreTexte() {
        String recherche = champRecherche.getText() == null
                ? "" : champRecherche.getText().trim().toLowerCase(Locale.ROOT);
        List<ChargeDTO> filtrees = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (ChargeDTO c : chargesChargees) {
            if (!recherche.isEmpty()) {
                String titre = c.titre() == null ? "" : c.titre().toLowerCase(Locale.ROOT);
                String desc = c.description() == null ? "" : c.description().toLowerCase(Locale.ROOT);
                if (!titre.contains(recherche) && !desc.contains(recherche)) {
                    continue;
                }
            }
            filtrees.add(c);
            if (c.montant() != null) {
                total = total.add(c.montant());
            }
        }
        modeleTable.setCharges(filtrees);
        kpiNombre.setText(String.valueOf(filtrees.size()));
        kpiTotal.setText(formaterMontant(total));
    }

    private void ouvrirDialogueNouvelleCharge() {
        Window parent = SwingUtilities.getWindowAncestor(this);
        JDialog dialogue = new JDialog(parent, "Nouvelle charge du cabinet",
                JDialog.ModalityType.APPLICATION_MODAL);
        dialogue.setLayout(new BorderLayout(0, 12));
        dialogue.getContentPane().setBackground(UiColors.BACKGROUND);

        JPanel corps = new JPanel();
        corps.setOpaque(false);
        corps.setLayout(new BoxLayout(corps, BoxLayout.Y_AXIS));
        corps.setBorder(new EmptyBorder(16, 18, 8, 18));

        JTextField champTitre = new JTextField();
        JTextField champMontant = new JTextField();
        JTextField champDate = new JTextField(FORMAT_DATE.format(LocalDate.now()));
        JTextArea zoneDescription = new JTextArea(3, 24);
        zoneDescription.setLineWrap(true);
        zoneDescription.setWrapStyleWord(true);
        JScrollPane scrollDesc = new JScrollPane(zoneDescription);
        scrollDesc.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));

        corps.add(new FormFieldPanel("Titre de la charge", champTitre, true));
        corps.add(Box.createVerticalStrut(8));
        corps.add(new FormFieldPanel("Montant (DH)", champMontant, true));
        corps.add(Box.createVerticalStrut(8));
        corps.add(new FormFieldPanel("Date (jj/mm/aaaa)", champDate, true));
        corps.add(Box.createVerticalStrut(8));
        corps.add(new FormFieldPanel("Description", scrollDesc, false));

        JLabel erreurDialogue = new JLabel(" ");
        erreurDialogue.setFont(UiTypography.caption());
        erreurDialogue.setForeground(COULEUR_DANGER);
        erreurDialogue.setAlignmentX(LEFT_ALIGNMENT);
        corps.add(Box.createVerticalStrut(6));
        corps.add(erreurDialogue);

        JPanel pied = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        pied.setOpaque(false);
        JButton btnAnnuler = ButtonFactory.create("Annuler", ButtonStyles.OUTLINED);
        JButton btnEnregistrer = ButtonFactory.create("Enregistrer", ButtonStyles.PRIMARY);
        btnAnnuler.addActionListener(e -> dialogue.dispose());
        btnEnregistrer.addActionListener(e -> {
            String titre = champTitre.getText() == null ? "" : champTitre.getText().trim();
            if (titre.isEmpty()) {
                erreurDialogue.setText("Le titre de la charge est obligatoire.");
                return;
            }
            BigDecimal montant = parserMontant(champMontant.getText());
            if (montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
                erreurDialogue.setText("Saisissez un montant strictement positif (ex. 200.00).");
                return;
            }
            LocalDate date = parserDate(champDate.getText());
            if (date == null) {
                erreurDialogue.setText("Saisissez une date valide au format jj/mm/aaaa.");
                return;
            }
            String description = zoneDescription.getText() == null ? "" : zoneDescription.getText().trim();
            LocalDateTime dateCharge = LocalDateTime.of(date, LocalTime.now().withSecond(0).withNano(0));
            dialogue.dispose();
            enregistrerChargeAsync(titre, description.isEmpty() ? null : description, montant, dateCharge);
        });
        pied.add(btnAnnuler);
        pied.add(btnEnregistrer);

        dialogue.add(corps, BorderLayout.CENTER);
        dialogue.add(pied, BorderLayout.SOUTH);
        dialogue.setSize(450, 400);
        dialogue.setLocationRelativeTo(this);
        dialogue.setVisible(true);
    }

    private void enregistrerChargeAsync(String titre, String description, BigDecimal montant, LocalDateTime dateCharge) {
        setEtat(EtatEcran.CHARGEMENT, "Enregistrement de la charge...");
        executerAsync(
                () -> controller.enregistrerCharge(titre, description, montant, dateCharge),
                charge -> {
                    setEtat(EtatEcran.SUCCES,
                            "Charge enregistrée : " + charge.titre() + " (" + formaterMontant(charge.montant()) + ").");
                    chargerCharges();
                },
                null);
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
        boutonNouvelle.setEnabled(!chargementEnCours);
        boutonFiltrer.setEnabled(!chargementEnCours);
        mettreAJourChampDates();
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

    private static BigDecimal parserMontant(String texte) {
        if (texte == null || texte.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(texte.trim().replace(" ", "").replace(",", "."));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static LocalDate parserDate(String texte) {
        if (texte == null || texte.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texte.trim(), FORMAT_DATE);
        } catch (DateTimeParseException ex) {
            return null;
        }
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

    private static final class ChargeTableModel extends AbstractTableModel {
        private static final String[] COLONNES = {"Date", "Titre", "Description", "Montant"};
        private List<ChargeDTO> charges = List.of();

        void setCharges(List<ChargeDTO> charges) {
            this.charges = new ArrayList<>(charges);
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return charges.size(); }
        @Override public int getColumnCount() { return COLONNES.length; }
        @Override public String getColumnName(int col) { return COLONNES[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            ChargeDTO c = charges.get(row);
            return switch (col) {
                case 0 -> c.dateCharge() == null ? "—" : FORMAT_DATE_HEURE.format(c.dateCharge());
                case 1 -> c.titre();
                case 2 -> c.description() == null || c.description().isBlank() ? "—" : c.description();
                case 3 -> formaterMontant(c.montant());
                default -> "";
            };
        }
    }
}
