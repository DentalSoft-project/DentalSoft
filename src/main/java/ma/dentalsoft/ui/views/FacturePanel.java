package ma.dentalsoft.ui.views;

import ma.dentalsoft.dto.ApercuFactureDTO;
import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.LigneFactureDTO;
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
import ma.dentalsoft.ui.controllers.FactureController;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Écran Swing M6 : gestion des factures (liste, création de brouillon, validation,
 * annulation, lignes figées et aperçu/impression A4) selon la charte DentalSoft.
 */
public class FacturePanel extends JPanel {

    private static final DateTimeFormatter FORMAT_DATE_HEURE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Color COULEUR_DANGER = UiColors.DANGER;
    private static final Color COULEUR_SUCCES = new Color(0x086A58);

    private final FactureController controller;
    private final CaisseController caisseController;

    private final JButton boutonActualiser = ButtonFactory.create("Actualiser", ButtonStyles.OUTLINED);
    private final JButton boutonNouvelle = ButtonFactory.create("+ Nouvelle facture", ButtonStyles.PRIMARY);
    private final JButton boutonValider = ButtonFactory.create("Valider", ButtonStyles.SECONDARY);
    private final JButton boutonEncaisser = ButtonFactory.create("Encaisser", ButtonStyles.PRIMARY);
    private final JButton boutonAnnuler = ButtonFactory.create("Annuler", ButtonStyles.OUTLINED);
    private final JButton boutonImprimer = ButtonFactory.create("Imprimer A4", ButtonStyles.SECONDARY);

    private final JLabel kpiTotal = creerValeurKpi();
    private final JLabel kpiBrouillons = creerValeurKpi();
    private final JLabel kpiImpayees = creerValeurKpi();
    private final JLabel kpiReste = creerValeurKpi();

    private final JTextField champRecherche = new JTextField(20);
    private final JComboBox<String> filtreStatut = new JComboBox<>(
            new String[]{"Tous", "BROUILLON", "VALIDEE", "ANNULEE"});
    private final JComboBox<String> filtreReglement = new JComboBox<>(
            new String[]{"Tous", "NON_PAYEE", "PARTIELLEMENT_PAYEE", "PAYEE"});

    private final FactureTableModel modeleFactures = new FactureTableModel();
    private final JTable tableFactures = new JTable(modeleFactures);
    private final LigneTableModel modeleLignes = new LigneTableModel();
    private final JTable tableLignes = new JTable(modeleLignes);

    private final JLabel detailNumero = new JLabel("Sélectionnez une facture");
    private final JLabel detailMeta = new JLabel(" ");
    private final JLabel detailMotif = new JLabel(" ");
    private final StatusBadge badgeStatut = new StatusBadge("—", BadgeStyles.NEUTRAL);
    private final StatusBadge badgeReglement = new StatusBadge("—", BadgeStyles.NEUTRAL);
    private final JLabel detailTotal = new JLabel("0,00 DH", SwingConstants.RIGHT);
    private final JLabel detailPaye = new JLabel("0,00 DH", SwingConstants.RIGHT);
    private final JLabel detailReste = new JLabel("0,00 DH", SwingConstants.RIGHT);
    private final JLabel bandeauEtat = new JLabel(" ");

    private List<FactureDTO> toutesFactures = List.of();
    private FactureDTO factureSelectionnee;
    private List<LigneFactureDTO> lignesSelectionnees = List.of();
    private boolean chargementEnCours;

    public FacturePanel(FactureController controller) {
        this(controller, null);
    }

    public FacturePanel(FactureController controller, CaisseController caisseController) {
        this.controller = Objects.requireNonNull(controller, "controller est obligatoire");
        this.caisseController = caisseController;
        construireInterface();
        configurerEvenements();
        chargerFactures(null);
    }

    public void rafraichir() {
        chargerFactures(factureSelectionnee != null ? factureSelectionnee.id() : null);
    }

    /** Réinitialise les filtres, recharge les factures et sélectionne la facture concernée. */
    public void ouvrirFacture(Long factureId) {
        if (factureId != null) {
            champRecherche.setText("");
            filtreStatut.setSelectedItem("Tous");
            filtreReglement.setSelectedItem("Tous");
        }
        chargerFactures(factureId);
    }

