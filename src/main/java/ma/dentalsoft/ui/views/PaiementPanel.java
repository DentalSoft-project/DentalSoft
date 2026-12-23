package ma.dentalsoft.ui.views;

import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.PaiementDTO;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.badges.BadgeStyle;
import ma.dentalsoft.ui.components.badges.BadgeStyles;
import ma.dentalsoft.ui.components.badges.StatusBadge;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.forms.FormFieldPanel;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.CaisseController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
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
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Écran Swing M6 : encaissement des factures validées, historique des paiements
 * par facture et impression de reçu (RG-10, BF-30, BF-31).
 */
public class PaiementPanel extends JPanel {

    private static final DateTimeFormatter FORMAT_DATE_HEURE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String[] MODES_PAIEMENT = {"ESPECES", "CARTE", "CHEQUE", "VIREMENT"};
    private static final Color COULEUR_DANGER = new Color(0xA52331);
    private static final Color COULEUR_SUCCES = new Color(0x086A58);

    private final CaisseController controller;

    private final JButton boutonActualiser = ButtonFactory.create("Actualiser", ButtonStyles.OUTLINED);
    private final JButton boutonEncaisser = ButtonFactory.create("+ Encaisser un paiement", ButtonStyles.PRIMARY);
    private final JButton boutonRecu = ButtonFactory.create("Imprimer reçu", ButtonStyles.SECONDARY);

    private final JLabel kpiFacturesValidees = creerValeurKpi();
    private final JLabel kpiTotalEncaisse = creerValeurKpi();
    private final JLabel kpiResteGlobal = creerValeurKpi();

    private final JTextField champRecherche = new JTextField(20);
    private final JComboBox<String> filtreAffichage = new JComboBox<>(new String[]{
            "Encaissables (VALIDEE)", "Toutes les factures",
            "NON_PAYEE", "PARTIELLEMENT_PAYEE", "PAYEE"
    });

    private final FactureEncaissementTableModel modeleFactures = new FactureEncaissementTableModel();
    private final JTable tableFactures = new JTable(modeleFactures);
    private final PaiementTableModel modelePaiements = new PaiementTableModel();
    private final JTable tablePaiements = new JTable(modelePaiements);

    private final JLabel detailTitre = new JLabel("Sélectionnez une facture");
    private final JLabel detailMeta = new JLabel(" ");
    private final StatusBadge badgeStatut = new StatusBadge("—", BadgeStyles.NEUTRAL);
    private final StatusBadge badgeReglement = new StatusBadge("—", BadgeStyles.NEUTRAL);
    private final JLabel detailTotal = new JLabel("0,00 DH", SwingConstants.RIGHT);
    private final JLabel detailPaye = new JLabel("0,00 DH", SwingConstants.RIGHT);
    private final JLabel detailReste = new JLabel("0,00 DH", SwingConstants.RIGHT);
    private final JLabel bandeauEtat = new JLabel(" ");

    private List<FactureDTO> toutesFactures = List.of();
    private FactureDTO factureSelectionnee;
    private List<PaiementDTO> paiementsFacture = List.of();
    private boolean chargementEnCours;

    public PaiementPanel(CaisseController controller) {
        this.controller = Objects.requireNonNull(controller, "controller est obligatoire");
        construireInterface();
        configurerEvenements();
        chargerFactures(null);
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

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                creerCarteFactures(), creerCarteHistoriquePaiements());
        split.setResizeWeight(0.54);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setOpaque(false);
        split.setContinuousLayout(true);
        add(split, BorderLayout.CENTER);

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

        JLabel titre = new JLabel("Paiements et historique des encaissements");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sousTitre = new JLabel("Encaissement des factures validées, suivi du reste à payer et reçus");
        sousTitre.setFont(UiTypography.caption());
        sousTitre.setForeground(UiColors.SECONDARY);

        titres.add(titre);
        titres.add(Box.createVerticalStrut(2));
        titres.add(sousTitre);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(boutonActualiser);
        actions.add(boutonEncaisser);

