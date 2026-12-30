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

import javax.swing.AbstractCellEditor;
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
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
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
    private static final Color COULEUR_DANGER = UiColors.DANGER;
    private static final Color COULEUR_SUCCES = new Color(0x086A58);

    private final CaisseController controller;
    private final Consumer<Long> onPaiementValide;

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
        this(controller, null);
    }

    public PaiementPanel(CaisseController controller, Consumer<Long> onPaiementValide) {
        this.controller = Objects.requireNonNull(controller, "controller est obligatoire");
        this.onPaiementValide = onPaiementValide;
        construireInterface();
        configurerEvenements();
        chargerFactures(null);
    }

    private void construireInterface() {
        setLayout(new BorderLayout());
        setBackground(UiColors.BACKGROUND);

        var corps = new ma.dentalsoft.ui.components.ScrollablePagePanel();
        corps.addSection(creerEntete(), 12);
        corps.addSection(creerCartesKpi(), 12);
        corps.addSection(creerBarreFiltres(), 12);
        corps.addSection(creerCarteFactures(), 14);
        corps.addSection(creerCarteHistoriquePaiements(), 0);
        add(ma.dentalsoft.ui.components.ScrollablePagePanel.wrap(corps), BorderLayout.CENTER);

        bandeauEtat.setFont(UiTypography.caption());
        bandeauEtat.setForeground(UiColors.SECONDARY);
        bandeauEtat.setBorder(new EmptyBorder(6, 20, 8, 20));
        add(bandeauEtat, BorderLayout.SOUTH);
    }

    private JPanel creerEntete() {
        return ma.dentalsoft.ui.components.ScrollablePagePanel.creerEntetePage(
                "Paiements",
                "Encaissement des factures validées et historique des règlements",
                boutonActualiser,
                boutonEncaisser);
    }

    private JPanel creerCartesKpi() {
        JPanel grille = new JPanel(new GridLayout(1, 3, 12, 0));
        grille.setOpaque(false);
        grille.add(creerCarteKpi("Factures à encaisser", kpiFacturesValidees, UiColors.PRIMARY));
        grille.add(creerCarteKpi("Total encaissé", kpiTotalEncaisse, COULEUR_SUCCES));
        grille.add(creerCarteKpi("Reste global", kpiResteGlobal, UiColors.WARNING));
        return grille;
    }

    private CardPanel creerCarteKpi(String libelle, JLabel valeur, Color accent) {
        CardPanel carte = new CardPanel(new BorderLayout(0, 4), 12, 10);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accent),
                new EmptyBorder(10, 14, 10, 12)));
        JLabel lbl = new JLabel(libelle);
        lbl.setFont(UiTypography.caption());
        lbl.setForeground(UiColors.SECONDARY);
        valeur.setFont(UiTypography.bold(24));
        valeur.setForeground(accent);
        carte.add(lbl, BorderLayout.NORTH);
        carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }

    private static JLabel creerValeurKpi() {
        JLabel lbl = new JLabel("—");
        lbl.setFont(UiTypography.bold(24));
        return lbl;
    }

    private CardPanel creerBarreFiltres() {
        CardPanel barre = new CardPanel(new ma.dentalsoft.ui.components.WrapLayout(FlowLayout.LEFT, 10, 6), 10, 8);

        JLabel lblRecherche = new JLabel("Recherche :");
        lblRecherche.setFont(UiTypography.label());
        lblRecherche.setForeground(UiColors.SECONDARY);
        champRecherche.setPreferredSize(new Dimension(200, 36));
        champRecherche.setToolTipText("Filtrer par numéro de facture ou identifiant");

        JLabel lblFiltre = new JLabel("Affichage :");
        lblFiltre.setFont(UiTypography.label());
        lblFiltre.setForeground(UiColors.SECONDARY);
        filtreAffichage.setPreferredSize(new Dimension(190, 36));

        barre.add(lblRecherche);
        barre.add(champRecherche);
        barre.add(lblFiltre);
        barre.add(filtreAffichage);
        return barre;
    }

    private CardPanel creerCarteFactures() {
        CardPanel carte = new CardPanel(new BorderLayout(0, 10), 14, 12);

        JLabel titre = new JLabel("Factures");
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.PRIMARY);
        carte.add(titre, BorderLayout.NORTH);

        TableStyler.applyTo(tableFactures);
        tableFactures.setRowHeight(36);
        tableFactures.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        var cm = tableFactures.getColumnModel();
        cm.getColumn(0).setPreferredWidth(150);
        cm.getColumn(1).setPreferredWidth(92);
        cm.getColumn(2).setPreferredWidth(105);
        cm.getColumn(3).setPreferredWidth(105);
        cm.getColumn(4).setPreferredWidth(105);
        cm.getColumn(5).setPreferredWidth(105);
        cm.getColumn(6).setPreferredWidth(155);
        cm.getColumn(5).setCellRenderer(new BadgeCellRenderer());
        cm.getColumn(6).setCellRenderer(new BadgeCellRenderer());
        var colAction = cm.getColumn(7);
        colAction.setPreferredWidth(110);
        colAction.setMinWidth(102);
        colAction.setCellRenderer(new EncaisserCellRenderer());
        colAction.setCellEditor(new EncaisserCellEditor());

        JScrollPane scroll = new JScrollPane(tableFactures);
        scroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        scroll.getViewport().setBackground(UiColors.SURFACE);
        scroll.setPreferredSize(new Dimension(0, 290));
        ma.dentalsoft.ui.components.ScrollablePagePanel.configurerTableResponsive(tableFactures, scroll, 880);
        carte.add(scroll, BorderLayout.CENTER);
        carte.setPreferredSize(new Dimension(0, 345));
        return carte;
    }

    private CardPanel creerCarteHistoriquePaiements() {
        CardPanel carte = new CardPanel(new BorderLayout(0, 12), 16, 14);

        JPanel entete = new JPanel(new BorderLayout(10, 4));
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

        entete.add(gauche, BorderLayout.CENTER);
        entete.add(badges, BorderLayout.EAST);

        JPanel resume = new JPanel(new GridLayout(1, 3, 12, 0));
        resume.setOpaque(false);
        resume.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiColors.BORDER),
                new EmptyBorder(8, 12, 8, 12)));
        resume.add(creerBlocMontant("Total facture", detailTotal, UiColors.TEXT));
        resume.add(creerBlocMontant("Total payé", detailPaye, COULEUR_SUCCES));
        resume.add(creerBlocMontant("Reste à payer", detailReste, UiColors.PRIMARY));

        JPanel blocHaut = new JPanel(new BorderLayout(0, 8));
        blocHaut.setOpaque(false);
        blocHaut.add(entete, BorderLayout.NORTH);
        blocHaut.add(resume, BorderLayout.CENTER);

        JLabel titreHistorique = new JLabel("Historique des paiements de la facture");
        titreHistorique.setFont(UiTypography.bold(12));
        titreHistorique.setForeground(UiColors.TEXT);
        blocHaut.add(titreHistorique, BorderLayout.SOUTH);

        carte.add(blocHaut, BorderLayout.NORTH);

        TableStyler.applyTo(tablePaiements);
        tablePaiements.setRowHeight(32);
        tablePaiements.getColumnModel().getColumn(2).setCellRenderer(new ModeBadgeRenderer());

        JScrollPane scroll = new JScrollPane(tablePaiements);
        scroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        scroll.getViewport().setBackground(UiColors.SURFACE);
        scroll.setPreferredSize(new Dimension(0, 165));
        ma.dentalsoft.ui.components.ScrollablePagePanel.configurerTableResponsive(tablePaiements, scroll, 560);
        carte.add(scroll, BorderLayout.CENTER);

        JPanel bas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bas.setOpaque(false);
        bas.add(boutonRecu);
        carte.add(bas, BorderLayout.SOUTH);
        carte.setPreferredSize(new Dimension(0, 355));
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

    /**
     * Charge les factures, sélectionne la facture impayée du dossier concerné
     * et ouvre directement le formulaire d'encaissement (depuis la File d'attente).
     */
    public void ouvrirEncaissementPourDossier(Long dossierId, String patientNom) {
        champRecherche.setText("");
        filtreAffichage.setSelectedItem("Encaissables (VALIDEE)");
        setEtat(EtatEcran.CHARGEMENT, "Recherche de la facture à encaisser…");
        executerAsync(
                () -> {
                    List<FactureDTO> factures = controller.listerFactures();
                    Long sfId = null;
                    if (dossierId != null && dossierId > 0) {
                        try {
                            var sfs = ma.dentalsoft.config.ApplicationContext.getInstance()
                                    .getBean(ma.dentalsoft.service.api.SituationFinanciereService.class);
                            if (sfs != null) {
                                var sf = sfs.obtenirParDossier(dossierId);
                                if (sf != null) {
                                    sfId = sf.id();
                                }
                            }
                        } catch (Exception ex) {
                            java.util.logging.Logger.getLogger(PaiementPanel.class.getName())
                                    .log(java.util.logging.Level.FINE, "Situation financière indisponible pour ce dossier", ex);
                        }
                    }
                    FactureDTO cible = null;
                    if (sfId != null) {
                        final Long targetSfId = sfId;
                        cible = factures.stream()
                                .filter(f -> targetSfId.equals(f.situationFinanciereId()) && estEncaissable(f))
                                .findFirst()
                                .orElse(null);
                    }
                    return new Object[]{factures, cible};
                },
                res -> {
                    @SuppressWarnings("unchecked")
                    List<FactureDTO> factures = (List<FactureDTO>) res[0];
                    FactureDTO cible = (FactureDTO) res[1];
                    this.toutesFactures = factures == null ? List.of() : factures;
                    mettreAJourKpis();
                    appliquerFiltres();
                    if (cible != null) {
                        selectionnerParId(cible.id());
                        setEtat(EtatEcran.SUCCES, "Facture " + cible.numero() + " prête à encaisser.");
                        ouvrirDialogueEncaissement(cible);
                    } else {
                        String nom = (patientNom == null || patientNom.isBlank()) ? "ce patient" : patientNom;
                        setEtat(EtatEcran.VIDE, "Aucune facture impayée trouvée pour " + nom + ".");
                        JOptionPane.showMessageDialog(this,
                                "Aucune facture impayée n'a été trouvée pour " + nom + ".",
                                "Encaissement", JOptionPane.INFORMATION_MESSAGE);
                    }
                },
                () -> setEtat(EtatEcran.ERREUR, "Impossible de charger la facture à encaisser."));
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
        ouvrirDialogueEncaissement(factureSelectionnee);
    }

    private void ouvrirDialogueEncaissement(FactureDTO cible) {
        if (!estEncaissable(cible)) {
            return;
        }
        EncaissementDialog.ouvrir(this, cible, controller, paiement -> {
            setEtat(EtatEcran.SUCCES,
                    "Paiement enregistré : " + formaterMontant(paiement.montant())
                            + " (" + paiement.mode() + ").");
            chargerFactures(cible.id());
            if (onPaiementValide != null) {
                onPaiementValide.accept(cible.id());
            }
        });
    }

    private boolean estEncaissable(FactureDTO f) {
        return f != null
                && "VALIDEE".equals(f.statut())
                && f.reste() != null
                && f.reste().compareTo(BigDecimal.ZERO) > 0;
    }

    private void imprimerRecuSelectionne() {
        int row = tablePaiements.getSelectedRow();
        if (factureSelectionnee == null || row < 0 || row >= modelePaiements.getRowCount()) {
            return;
        }
        PaiementDTO paiement = modelePaiements.getPaiement(row);
        FactureDTO facture = factureSelectionnee;
        var cabinet = ma.dentalsoft.ui.components.DocumentPrinter.chargerCabinetCourant();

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
                int width = (int) Math.max(460, pageFormat.getImageableWidth());
                int x = 16;
                int w = width - 32;

                int y = ma.dentalsoft.ui.components.DocumentPrinter.dessinerEntete(
                        g2, pageFormat, cabinet, "REÇU DE PAIEMENT", "Facture " + facture.numero());

                // Encadré montant encaissé mis en avant
                g2.setColor(ma.dentalsoft.ui.components.DocumentPrinter.TEAL_SOFT);
                g2.fill(new java.awt.geom.RoundRectangle2D.Float(x, y, w, 52, 10, 10));
                g2.setColor(ma.dentalsoft.ui.components.DocumentPrinter.TEAL);
                g2.setStroke(new java.awt.BasicStroke(1.0f));
                g2.draw(new java.awt.geom.RoundRectangle2D.Float(x, y, w, 52, 10, 10));
                g2.setFont(new Font("SansSerif", Font.BOLD, 10));
                g2.setColor(new Color(0x0F766E));
                g2.drawString("MONTANT ENCAISSÉ", x + 16, y + 21);
                g2.setFont(new Font("SansSerif", Font.BOLD, 20));
                g2.setColor(ma.dentalsoft.ui.components.DocumentPrinter.NAVY);
                ma.dentalsoft.ui.components.DocumentPrinter.drawRight(
                        g2, formaterMontant(paiement.montant()), x + w - 16, y + 34);
                g2.setFont(new Font("SansSerif", Font.PLAIN, 9));
                g2.setColor(ma.dentalsoft.ui.components.DocumentPrinter.MUTED);
                g2.drawString("Mode de règlement : " + paiement.mode(), x + 16, y + 38);
                y += 68;

                // Détails du paiement
                y = ma.dentalsoft.ui.components.DocumentPrinter.dessinerCarteInfos(g2, x, y, w, new String[][]{
                        {"Facture N° :", facture.numero()},
                        {"Date du paiement :", formaterDate(paiement.datePaiement())},
                        {"Référence :", paiement.reference()},
                        {"Mode de règlement :", paiement.mode()}
                });

                // Récapitulatif de la facture
                y = ma.dentalsoft.ui.components.DocumentPrinter.dessinerCarteInfos(g2, x, y, w, new String[][]{
                        {"Total facture :", formaterMontant(facture.total())},
                        {"Cumul payé :", formaterMontant(facture.totalPaye())},
                        {"Reste à payer :", formaterMontant(facture.reste())}
                });

                // Zone signature
                g2.setFont(new Font("SansSerif", Font.PLAIN, 9));
                g2.setColor(ma.dentalsoft.ui.components.DocumentPrinter.MUTED);
                g2.drawString("Merci pour votre confiance.", x + 4, y + 18);
                ma.dentalsoft.ui.components.DocumentPrinter.drawRight(g2, "Cachet & signature du cabinet", x + w - 4, y + 18);
                g2.setColor(ma.dentalsoft.ui.components.DocumentPrinter.BORDER);
                g2.drawLine(x + w - 170, y + 60, x + w - 4, y + 60);

                ma.dentalsoft.ui.components.DocumentPrinter.dessinerPiedDePage(g2, pageFormat, cabinet);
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

    private final class FactureEncaissementTableModel extends AbstractTableModel {
        private static final String[] COLONNES = {
                "N° Facture", "Date", "Total", "Payé", "Reste", "Statut", "Règlement", "Action"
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
        public boolean isCellEditable(int row, int col) {
            return col == 7 && row >= 0 && row < factures.size() && estEncaissable(factures.get(row));
        }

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
                case 7 -> estEncaissable(f) ? "Encaisser" : "—";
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
            conteneur.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            conteneur.add(badge);
            return conteneur;
        }
    }

    private final class EncaisserCellRenderer implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            var conteneur = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 4));
            conteneur.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
            FactureDTO f = modeleFactures.getFacture(row);
            if (estEncaissable(f)) {
                JButton btn = ButtonFactory.create("Encaisser", ButtonStyles.PRIMARY);
                btn.setFont(UiTypography.bold(11));
                btn.setMargin(new java.awt.Insets(2, 8, 2, 8));
                conteneur.add(btn);
            } else {
                JLabel lbl = new JLabel("—");
                lbl.setForeground(table.getForeground());
                conteneur.add(lbl);
            }
            return conteneur;
        }
    }

    private final class EncaisserCellEditor extends AbstractCellEditor implements TableCellEditor {
        private FactureDTO cible;

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            this.cible = modeleFactures.getFacture(row);
            var conteneur = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 4));
            conteneur.setBackground(table.getSelectionBackground());
            JButton btn = ButtonFactory.create("Encaisser", ButtonStyles.PRIMARY);
            btn.setFont(UiTypography.bold(11));
            btn.setMargin(new java.awt.Insets(2, 8, 2, 8));
            btn.addActionListener(e -> {
                FactureDTO facture = cible;
                fireEditingStopped();
                ouvrirDialogueEncaissement(facture);
            });
            conteneur.add(btn);
            return conteneur;
        }

        @Override
        public Object getCellEditorValue() {
            return "Encaisser";
        }
    }
}