    private void construireInterface() {
        setLayout(new BorderLayout());
        setBackground(UiColors.BACKGROUND);

        var corps = new ma.dentalsoft.ui.components.ScrollablePagePanel();
        corps.addSection(creerEntete(), 12);
        corps.addSection(creerCartesKpi(), 12);
        corps.addSection(creerBarreFiltres(), 12);
        corps.addSection(creerCarteListe(), 14);
        corps.addSection(creerCarteDetail(), 0);
        add(ma.dentalsoft.ui.components.ScrollablePagePanel.wrap(corps), BorderLayout.CENTER);

        bandeauEtat.setFont(UiTypography.caption());
        bandeauEtat.setBorder(new EmptyBorder(6, 20, 8, 20));
        add(bandeauEtat, BorderLayout.SOUTH);

        boutonAnnuler.setForeground(COULEUR_DANGER);
        mettreAJourActionsDetail();
    }

    private JPanel creerEntete() {
        return ma.dentalsoft.ui.components.ScrollablePagePanel.creerEntetePage(
                "Facturation",
                "Suivi des factures, validations, encaissements et impressions A4",
                boutonActualiser,
                boutonNouvelle);
    }

    private JPanel creerCartesKpi() {
        var grille = new JPanel(new GridLayout(1, 4, 12, 0));
        grille.setOpaque(false);
        grille.add(creerCarteKpi("Total factures", kpiTotal, UiColors.PRIMARY));
        grille.add(creerCarteKpi("Brouillons", kpiBrouillons, new Color(0x8C5609)));
        grille.add(creerCarteKpi("À encaisser", kpiImpayees, UiColors.ACCENT));
        grille.add(creerCarteKpi("Reste global", kpiReste, COULEUR_DANGER));
        return grille;
    }