        entete.add(titres, BorderLayout.WEST);
        entete.add(actions, BorderLayout.EAST);
        return entete;
    }

    private JPanel creerCartesKpi() {
        JPanel grille = new JPanel(new GridLayout(1, 3, 12, 0));
        grille.setOpaque(false);
        grille.add(creerCarteKpi("Factures validées à encaisser", kpiFacturesValidees, UiColors.PRIMARY));
        grille.add(creerCarteKpi("Total encaissé", kpiTotalEncaisse, COULEUR_SUCCES));
        grille.add(creerCarteKpi("Reste à encaisser", kpiResteGlobal, UiColors.WARNING));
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

        JLabel lblRecherche = new JLabel("Recherche :");
        lblRecherche.setFont(UiTypography.body());
        lblRecherche.setForeground(UiColors.TEXT);
        champRecherche.setPreferredSize(new Dimension(220, 32));
        champRecherche.setToolTipText("Filtrer par numéro de facture ou identifiant");

        JLabel lblFiltre = new JLabel("Affichage :");
        lblFiltre.setFont(UiTypography.body());
        lblFiltre.setForeground(UiColors.TEXT);
        filtreAffichage.setPreferredSize(new Dimension(190, 32));

        barre.add(lblRecherche);
        barre.add(champRecherche);
        barre.add(lblFiltre);
        barre.add(filtreAffichage);
        return barre;
    }

    private CardPanel creerCarteFactures() {
        CardPanel carte = new CardPanel(new BorderLayout(0, 8));
        carte.setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel titre = new JLabel("Factures");
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.PRIMARY);
        carte.add(titre, BorderLayout.NORTH);

        TableStyler.applyTo(tableFactures);
        tableFactures.setRowHeight(34);
        tableFactures.getColumnModel().getColumn(5).setCellRenderer(new BadgeCellRenderer());
        tableFactures.getColumnModel().getColumn(6).setCellRenderer(new BadgeCellRenderer());

        JScrollPane scroll = new JScrollPane(tableFactures);
        scroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        scroll.getViewport().setBackground(UiColors.SURFACE);
        carte.add(scroll, BorderLayout.CENTER);
        return carte;
    }

    private CardPanel creerCarteHistoriquePaiements() {
        CardPanel carte = new CardPanel(new BorderLayout(0, 10));
        carte.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel entete = new JPanel(new BorderLayout(8, 4));
        entete.setOpaque(false);

        JPanel gauche = new JPanel();
        gauche.setOpaque(false);
        gauche.setLayout(new BoxLayout(gauche, BoxLayout.Y_AXIS));
        detailTitre.setFont(UiTypography.sectionTitle());
        detailTitre.setForeground(UiColors.PRIMARY);
        detailMeta.setFont(UiTypography.caption());
        detailMeta.setForeground(UiColors.SECONDARY);
        gauche.add(detailTitre);
        gauche.add(Box.createVerticalStrut(2));
        gauche.add(detailMeta);

        JPanel badges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        badges.setOpaque(false);
        badges.add(badgeStatut);
        badges.add(badgeReglement);

        entete.add(gauche, BorderLayout.WEST);
        entete.add(badges, BorderLayout.EAST);

        JPanel resume = new JPanel(new GridLayout(1, 3, 8, 0));
        resume.setOpaque(false);
        resume.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiColors.BORDER),
                new EmptyBorder(8, 10, 8, 10)));
        resume.add(creerBlocMontant("Total facture", detailTotal, UiColors.TEXT));
        resume.add(creerBlocMontant("Total payé", detailPaye, COULEUR_SUCCES));
        resume.add(creerBlocMontant("Reste à payer", detailReste, UiColors.PRIMARY));

        JPanel blocHaut = new JPanel();
        blocHaut.setOpaque(false);
        blocHaut.setLayout(new BoxLayout(blocHaut, BoxLayout.Y_AXIS));
        blocHaut.add(entete);
        blocHaut.add(Box.createVerticalStrut(8));
        blocHaut.add(resume);
        blocHaut.add(Box.createVerticalStrut(8));

        JLabel titreHistorique = new JLabel("Historique des paiements de la facture");
        titreHistorique.setFont(UiTypography.bold(13));
        titreHistorique.setForeground(UiColors.TEXT);
        titreHistorique.setAlignmentX(LEFT_ALIGNMENT);
        blocHaut.add(titreHistorique);

        carte.add(blocHaut, BorderLayout.NORTH);

        TableStyler.applyTo(tablePaiements);
        tablePaiements.setRowHeight(30);
        tablePaiements.getColumnModel().getColumn(2).setCellRenderer(new ModeBadgeRenderer());

        JScrollPane scroll = new JScrollPane(tablePaiements);
        scroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        scroll.getViewport().setBackground(UiColors.SURFACE);
        carte.add(scroll, BorderLayout.CENTER);

        JPanel bas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bas.setOpaque(false);
        bas.add(boutonRecu);
        carte.add(bas, BorderLayout.SOUTH);
        return carte;
    }

    private JPanel creerBlocMontant(String libelle, JLabel valeur, Color couleur) {
        JPanel bloc = new JPanel(new BorderLayout(0, 2));
        bloc.setOpaque(false);
        JLabel lbl = new JLabel(libelle);
        lbl.setFont(UiTypography.caption());
        lbl.setForeground(UiColors.SECONDARY);
        valeur.setFont(UiTypography.bold(14));
        valeur.setForeground(couleur);
        bloc.add(lbl, BorderLayout.NORTH);
        bloc.add(valeur, BorderLayout.CENTER);
        return bloc;
    }

    private void configurerEvenements() {
        boutonActualiser.addActionListener(e -> chargerFactures(
                factureSelectionnee == null ? null : factureSelectionnee.id()));
        boutonEncaisser.addActionListener(e -> ouvrirDialogueEncaissement());
        boutonRecu.addActionListener(e -> imprimerRecuSelectionne());

        filtreAffichage.addActionListener(e -> appliquerFiltres());
        champRecherche.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { appliquerFiltres(); }
            @Override public void removeUpdate(DocumentEvent e) { appliquerFiltres(); }
            @Override public void changedUpdate(DocumentEvent e) { appliquerFiltres(); }
        });

        tableFactures.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = tableFactures.getSelectedRow();
                if (row >= 0 && row < modeleFactures.getRowCount()) {
                    selectionnerFacture(modeleFactures.getFacture(row));
                } else {
                    viderDetail();
                }
            }
        });

        tablePaiements.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mettreAJourActions();
            }
        });
    }

    public void chargerFactures(Long selectionId) {
        setEtat(EtatEcran.CHARGEMENT, "Chargement des factures et paiements...");
        executerAsync(
                controller::listerFactures,
                factures -> {
                    this.toutesFactures = factures == null ? List.of() : factures;
                    mettreAJourKpis();
                    appliquerFiltres();
                    if (selectionId != null) {
                        selectionnerParId(selectionId);
                    } else if (modeleFactures.getRowCount() > 0) {
                        tableFactures.setRowSelectionInterval(0, 0);
                    } else {
                        viderDetail();
                    }
                    if (this.toutesFactures.isEmpty()) {
                        setEtat(EtatEcran.VIDE, "Aucune facture enregistrée.");
                    } else {
                        setEtat(EtatEcran.SUCCES, this.toutesFactures.size() + " facture(s) chargée(s).");
                    }
                },
                () -> setEtat(EtatEcran.ERREUR, "Impossible de charger les factures."));
    }

    private void mettreAJourKpis() {
        long validees = 0;
        BigDecimal totalEncaisse = BigDecimal.ZERO;
        BigDecimal totalReste = BigDecimal.ZERO;
        for (FactureDTO f : toutesFactures) {
            if ("VALIDEE".equals(f.statut())) {
                if (f.reste() != null && f.reste().compareTo(BigDecimal.ZERO) > 0) {
                    validees++;
                    totalReste = totalReste.add(f.reste());
                }
            }
            if (f.totalPaye() != null) {
                totalEncaisse = totalEncaisse.add(f.totalPaye());
            }
        }
        kpiFacturesValidees.setText(String.valueOf(validees));
        kpiTotalEncaisse.setText(formaterMontant(totalEncaisse));
        kpiResteGlobal.setText(formaterMontant(totalReste));
    }

    private void appliquerFiltres() {
        String recherche = champRecherche.getText() == null
                ? "" : champRecherche.getText().trim().toLowerCase(Locale.ROOT);
        String filtre = (String) filtreAffichage.getSelectedItem();

        List<FactureDTO> filtrees = new ArrayList<>();
        for (FactureDTO f : toutesFactures) {
            if ("Encaissables (VALIDEE)".equals(filtre)) {
                if (!"VALIDEE".equals(f.statut())) {
                    continue;
                }
            } else if (!"Toutes les factures".equals(filtre) && filtre != null) {
                if (!filtre.equals(f.statutReglement())) {
                    continue;
                }
            }
            if (!recherche.isEmpty()) {
                String numero = f.numero() == null ? "" : f.numero().toLowerCase(Locale.ROOT);
                String consult = f.consultationId() == null ? "" : String.valueOf(f.consultationId());
                if (!numero.contains(recherche) && !consult.contains(recherche)) {
                    continue;
                }
            }
            filtrees.add(f);
        }
        modeleFactures.setFactures(filtrees);
    }

    private void selectionnerParId(Long factureId) {
        for (int i = 0; i < modeleFactures.getRowCount(); i++) {
            if (Objects.equals(modeleFactures.getFacture(i).id(), factureId)) {
                tableFactures.setRowSelectionInterval(i, i);
                return;
            }
        }
        viderDetail();
    }

    private void selectionnerFacture(FactureDTO facture) {
        this.factureSelectionnee = facture;
        detailTitre.setText("Facture " + facture.numero());
        detailMeta.setText("Consultation #" + facture.consultationId()
                + "  •  Date : " + formaterDate(facture.dateFacture()));
        badgeStatut.setText(facture.statut());
        badgeStatut.setBadgeStyle(stylePourStatut(facture.statut()));
        badgeReglement.setText(facture.statutReglement());
        badgeReglement.setBadgeStyle(stylePourStatut(facture.statutReglement()));
        detailTotal.setText(formaterMontant(facture.total()));
        detailPaye.setText(formaterMontant(facture.totalPaye()));
        detailReste.setText(formaterMontant(facture.reste()));
        mettreAJourActions();

        executerAsync(
                () -> controller.listerPaiementsFacture(facture.id()),
                paiements -> {
                    this.paiementsFacture = paiements == null ? List.of() : paiements;
                    modelePaiements.setPaiements(this.paiementsFacture);
                    mettreAJourActions();
                },
                () -> {
                    this.paiementsFacture = List.of();
                    modelePaiements.setPaiements(List.of());
                    mettreAJourActions();
                });
    }

    private void viderDetail() {
        this.factureSelectionnee = null;
        this.paiementsFacture = List.of();
        detailTitre.setText("Sélectionnez une facture");
        detailMeta.setText(" ");
        badgeStatut.setText("—");
        badgeStatut.setBadgeStyle(BadgeStyles.NEUTRAL);
        badgeReglement.setText("—");
        badgeReglement.setBadgeStyle(BadgeStyles.NEUTRAL);
        detailTotal.setText("0,00 DH");
        detailPaye.setText("0,00 DH");
        detailReste.setText("0,00 DH");
        modelePaiements.setPaiements(List.of());
        mettreAJourActions();
    }

    private void ouvrirDialogueEncaissement() {
        if (factureSelectionnee == null) {
            return;
        }
        FactureDTO cible = factureSelectionnee;
        Window parent = SwingUtilities.getWindowAncestor(this);
        JDialog dialogue = new JDialog(parent, "Encaisser un paiement — " + cible.numero(),
                JDialog.ModalityType.APPLICATION_MODAL);
        dialogue.setLayout(new BorderLayout(0, 12));
        dialogue.getContentPane().setBackground(UiColors.BACKGROUND);

        JPanel corps = new JPanel();
        corps.setOpaque(false);
        corps.setLayout(new BoxLayout(corps, BoxLayout.Y_AXIS));
        corps.setBorder(new EmptyBorder(16, 18, 8, 18));

        JLabel info = new JLabel("Reste à payer : " + formaterMontant(cible.reste()));
        info.setFont(UiTypography.bold(14));
        info.setForeground(UiColors.PRIMARY);
        info.setAlignmentX(LEFT_ALIGNMENT);
        corps.add(info);
        corps.add(Box.createVerticalStrut(10));

        JTextField champMontant = new JTextField(
                cible.reste() == null ? "" : cible.reste().setScale(2, RoundingMode.HALF_UP).toPlainString());
        JComboBox<String> comboMode = new JComboBox<>(MODES_PAIEMENT);
        JTextField champReference = new JTextField(UUID.randomUUID().toString());
        champReference.setToolTipText("Référence unique anti-double encaissement (RG-10)");

        corps.add(new FormFieldPanel("Montant à encaisser (DH)", champMontant, true));
        corps.add(Box.createVerticalStrut(8));
        corps.add(new FormFieldPanel("Mode de paiement", comboMode, true));
        corps.add(Box.createVerticalStrut(8));
        corps.add(new FormFieldPanel("Référence unique (UUID)", champReference, true));

        JLabel erreurDialogue = new JLabel(" ");
        erreurDialogue.setFont(UiTypography.caption());
        erreurDialogue.setForeground(COULEUR_DANGER);
        erreurDialogue.setAlignmentX(LEFT_ALIGNMENT);
        corps.add(Box.createVerticalStrut(6));
        corps.add(erreurDialogue);

        JPanel pied = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        pied.setOpaque(false);
        JButton btnAnnuler = ButtonFactory.create("Annuler", ButtonStyles.OUTLINED);
        JButton btnConfirmer = ButtonFactory.create("Enregistrer le paiement", ButtonStyles.PRIMARY);
        btnAnnuler.addActionListener(e -> dialogue.dispose());
        btnConfirmer.addActionListener(e -> {
            BigDecimal montant = parserMontant(champMontant.getText());
            if (montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
                erreurDialogue.setText("Veuillez saisir un montant strictement positif (ex. 300.00).");
                return;
            }
            if (cible.reste() != null && montant.compareTo(cible.reste()) > 0) {
                erreurDialogue.setText("Le montant dépasse le reste à payer (" + formaterMontant(cible.reste()) + ").");
                return;
            }
            String reference = champReference.getText() == null ? "" : champReference.getText().trim();
            if (reference.isEmpty()) {
                erreurDialogue.setText("La référence unique de paiement est obligatoire.");
                return;
            }
            String mode = (String) comboMode.getSelectedItem();
            dialogue.dispose();
            enregistrerPaiementAsync(cible.id(), montant, mode, reference);
        });
        pied.add(btnAnnuler);
        pied.add(btnConfirmer);

        dialogue.add(corps, BorderLayout.CENTER);
        dialogue.add(pied, BorderLayout.SOUTH);
        dialogue.setSize(440, 340);
        dialogue.setLocationRelativeTo(this);
        dialogue.setVisible(true);
    }

    private void enregistrerPaiementAsync(Long factureId, BigDecimal montant, String mode, String reference) {
        setEtat(EtatEcran.CHARGEMENT, "Enregistrement du paiement en cours...");
        executerAsync(
                () -> controller.encaisser(factureId, montant, mode, reference),
                paiement -> {
                    setEtat(EtatEcran.SUCCES,
                            "Paiement enregistré : " + formaterMontant(paiement.montant())
                                    + " (" + paiement.mode() + ").");
                    chargerFactures(factureId);
                },
                () -> setEtat(EtatEcran.ERREUR, "Échec de l'enregistrement du paiement."));
    }

    private void imprimerRecuSelectionne() {
        int row = tablePaiements.getSelectedRow();
        if (factureSelectionnee == null || row < 0 || row >= modelePaiements.getRowCount()) {
            return;
        }
        PaiementDTO paiement = modelePaiements.getPaiement(row);
        FactureDTO facture = factureSelectionnee;

        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Reçu paiement " + paiement.reference());
        job.setPrintable(new Printable() {
            @Override
            public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
                if (pageIndex > 0) {
                    return NO_SUCH_PAGE;
                }
                Graphics2D g2 = (Graphics2D) graphics;
                g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());
                int y = 24;
                g2.setFont(new Font("SansSerif", Font.BOLD, 16));
                g2.drawString("CABINET DENTAIRE YOU SMILE", 20, y);
                y += 22;
                g2.setFont(new Font("SansSerif", Font.BOLD, 13));
                g2.drawString("REÇU DE PAIEMENT", 20, y);
                y += 24;
                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                g2.drawString("Facture N° : " + facture.numero(), 20, y);
                y += 18;
                g2.drawString("Date du paiement : " + formaterDate(paiement.datePaiement()), 20, y);
                y += 18;
                g2.drawString("Référence : " + paiement.reference(), 20, y);
                y += 18;
                g2.drawString("Mode de règlement : " + paiement.mode(), 20, y);
                y += 22;
                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                g2.drawString("Montant encaissé : " + formaterMontant(paiement.montant()), 20, y);
                y += 22;
                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                g2.drawString("Total facture : " + formaterMontant(facture.total()), 20, y);
                y += 16;
                g2.drawString("Cumul payé : " + formaterMontant(facture.totalPaye()), 20, y);
                y += 16;
                g2.drawString("Reste à payer : " + formaterMontant(facture.reste()), 20, y);
                return PAGE_EXISTS;
            }
        });
        if (job.printDialog()) {
            try {
                job.print();
                setEtat(EtatEcran.SUCCES, "Reçu envoyé à l'impression.");
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this,
                        "Erreur lors de l'impression du reçu : " + ex.getMessage(),
                        "Impression", JOptionPane.ERROR_MESSAGE);
            }
        }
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

    private void setEtat(EtatEcran etat, String texte) {
        chargementEnCours = etat == EtatEcran.CHARGEMENT;
        bandeauEtat.setText(texte == null || texte.isBlank() ? " " : texte);
        bandeauEtat.setForeground(switch (etat) {
            case ERREUR, SAISIE_INVALIDE -> COULEUR_DANGER;
            case SUCCES -> COULEUR_SUCCES;
            default -> UiColors.SECONDARY;
        });
        boutonActualiser.setEnabled(!chargementEnCours);
        mettreAJourActions();
    }

    private void mettreAJourActions() {
        boolean factureEncaissable = !chargementEnCours
                && factureSelectionnee != null
                && "VALIDEE".equals(factureSelectionnee.statut())
                && factureSelectionnee.reste() != null
                && factureSelectionnee.reste().compareTo(BigDecimal.ZERO) > 0;
        boutonEncaisser.setEnabled(factureEncaissable);
        boutonRecu.setEnabled(!chargementEnCours
                && factureSelectionnee != null
                && tablePaiements.getSelectedRow() >= 0);
    }

    private static BigDecimal parserMontant(String texte) {
        if (texte == null || texte.isBlank()) {
            return null;
        }
        try {
            String normalise = texte.trim().replace(" ", "").replace(",", ".");
            return new BigDecimal(normalise);
        } catch (NumberFormatException ex) {
            return null;
        }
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

    private static BadgeStyle stylePourStatut(String statut) {
        if (statut == null) {
            return BadgeStyles.NEUTRAL;
        }
        return switch (statut) {
            case "PAYEE" -> BadgeStyles.SUCCESS;
            case "VALIDEE" -> BadgeStyles.INFO;
            case "BROUILLON", "PARTIELLEMENT_PAYEE" -> BadgeStyles.WARNING;
            case "ANNULEE" -> BadgeStyles.DANGER;
            default -> BadgeStyles.NEUTRAL;
        };
    }

    @FunctionalInterface
    private interface TacheAsync<T> {
        T executer() throws Exception;
    }

    private static final class FactureEncaissementTableModel extends AbstractTableModel {
        private static final String[] COLONNES = {
                "N° Facture", "Date", "Total", "Payé", "Reste", "Statut", "Règlement"
        };
        private List<FactureDTO> factures = List.of();

        void setFactures(List<FactureDTO> factures) {
            this.factures = new ArrayList<>(factures);
            fireTableDataChanged();
        }

        FactureDTO getFacture(int row) {
            return factures.get(row);
        }

        @Override public int getRowCount() { return factures.size(); }
        @Override public int getColumnCount() { return COLONNES.length; }
        @Override public String getColumnName(int col) { return COLONNES[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            FactureDTO f = factures.get(row);
            return switch (col) {
                case 0 -> f.numero();
                case 1 -> f.dateFacture() == null ? "—" : DisplayFormats.formatDate(f.dateFacture().toLocalDate());
                case 2 -> formaterMontant(f.total());
                case 3 -> formaterMontant(f.totalPaye());
                case 4 -> formaterMontant(f.reste());
                case 5 -> f.statut();
                case 6 -> f.statutReglement();
                default -> "";
            };
        }
    }

    private static final class PaiementTableModel extends AbstractTableModel {
        private static final String[] COLONNES = {"Date", "Référence", "Mode", "Montant"};
        private List<PaiementDTO> paiements = List.of();

        void setPaiements(List<PaiementDTO> paiements) {
            this.paiements = new ArrayList<>(paiements);
            fireTableDataChanged();
        }

        PaiementDTO getPaiement(int row) {
            return paiements.get(row);
        }

        @Override public int getRowCount() { return paiements.size(); }
        @Override public int getColumnCount() { return COLONNES.length; }
        @Override public String getColumnName(int col) { return COLONNES[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            PaiementDTO p = paiements.get(row);
            return switch (col) {
                case 0 -> formaterDate(p.datePaiement());
                case 1 -> p.reference();
                case 2 -> p.mode();
                case 3 -> formaterMontant(p.montant());
                default -> "";
            };
        }
    }

    private static final class BadgeCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            String texte = value == null ? "—" : value.toString();
            var badge = new StatusBadge(texte, stylePourStatut(texte));
            var conteneur = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
            conteneur.setBackground(isSelected ? UiColors.SELECTION_BACKGROUND : UiColors.SURFACE);
            conteneur.add(badge);
            return conteneur;
        }
    }

    private static final class ModeBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            String texte = value == null ? "—" : value.toString();
            var badge = new StatusBadge(texte, BadgeStyles.INFO);
            var conteneur = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
            conteneur.setBackground(isSelected ? UiColors.SELECTION_BACKGROUND : UiColors.SURFACE);
            conteneur.add(badge);
            return conteneur;
        }
    }
}