    private CardPanel creerCarteKpi(String libelle, JLabel valeur, Color accent) {
        var carte = new CardPanel(new BorderLayout(0, 4), 12, 10);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, accent),
                new EmptyBorder(10, 14, 10, 12)));
        var lbl = new JLabel(libelle);
        lbl.setFont(UiTypography.caption());
        lbl.setForeground(UiColors.SECONDARY);
        valeur.setFont(UiTypography.bold(24));
        valeur.setForeground(accent);
        carte.add(lbl, BorderLayout.NORTH);
        carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }

    private JLabel creerValeurKpi() {
        var label = new JLabel("0");
        label.setFont(UiTypography.bold(24));
        return label;
    }

    private CardPanel creerBarreFiltres() {
        var carte = new CardPanel(new ma.dentalsoft.ui.components.WrapLayout(FlowLayout.LEFT, 10, 6), 10, 8);
        champRecherche.setFont(UiTypography.body());
        champRecherche.setColumns(18);
        champRecherche.putClientProperty("JTextField.placeholderText", "N° facture ou ID consultation…");
        filtreStatut.setFont(UiTypography.body());
        filtreReglement.setFont(UiTypography.body());

        carte.add(creerLibelleFiltre("Recherche :"));
        carte.add(champRecherche);
        carte.add(creerLibelleFiltre("Statut :"));
        carte.add(filtreStatut);
        carte.add(creerLibelleFiltre("Règlement :"));
        carte.add(filtreReglement);
        return carte;
    }

    private JLabel creerLibelleFiltre(String texte) {
        var l = new JLabel(texte);
        l.setFont(UiTypography.label());
        l.setForeground(UiColors.SECONDARY);
        return l;
    }

    private CardPanel creerCarteListe() {
        var carte = new CardPanel(new BorderLayout(0, 10), 14, 12);
        var titre = new JLabel("Liste des factures");
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.PRIMARY);
        carte.add(titre, BorderLayout.NORTH);

        TableStyler.applyTo(tableFactures);
        tableFactures.setRowHeight(36);
        tableFactures.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        var cm = tableFactures.getColumnModel();
        cm.getColumn(0).setPreferredWidth(145);
        cm.getColumn(1).setPreferredWidth(92);
        cm.getColumn(2).setPreferredWidth(90);
        cm.getColumn(3).setPreferredWidth(100);
        cm.getColumn(4).setPreferredWidth(100);
        cm.getColumn(5).setPreferredWidth(100);
        cm.getColumn(6).setPreferredWidth(105);
        cm.getColumn(7).setPreferredWidth(155);
        cm.getColumn(6).setCellRenderer(new BadgeCellRenderer());
        cm.getColumn(7).setCellRenderer(new BadgeCellRenderer());
        var colAction = cm.getColumn(8);
        colAction.setPreferredWidth(110);
        colAction.setMinWidth(102);
        colAction.setCellRenderer(new EncaisserCellRenderer());
        colAction.setCellEditor(new EncaisserCellEditor());

        var scroll = new JScrollPane(tableFactures);
        scroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        scroll.getViewport().setBackground(UiColors.SURFACE);
        scroll.setPreferredSize(new Dimension(0, 290));
        ma.dentalsoft.ui.components.ScrollablePagePanel.configurerTableResponsive(tableFactures, scroll, 940);
        carte.add(scroll, BorderLayout.CENTER);
        carte.setPreferredSize(new Dimension(0, 345));
        return carte;
    }

    private CardPanel creerCarteDetail() {
        var carte = new CardPanel(new BorderLayout(0, 12), 16, 14);

        var entete = new JPanel(new BorderLayout(10, 6));
        entete.setOpaque(false);

        var gauche = new JPanel();
        gauche.setOpaque(false);
        gauche.setLayout(new BoxLayout(gauche, BoxLayout.Y_AXIS));

        var cabinetLabel = new JLabel("DÉTAIL & APERÇU A4 DE LA FACTURE");
        cabinetLabel.setFont(UiTypography.caption().deriveFont(Font.BOLD));
        cabinetLabel.setForeground(UiColors.SECONDARY);
        new SwingWorker<ma.dentalsoft.domain.CabinetMedical, Void>() {
            @Override
            protected ma.dentalsoft.domain.CabinetMedical doInBackground() {
                return ma.dentalsoft.ui.components.DocumentPrinter.chargerCabinetCourant();
            }

            @Override
            protected void done() {
                try {
                    var cab = get();
                    if (cab != null && cab.getNom() != null && !cab.getNom().isBlank()) {
                        cabinetLabel.setText(
                                ma.dentalsoft.ui.components.DocumentPrinter.nomCabinet(cab)
                                        + " — DÉTAIL & APERÇU A4");
                    }
                } catch (Exception ignored) {
                    // Garde le libellé générique
                }
            }
        }.execute();

        detailNumero.setFont(UiTypography.sectionTitle());
        detailNumero.setForeground(UiColors.PRIMARY);

        detailMeta.setFont(UiTypography.caption());
        detailMeta.setForeground(UiColors.SECONDARY);

        detailMotif.setFont(UiTypography.caption());
        detailMotif.setForeground(COULEUR_DANGER);

        gauche.add(cabinetLabel);
        gauche.add(Box.createVerticalStrut(4));
        gauche.add(detailNumero);
        gauche.add(Box.createVerticalStrut(2));
        gauche.add(detailMeta);
        gauche.add(Box.createVerticalStrut(2));
        gauche.add(detailMotif);

        var badges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        badges.setOpaque(false);
        badges.add(badgeStatut);
        badges.add(badgeReglement);

        entete.add(gauche, BorderLayout.CENTER);
        entete.add(badges, BorderLayout.EAST);
        carte.add(entete, BorderLayout.NORTH);

        TableStyler.applyTo(tableLignes);
        tableLignes.setRowHeight(32);
        var scroll = new JScrollPane(tableLignes);
        scroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        scroll.getViewport().setBackground(UiColors.SURFACE);
        scroll.setPreferredSize(new Dimension(0, 170));
        ma.dentalsoft.ui.components.ScrollablePagePanel.configurerTableResponsive(tableLignes, scroll, 620);
        carte.add(scroll, BorderLayout.CENTER);

        var bas = new JPanel(new BorderLayout(0, 8));
        bas.setOpaque(false);
        bas.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiColors.BORDER),
                new EmptyBorder(10, 0, 0, 0)));

        var totaux = new JPanel(new ma.dentalsoft.ui.components.WrapLayout(FlowLayout.LEFT, 12, 4));
        totaux.setOpaque(false);
        totaux.add(creerLibelleTotal("Total :"));
        totaux.add(stylerMontant(detailTotal, false));
        totaux.add(creerLibelleTotal("Payé :"));
        totaux.add(stylerMontant(detailPaye, false));
        totaux.add(creerLibelleTotal("Reste à payer :"));
        totaux.add(stylerMontant(detailReste, true));

        var actions = new JPanel(new ma.dentalsoft.ui.components.WrapLayout(FlowLayout.RIGHT, 8, 4));
        actions.setOpaque(false);
        actions.add(boutonValider);
        if (caisseController != null) {
            actions.add(boutonEncaisser);
        }
        actions.add(boutonAnnuler);
        actions.add(boutonImprimer);

        bas.add(totaux, BorderLayout.NORTH);
        bas.add(actions, BorderLayout.SOUTH);
        carte.add(bas, BorderLayout.SOUTH);
        carte.setPreferredSize(new Dimension(0, 360));
        return carte;
    }

    private JLabel creerLibelleTotal(String texte) {
        var l = new JLabel(texte);
        l.setFont(UiTypography.label());
        l.setForeground(UiColors.SECONDARY);
        return l;
    }

    private JLabel stylerMontant(JLabel label, boolean accent) {
        label.setFont(accent ? UiTypography.bold(16) : UiTypography.bold(14));
        label.setForeground(accent ? UiColors.PRIMARY : UiColors.TEXT);
        return label;
    }

    private void configurerEvenements() {
        boutonActualiser.addActionListener(e -> chargerFactures(
                factureSelectionnee != null ? factureSelectionnee.id() : null));
        boutonNouvelle.addActionListener(e -> ouvrirDialogueNouvelleFacture());
        boutonValider.addActionListener(e -> validerFactureSelectionnee());
        boutonEncaisser.addActionListener(e -> ouvrirEncaissement(factureSelectionnee));
        boutonAnnuler.addActionListener(e -> annulerFactureSelectionnee());
        boutonImprimer.addActionListener(e -> imprimerFactureSelectionnee());

        filtreStatut.addActionListener(e -> appliquerFiltres(
                factureSelectionnee != null ? factureSelectionnee.id() : null));
        filtreReglement.addActionListener(e -> appliquerFiltres(
                factureSelectionnee != null ? factureSelectionnee.id() : null));

        champRecherche.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { appliquerFiltres(null); }
            @Override public void removeUpdate(DocumentEvent e) { appliquerFiltres(null); }
            @Override public void changedUpdate(DocumentEvent e) { appliquerFiltres(null); }
        });

        tableFactures.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int vue = tableFactures.getSelectedRow();
                if (vue >= 0) {
                    FactureDTO f = modeleFactures.getFacture(vue);
                    afficherDetailFacture(f);
                }
            }
        });
    }

    private void chargerFactures(Long selectionId) {
        executerAsync("Chargement des factures...", controller::listerFactures, factures -> {
            toutesFactures = factures;
            mettreAJourKpis(factures);
            appliquerFiltres(selectionId);
            setEtat(factures.isEmpty() ? EtatEcran.VIDE : EtatEcran.SUCCES,
                    factures.isEmpty() ? "Aucune facture enregistrée." : factures.size() + " facture(s) chargée(s).");
        });
    }

    private void mettreAJourKpis(List<FactureDTO> factures) {
        long brouillons = factures.stream().filter(f -> "BROUILLON".equals(f.statut())).count();
        long impayees = factures.stream()
                .filter(f -> "VALIDEE".equals(f.statut()) && !"PAYEE".equals(f.statutReglement()))
                .count();
        BigDecimal reste = factures.stream()
                .filter(f -> "VALIDEE".equals(f.statut()) && f.reste() != null)
                .map(FactureDTO::reste)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        kpiTotal.setText(String.valueOf(factures.size()));
        kpiBrouillons.setText(String.valueOf(brouillons));
        kpiImpayees.setText(String.valueOf(impayees));
        kpiReste.setText(DisplayFormats.formatAmount(reste));
    }

    private void appliquerFiltres(Long selectionId) {
        String recherche = champRecherche.getText().trim().toLowerCase(Locale.ROOT);
        String statut = (String) filtreStatut.getSelectedItem();
        String reglement = (String) filtreReglement.getSelectedItem();

        List<FactureDTO> filtrees = toutesFactures.stream()
                .filter(f -> "Tous".equals(statut) || statut.equals(f.statut()))
                .filter(f -> "Tous".equals(reglement) || reglement.equals(f.statutReglement()))
                .filter(f -> recherche.isEmpty()
                        || f.numero().toLowerCase(Locale.ROOT).contains(recherche)
                        || String.valueOf(f.consultationId()).contains(recherche))
                .toList();

        modeleFactures.setFactures(filtrees);
        if (filtrees.isEmpty()) {
            effacerDetail();
            return;
        }
        int index = 0;
        if (selectionId != null) {
            for (int i = 0; i < filtrees.size(); i++) {
                if (Objects.equals(filtrees.get(i).id(), selectionId)) {
                    index = i;
                    break;
                }
            }
        }
        tableFactures.setRowSelectionInterval(index, index);
        tableFactures.scrollRectToVisible(tableFactures.getCellRect(index, 0, true));
    }

    private void afficherDetailFacture(FactureDTO facture) {
        factureSelectionnee = facture;
        detailNumero.setText("Facture " + facture.numero());
        detailMeta.setText("Consultation #" + facture.consultationId()
                + "  •  " + formaterDate(facture.dateFacture()));
        detailMotif.setText(facture.motifAnnulation() != null && !facture.motifAnnulation().isBlank()
                ? "Motif d'annulation : " + facture.motifAnnulation()
                : " ");
        badgeStatut.setText(facture.statut());
        badgeStatut.setBadgeStyle(stylePourStatut(facture.statut()));
        badgeReglement.setText(facture.statutReglement());
        badgeReglement.setBadgeStyle(stylePourStatut(facture.statutReglement()));
        detailTotal.setText(formaterMontant(facture.total()));
        detailPaye.setText(formaterMontant(facture.totalPaye()));
        detailReste.setText(formaterMontant(facture.reste()));
        mettreAJourActionsDetail();

        executerAsync("Chargement des lignes de facture...",
                () -> controller.listerLignesFacture(facture.id()),
                lignes -> {
                    lignesSelectionnees = lignes;
                    modeleLignes.setLignes(lignes);
                    setEtat(EtatEcran.SUCCES, "Facture " + facture.numero() + " affichée.");
                });
    }

    private void effacerDetail() {
        factureSelectionnee = null;
        lignesSelectionnees = List.of();
        detailNumero.setText("Sélectionnez une facture");
        detailMeta.setText(" ");
        detailMotif.setText(" ");
        badgeStatut.setText("—");
        badgeStatut.setBadgeStyle(BadgeStyles.NEUTRAL);
        badgeReglement.setText("—");
        badgeReglement.setBadgeStyle(BadgeStyles.NEUTRAL);
        detailTotal.setText("0,00 DH");
        detailPaye.setText("0,00 DH");
        detailReste.setText("0,00 DH");
        modeleLignes.setLignes(List.of());
        mettreAJourActionsDetail();
    }

    private void validerFactureSelectionnee() {
        if (factureSelectionnee == null) {
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this,
                "Valider la facture " + factureSelectionnee.numero() + " ? Les montants seront figés.",
                "Confirmation de validation", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        Long id = factureSelectionnee.id();
        executerAsync("Validation en cours...", () -> controller.validerFacture(id), f -> {
            chargerFactures(f.id());
            setEtat(EtatEcran.SUCCES, "Facture " + f.numero() + " validée.");
        });
    }

    private void annulerFactureSelectionnee() {
        if (factureSelectionnee == null) {
            return;
        }
        String motif = JOptionPane.showInputDialog(this,
                "Motif d'annulation de la facture " + factureSelectionnee.numero() + " :",
                "Annuler la facture", JOptionPane.WARNING_MESSAGE);
        if (motif == null) {
            return;
        }
        if (motif.isBlank()) {
            setEtat(EtatEcran.SAISIE_INVALIDE, "Le motif d'annulation est obligatoire.");
            return;
        }
        Long id = factureSelectionnee.id();
        executerAsync("Annulation en cours...", () -> controller.annulerFacture(id, motif.trim()), f -> {
            chargerFactures(f.id());
            setEtat(EtatEcran.SUCCES, "Facture " + f.numero() + " annulée.");
        });
    }

    private void ouvrirDialogueNouvelleFacture() {
        Window parent = SwingUtilities.getWindowAncestor(this);
        var dialog = new JDialog(parent, "Nouvelle facture (brouillon)", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout(0, 12));
        dialog.getContentPane().setBackground(UiColors.BACKGROUND);

        var contenu = new CardPanel(new BorderLayout(0, 12), 18, 12);
        var champs = new JPanel();
        champs.setOpaque(false);
        champs.setLayout(new BoxLayout(champs, BoxLayout.Y_AXIS));

        var champConsultation = new JTextField(18);
        var champNumero = new JTextField(18);
        var panneauConsultation = new FormFieldPanel("ID Consultation", champConsultation, true);
        var panneauNumero = new FormFieldPanel("Numéro de facture", champNumero, true);
        var labelApercu = new JLabel("Aperçu : —");
        labelApercu.setFont(UiTypography.label());
        labelApercu.setForeground(UiColors.PRIMARY);

        champs.add(panneauConsultation);
        champs.add(Box.createVerticalStrut(10));
        champs.add(panneauNumero);
        champs.add(Box.createVerticalStrut(10));
        champs.add(labelApercu);
        contenu.add(champs, BorderLayout.CENTER);

        var btnApercu = ButtonFactory.create("Prévisualiser", ButtonStyles.OUTLINED);
        var btnCreer = ButtonFactory.create("Générer brouillon", ButtonStyles.PRIMARY);
        var btnFermer = ButtonFactory.create("Fermer", ButtonStyles.OUTLINED);

        btnApercu.addActionListener(e -> {
            Long id = lireIdPositif(champConsultation, panneauConsultation);
            if (id == null) {
                return;
            }
            btnApercu.setEnabled(false);
            executerAsync("Prévisualisation...", () -> controller.previsualiserFacture(id), apercu -> {
                btnApercu.setEnabled(true);
                labelApercu.setText("Aperçu indicatif : " + formaterMontant(apercu.total()));
            }, () -> btnApercu.setEnabled(true));
        });

        btnCreer.addActionListener(e -> {
            panneauConsultation.clearError();
            panneauNumero.clearError();
            Long id = lireIdPositif(champConsultation, panneauConsultation);
            String numero = champNumero.getText().trim();
            if (numero.isEmpty()) {
                panneauNumero.setError("Le numéro de facture est obligatoire.");
                return;
            }
            if (id == null) {
                return;
            }
            btnCreer.setEnabled(false);
            executerAsync("Création du brouillon...", () -> controller.genererBrouillon(id, numero), creee -> {
                dialog.dispose();
                chargerFactures(creee.id());
                setEtat(EtatEcran.SUCCES, "Brouillon " + creee.numero() + " créé.");
            }, () -> btnCreer.setEnabled(true));
        });

        btnFermer.addActionListener(e -> dialog.dispose());

        var boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        boutons.setOpaque(false);
        boutons.add(btnFermer);
        boutons.add(btnApercu);
        boutons.add(btnCreer);
        contenu.add(boutons, BorderLayout.SOUTH);

        var marge = new JPanel(new BorderLayout());
        marge.setOpaque(false);
        marge.setBorder(new EmptyBorder(16, 16, 16, 16));
        marge.add(contenu, BorderLayout.CENTER);

        dialog.add(marge, BorderLayout.CENTER);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(420, 290));
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private Long lireIdPositif(JTextField champ, FormFieldPanel panneau) {
        panneau.clearError();
        try {
            long id = Long.parseLong(champ.getText().trim());
            if (id <= 0) {
                panneau.setError("L'identifiant doit être positif.");
                return null;
            }
            return id;
        } catch (NumberFormatException ex) {
            panneau.setError("Saisissez un identifiant numérique valide.");
            return null;
        }
    }

    private void imprimerFactureSelectionnee() {
        if (factureSelectionnee == null) {
            return;
        }
        FactureDTO f = factureSelectionnee;
        List<LigneFactureDTO> lignes = List.copyOf(lignesSelectionnees);
        var cabinet = ma.dentalsoft.ui.components.DocumentPrinter.chargerCabinetCourant();
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Facture " + f.numero());
        job.setPrintable((Graphics graphics, PageFormat pf, int pageIndex) -> {
            if (pageIndex > 0) {
                return Printable.NO_SUCH_PAGE;
            }
            Graphics2D g = (Graphics2D) graphics;
            g.translate(pf.getImageableX(), pf.getImageableY());
            int width = (int) Math.max(460, pf.getImageableWidth());
            int x = 16;
            int w = width - 32;

            int y = ma.dentalsoft.ui.components.DocumentPrinter.dessinerEntete(
                    g, pf, cabinet, "FACTURE", "N° " + f.numero());

            y = ma.dentalsoft.ui.components.DocumentPrinter.dessinerCarteInfos(g, x, y, w, new String[][]{
                    {"Numéro de facture :", f.numero()},
                    {"Date d'émission :", formaterDate(f.dateFacture())},
                    {"Consultation :", "#" + f.consultationId()},
                    {"Statut :", f.statut() + "  ·  " + f.statutReglement()}
            });

            // En-tête du tableau des actes
            int rowH = 22;
            g.setColor(ma.dentalsoft.ui.components.DocumentPrinter.NAVY);
            g.fill(new java.awt.geom.RoundRectangle2D.Float(x, y, w, rowH, 6, 6));
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 10));
            int colPos = x + 10;
            int colActe = x + 44;
            int colQte = x + w - 190;
            int colPu = x + w - 105;
            int colTotal = x + w - 12;
            g.drawString("#", colPos, y + 14);
            g.drawString("Désignation de l'acte", colActe, y + 14);
            ma.dentalsoft.ui.components.DocumentPrinter.drawRight(g, "Qté", colQte, y + 14);
            ma.dentalsoft.ui.components.DocumentPrinter.drawRight(g, "P.U.", colPu, y + 14);
            ma.dentalsoft.ui.components.DocumentPrinter.drawRight(g, "Sous-total", colTotal, y + 14);
            y += rowH;

            g.setFont(new Font("SansSerif", Font.PLAIN, 10));
            int idx = 0;
            for (LigneFactureDTO l : lignes) {
                if (idx % 2 == 1) {
                    g.setColor(ma.dentalsoft.ui.components.DocumentPrinter.ZEBRA);
                    g.fillRect(x, y, w, rowH);
                }
                g.setColor(ma.dentalsoft.ui.components.DocumentPrinter.BORDER);
                g.drawLine(x, y + rowH, x + w, y + rowH);
                g.setColor(ma.dentalsoft.ui.components.DocumentPrinter.TEXT);
                g.drawString(String.valueOf(l.position()), colPos, y + 14);
                g.drawString(ma.dentalsoft.ui.components.DocumentPrinter.tronquer(
                        g, l.libelleActeSnapshot(), colQte - colActe - 28), colActe, y + 14);
                ma.dentalsoft.ui.components.DocumentPrinter.drawRight(g, String.valueOf(l.quantite()), colQte, y + 14);
                ma.dentalsoft.ui.components.DocumentPrinter.drawRight(g, formaterMontant(l.prixUnitaire()), colPu, y + 14);
                g.setFont(new Font("SansSerif", Font.BOLD, 10));
                ma.dentalsoft.ui.components.DocumentPrinter.drawRight(g, formaterMontant(l.sousTotal()), colTotal, y + 14);
                g.setFont(new Font("SansSerif", Font.PLAIN, 10));
                y += rowH;
                idx++;
            }

            // Bloc totaux aligné à droite
            y += 18;
            int boxW = 215;
            int boxX = x + w - boxW;
            g.setColor(ma.dentalsoft.ui.components.DocumentPrinter.SURFACE_SOFT);
            g.fill(new java.awt.geom.RoundRectangle2D.Float(boxX, y, boxW, 68, 8, 8));
            g.setColor(ma.dentalsoft.ui.components.DocumentPrinter.BORDER);
            g.draw(new java.awt.geom.RoundRectangle2D.Float(boxX, y, boxW, 68, 8, 8));

            g.setFont(new Font("SansSerif", Font.PLAIN, 10));
            g.setColor(ma.dentalsoft.ui.components.DocumentPrinter.MUTED);
            g.drawString("Total facture", boxX + 12, y + 19);
            g.setColor(ma.dentalsoft.ui.components.DocumentPrinter.TEXT);
            ma.dentalsoft.ui.components.DocumentPrinter.drawRight(g, formaterMontant(f.total()), boxX + boxW - 12, y + 19);

            g.setColor(ma.dentalsoft.ui.components.DocumentPrinter.MUTED);
            g.drawString("Déjà payé", boxX + 12, y + 37);
            g.setColor(new Color(0x0F766E));
            ma.dentalsoft.ui.components.DocumentPrinter.drawRight(g, formaterMontant(f.totalPaye()), boxX + boxW - 12, y + 37);

            g.setColor(ma.dentalsoft.ui.components.DocumentPrinter.BORDER);
            g.drawLine(boxX + 10, y + 45, boxX + boxW - 10, y + 45);

            g.setFont(new Font("SansSerif", Font.BOLD, 11));
            g.setColor(ma.dentalsoft.ui.components.DocumentPrinter.NAVY);
            g.drawString("Reste à payer", boxX + 12, y + 60);
            ma.dentalsoft.ui.components.DocumentPrinter.drawRight(g, formaterMontant(f.reste()), boxX + boxW - 12, y + 60);

            ma.dentalsoft.ui.components.DocumentPrinter.dessinerPiedDePage(g, pf, cabinet);
            return Printable.PAGE_EXISTS;
        });
        if (job.printDialog()) {
            try {
                job.print();
                setEtat(EtatEcran.SUCCES, "Impression lancée pour " + f.numero() + ".");
                new SwingWorker<Void, Void>() {
                    @Override protected Void doInBackground() throws Exception {
                        controller.enregistrerImpression(f.id());
                        return null;
                    }
                }.execute();
            } catch (PrinterException ex) {
                setEtat(EtatEcran.ERREUR, "Erreur d'impression : " + ex.getMessage());
            }
        }
    }

    private <T> void executerAsync(String messageChargement, TacheAsync<T> action, Consumer<T> succes) {
        executerAsync(messageChargement, action, succes, null);
    }

    private <T> void executerAsync(String messageChargement, TacheAsync<T> action,
                                   Consumer<T> succes, Runnable apresErreur) {
        setEtat(EtatEcran.CHARGEMENT, messageChargement);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return action.executer();
            }

            @Override
            protected void done() {
                try {
                    succes.accept(get());
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    setEtat(EtatEcran.ERREUR, cause.getMessage() != null ? cause.getMessage() : cause.toString());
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
        boutonNouvelle.setEnabled(!chargementEnCours);
        mettreAJourActionsDetail();
    }

    private void mettreAJourActionsDetail() {
        boolean selection = factureSelectionnee != null && !chargementEnCours;
        boolean brouillon = selection && "BROUILLON".equals(factureSelectionnee.statut());
        boolean encaissable = selection && estEncaissable(factureSelectionnee);
        boolean annulable = selection
                && !"ANNULEE".equals(factureSelectionnee.statut())
                && (factureSelectionnee.totalPaye() == null
                || factureSelectionnee.totalPaye().compareTo(BigDecimal.ZERO) == 0);
        boutonValider.setEnabled(brouillon);
        boutonEncaisser.setEnabled(encaissable);
        boutonAnnuler.setEnabled(annulable);
        boutonImprimer.setEnabled(selection);
    }

    private boolean estEncaissable(FactureDTO facture) {
        return caisseController != null
                && facture != null
                && "VALIDEE".equals(facture.statut())
                && facture.reste() != null
                && facture.reste().compareTo(BigDecimal.ZERO) > 0;
    }

    private void ouvrirEncaissement(FactureDTO facture) {
        if (!estEncaissable(facture)) {
            return;
        }
        EncaissementDialog.ouvrir(this, facture, caisseController, paiement -> {
            setEtat(EtatEcran.SUCCES,
                    "Paiement enregistré : " + formaterMontant(paiement.montant())
                            + " (" + paiement.mode() + ") pour " + facture.numero() + ".");
            chargerFactures(facture.id());
        });
    }

    private static String formaterDate(LocalDateTime date) {
        return date == null ? "—" : FORMAT_DATE_HEURE.format(date);
    }

    private static String formaterMontant(BigDecimal montant) {
        return montant == null ? "0,00 DH" : DisplayFormats.formatAmount(montant);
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

    private final class FactureTableModel extends AbstractTableModel {
        private static final String[] COLONNES = {
                "N° Facture", "Consultation", "Date", "Total", "Payé", "Reste", "Statut", "Règlement", "Action"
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
            return col == 8 && row >= 0 && row < factures.size() && estEncaissable(factures.get(row));
        }

        @Override
        public Object getValueAt(int row, int col) {
            FactureDTO f = factures.get(row);
            return switch (col) {
                case 0 -> f.numero();
                case 1 -> "#" + f.consultationId();
                case 2 -> f.dateFacture() == null ? "—" : DisplayFormats.formatDate(f.dateFacture().toLocalDate());
                case 3 -> formaterMontant(f.total());
                case 4 -> formaterMontant(f.totalPaye());
                case 5 -> formaterMontant(f.reste());
                case 6 -> f.statut();
                case 7 -> f.statutReglement();
                case 8 -> estEncaissable(f) ? "Encaisser" : "—";
                default -> "";
            };
        }
    }

    private static final class LigneTableModel extends AbstractTableModel {
        private static final String[] COLONNES = {"#", "Acte", "Qté", "P.U.", "Sous-total"};
        private List<LigneFactureDTO> lignes = List.of();

        void setLignes(List<LigneFactureDTO> lignes) {
            this.lignes = new ArrayList<>(lignes);
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return lignes.size(); }
        @Override public int getColumnCount() { return COLONNES.length; }
        @Override public String getColumnName(int col) { return COLONNES[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            LigneFactureDTO l = lignes.get(row);
            return switch (col) {
                case 0 -> l.position();
                case 1 -> l.libelleActeSnapshot();
                case 2 -> l.quantite();
                case 3 -> formaterMontant(l.prixUnitaire());
                case 4 -> formaterMontant(l.sousTotal());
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
                ouvrirEncaissement(facture);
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
