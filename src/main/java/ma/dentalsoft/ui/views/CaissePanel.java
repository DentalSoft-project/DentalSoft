package ma.dentalsoft.ui.views;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.dto.ConsultationFacturableDTO;
import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.LigneFactureDTO;
import ma.dentalsoft.dto.PaiementDTO;
import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.service.api.ChargeService;
import ma.dentalsoft.service.api.SituationFinanciereService;
import ma.dentalsoft.service.api.StatistiqueService;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.FacturePdfExporter;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.forms.FormFieldPanel;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.CaisseController;
import ma.dentalsoft.ui.controllers.ChargeController;
import ma.dentalsoft.ui.controllers.FactureController;
import ma.dentalsoft.ui.controllers.SituationFinanciereController;
import ma.dentalsoft.ui.controllers.StatistiqueController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

/**
 * Écran Caisse & Facturation (M6) : indicateurs financiers du jour, génération de brouillon
 * depuis une consultation terminée, validation/annulation, encaissement et export PDF de facture.
 */
public class CaissePanel extends JPanel {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final FactureController factureController;
    private final CaisseController caisseController;
    private final SessionManager session;

    private final JLabel lblRecettesJour = new JLabel("0,00 MAD");
    private final JLabel lblImpayesCount = new JLabel("0");
    private final JLabel lblImpayesMontant = new JLabel("0,00 MAD");
    private final JLabel lblSoldeJour = new JLabel("—");
    private final JLabel lblInfo = new JLabel("Chargement…");

    private final DefaultComboBoxModel<ConsultationFacturableDTO> modeleConsultations = new DefaultComboBoxModel<>();
    private final JComboBox<ConsultationFacturableDTO> cmbConsultations = new JComboBox<>(modeleConsultations);
    private final JTextField txtNumeroFacture = new JTextField(14);
    private final JButton btnGenererBrouillon = ButtonFactory.create("Générer brouillon", ButtonStyles.PRIMARY);
    private final JButton btnValiderFacture = ButtonFactory.create("Valider facture", ButtonStyles.PRIMARY);
    private final JButton btnEncaisser = ButtonFactory.create("Encaisser paiement", ButtonStyles.OUTLINED);
    private final JButton btnExporterPdf = ButtonFactory.create("Exporter PDF", ButtonStyles.OUTLINED);
    private final JButton btnAnnulerFacture = ButtonFactory.create("Annuler facture", ButtonStyles.DANGER);
    private final JButton btnRafraichir = ButtonFactory.create("Rafraîchir", ButtonStyles.SECONDARY);

    private DefaultTableModel facturesModel;
    private JTable tableFactures;
    private DefaultTableModel lignesModel;
    private DefaultTableModel paiementsModel;

    private List<FactureDTO> factures = List.of();
    private List<LigneFactureDTO> lignesCourantes = List.of();
    private List<PaiementDTO> paiementsCourants = List.of();

    public CaissePanel(
            FactureController factureController,
            CaisseController caisseController,
            SessionManager session) {
        this.factureController = Objects.requireNonNull(factureController, "factureController");
        this.caisseController = Objects.requireNonNull(caisseController, "caisseController");
        this.session = Objects.requireNonNull(session, "session");

        initComponents();
        proposerNouveauNumero();
        chargerDonnees();
    }

    private void initComponents() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel titre = new JLabel("Caisse & Facturation");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sousTitre = new JLabel(
                "Facturation des consultations terminées, encaissements, suivi des règlements et export PDF.");
        sousTitre.setFont(UiTypography.body());
        sousTitre.setForeground(UiColors.SECONDARY);
        JPanel titres = new JPanel(new GridLayout(2, 1, 0, 2));
        titres.setOpaque(false);
        titres.add(titre);
        titres.add(sousTitre);

        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 0));
        kpis.setOpaque(false);
        kpis.add(creerCarteKpi("Recettes du jour", lblRecettesJour));
        kpis.add(creerCarteKpi("Factures impayées", lblImpayesCount));
        kpis.add(creerCarteKpi("Total impayés", lblImpayesMontant));
        kpis.add(creerCarteKpi("Solde net du jour", lblSoldeJour));

        CardPanel panneauCreation = new CardPanel(new BorderLayout(12, 8));
        JPanel creationChamps = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        creationChamps.setOpaque(false);
        cmbConsultations.setPreferredSize(new Dimension(340, 34));
        creationChamps.add(new JLabel("Consultation terminée :"));
        creationChamps.add(cmbConsultations);
        creationChamps.add(new JLabel("N° Facture :"));
        creationChamps.add(txtNumeroFacture);
        creationChamps.add(btnGenererBrouillon);
        creationChamps.add(btnRafraichir);

        JPanel actionsFacture = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        actionsFacture.setOpaque(false);
        actionsFacture.add(btnValiderFacture);
        actionsFacture.add(btnEncaisser);
        actionsFacture.add(btnExporterPdf);
        actionsFacture.add(btnAnnulerFacture);
        lblInfo.setFont(UiTypography.caption());
        lblInfo.setForeground(UiColors.SECONDARY);
        actionsFacture.add(lblInfo);

        panneauCreation.add(creationChamps, BorderLayout.NORTH);
        panneauCreation.add(actionsFacture, BorderLayout.SOUTH);

        JPanel ongletFactures = new JPanel(new BorderLayout(0, 12));
        ongletFactures.setOpaque(false);
        ongletFactures.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));

        JPanel hautFactures = new JPanel(new BorderLayout(0, 10));
        hautFactures.setOpaque(false);
        hautFactures.add(kpis, BorderLayout.NORTH);
        hautFactures.add(panneauCreation, BorderLayout.SOUTH);
        ongletFactures.add(hautFactures, BorderLayout.NORTH);

        add(titres, BorderLayout.NORTH);

        facturesModel = new DefaultTableModel(
                new String[]{"ID", "Numéro", "Consult. #", "Date", "Total", "Payé", "Reste", "Statut", "Règlement"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tableFactures = new JTable(facturesModel);
        tableFactures.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        TableStyler.applyTo(tableFactures);

        lignesModel = new DefaultTableModel(
                new String[]{"#", "Acte facturé", "Qté", "Prix unitaire", "Sous-total"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tableLignes = new JTable(lignesModel);
        TableStyler.applyTo(tableLignes);

        paiementsModel = new DefaultTableModel(
                new String[]{"ID", "Date", "Mode", "Référence", "Montant"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable tablePaiements = new JTable(paiementsModel);
        TableStyler.applyTo(tablePaiements);

        JTabbedPane detailsTabs = new JTabbedPane();
        detailsTabs.addTab("Lignes de la facture", new JScrollPane(tableLignes));
        detailsTabs.addTab("Paiements enregistrés", new JScrollPane(tablePaiements));

        CardPanel carteFactures = new CardPanel(new BorderLayout());
        carteFactures.add(new JScrollPane(tableFactures), BorderLayout.CENTER);

        CardPanel carteDetails = new CardPanel(new BorderLayout());
        carteDetails.add(detailsTabs, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, carteFactures, carteDetails);
        split.setResizeWeight(0.58);
        split.setBorder(BorderFactory.createEmptyBorder());
        ongletFactures.add(split, BorderLayout.CENTER);

        JTabbedPane ongletsCaisse = new JTabbedPane();
        ongletsCaisse.addTab("Factures & Paiements", ongletFactures);
        try {
            ApplicationContext ctx = ApplicationContext.getInstance();
            if (session.peut(Permission.CHARGES_CONSULTER)) {
                ChargeController chargeCtrl = new ChargeController(ctx.getBean(ChargeService.class));
                ongletsCaisse.addTab("Charges du cabinet",
                        FinanceTabsPanel.creerOngletCharges(session, chargeCtrl));
            }
            SituationFinanciereController sfCtrl =
                    new SituationFinanciereController(ctx.getBean(SituationFinanciereService.class));
            ongletsCaisse.addTab("Situation financière",
                    FinanceTabsPanel.creerOngletSituationFinanciere(session, sfCtrl));

            StatistiqueController statCtrl =
                    new StatistiqueController(ctx.getBean(StatistiqueService.class));
            ongletsCaisse.addTab("Répartition sur la période",
                    FinanceTabsPanel.creerOngletRepartitionPeriode(session, statCtrl));
        } catch (RuntimeException ignored) {
            // Hors-ligne ou contexte de test sans base
        }
        add(ongletsCaisse, BorderLayout.CENTER);

        btnGenererBrouillon.setEnabled(session.peut(Permission.FACTURES_CREER));
        actualiserBoutonsSelection();

        tableFactures.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualiserBoutonsSelection();
                chargerDetailsFactureSelectionnee();
            }
        });
        btnRafraichir.addActionListener(e -> chargerDonnees());
        btnGenererBrouillon.addActionListener(e -> genererBrouillon());
        btnValiderFacture.addActionListener(e -> validerFactureSelectionnee());
        btnEncaisser.addActionListener(e -> encaisserFactureSelectionnee());
        btnExporterPdf.addActionListener(e -> exporterPdfSelection());
        btnAnnulerFacture.addActionListener(e -> annulerFactureSelectionnee());
    }

    private CardPanel creerCarteKpi(String libelle, JLabel valeur) {
        CardPanel carte = new CardPanel(new BorderLayout(0, 4));
        JLabel lblTitre = new JLabel(libelle);
        lblTitre.setFont(UiTypography.caption());
        lblTitre.setForeground(UiColors.SECONDARY);
        valeur.setFont(UiTypography.sectionTitle());
        valeur.setForeground(UiColors.PRIMARY);
        carte.add(lblTitre, BorderLayout.NORTH);
        carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }

    private void proposerNouveauNumero() {
        String code = UUID.randomUUID().toString().substring(0, 5).toUpperCase();
        txtNumeroFacture.setText("FAC-" + LocalDate.now().getYear() + "-" + code);
    }

    private FactureDTO factureSelectionnee() {
        int row = tableFactures.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int idx = tableFactures.convertRowIndexToModel(row);
        return idx >= 0 && idx < factures.size() ? factures.get(idx) : null;
    }

    private void actualiserBoutonsSelection() {
        FactureDTO f = factureSelectionnee();
        boolean sel = f != null;
        btnValiderFacture.setEnabled(sel
                && "BROUILLON".equals(f.statut())
                && session.peut(Permission.FACTURES_MODIFIER));
        btnEncaisser.setEnabled(sel
                && "VALIDEE".equals(f.statut())
                && f.reste() != null
                && f.reste().signum() > 0
                && session.peut(Permission.PAIEMENTS_CREER));
        btnExporterPdf.setEnabled(sel && session.peut(Permission.FACTURES_IMPRIMER));
        btnAnnulerFacture.setEnabled(sel
                && !"ANNULEE".equals(f.statut())
                && (f.totalPaye() == null || f.totalPaye().signum() == 0)
                && session.peut(Permission.FACTURES_ARCHIVER));
    }

    private void chargerDonnees() {
        lblInfo.setText("Chargement des données financières…");
        btnRafraichir.setEnabled(false);
        new SwingWorker<CaisseSnapshot, Void>() {
            @Override
            protected CaisseSnapshot doInBackground() throws Exception {
                StatistiqueDTO stats = caisseController.obtenirSyntheseDuJour();
                List<FactureDTO> listeFactures = caisseController.listerFactures();
                List<ConsultationFacturableDTO> consultations = factureController.listerConsultationsFacturables();
                return new CaisseSnapshot(stats, listeFactures, consultations);
            }

            @Override
            protected void done() {
                btnRafraichir.setEnabled(true);
                try {
                    CaisseSnapshot snap = get();
                    appliquerStats(snap.stats());
                    appliquerFactures(snap.factures());
                    appliquerConsultations(snap.consultations());
                    lblInfo.setText(snap.factures().size() + " facture(s) · "
                            + modeleConsultations.getSize() + " consultation(s) à facturer.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    lblInfo.setText("Impossible de charger la caisse.");
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private record CaisseSnapshot(
            StatistiqueDTO stats,
            List<FactureDTO> factures,
            List<ConsultationFacturableDTO> consultations
    ) {
    }

    private void appliquerStats(StatistiqueDTO stats) {
        if (stats == null) {
            return;
        }
        lblRecettesJour.setText(DisplayFormats.formatAmount(stats.totalRecettes()));
        lblImpayesCount.setText(String.valueOf(stats.nombreFacturesImpayees()));
        lblImpayesMontant.setText(DisplayFormats.formatAmount(stats.montantImpayes()));
        lblSoldeJour.setText(stats.solde() == null ? "Réservé Médecin" : DisplayFormats.formatAmount(stats.solde()));
    }

    private void appliquerFactures(List<FactureDTO> nouvelles) {
        this.factures = nouvelles == null ? List.of() : List.copyOf(nouvelles);
        facturesModel.setRowCount(0);
        for (FactureDTO f : factures) {
            facturesModel.addRow(new Object[]{
                    f.id(),
                    f.numero(),
                    "#" + f.consultationId(),
                    f.dateFacture() == null ? "—" : f.dateFacture().format(DATE_FORMAT),
                    DisplayFormats.formatAmount(f.total()),
                    DisplayFormats.formatAmount(f.totalPaye()),
                    DisplayFormats.formatAmount(f.reste()),
                    f.statut(),
                    f.statutReglement()
            });
        }
        lignesModel.setRowCount(0);
        paiementsModel.setRowCount(0);
        lignesCourantes = List.of();
        paiementsCourants = List.of();
        if (!factures.isEmpty()) {
            tableFactures.setRowSelectionInterval(0, 0);
        } else {
            actualiserBoutonsSelection();
        }
    }

    private void appliquerConsultations(List<ConsultationFacturableDTO> consultations) {
        modeleConsultations.removeAllElements();
        for (ConsultationFacturableDTO c : consultations) {
            if (!c.estFacturee()) {
                modeleConsultations.addElement(c);
            }
        }
        btnGenererBrouillon.setEnabled(
                session.peut(Permission.FACTURES_CREER) && modeleConsultations.getSize() > 0);
    }

    private void chargerDetailsFactureSelectionnee() {
        FactureDTO facture = factureSelectionnee();
        if (facture == null) {
            lignesModel.setRowCount(0);
            paiementsModel.setRowCount(0);
            lignesCourantes = List.of();
            paiementsCourants = List.of();
            return;
        }
        Long factureId = facture.id();
        new SwingWorker<DetailsFacture, Void>() {
            @Override
            protected DetailsFacture doInBackground() throws Exception {
                return new DetailsFacture(
                        factureController.listerLignesFacture(factureId),
                        caisseController.listerPaiementsFacture(factureId)
                );
            }

            @Override
            protected void done() {
                try {
                    DetailsFacture details = get();
                    lignesCourantes = details.lignes();
                    paiementsCourants = details.paiements();

                    lignesModel.setRowCount(0);
                    for (LigneFactureDTO l : lignesCourantes) {
                        lignesModel.addRow(new Object[]{
                                l.position(),
                                l.libelleActeSnapshot(),
                                l.quantite(),
                                DisplayFormats.formatAmount(l.prixUnitaire()),
                                DisplayFormats.formatAmount(l.sousTotal())
                        });
                    }
                    paiementsModel.setRowCount(0);
                    for (PaiementDTO p : paiementsCourants) {
                        paiementsModel.addRow(new Object[]{
                                p.id(),
                                p.datePaiement() == null ? "—" : p.datePaiement().format(DATE_FORMAT),
                                p.mode(),
                                p.reference(),
                                DisplayFormats.formatAmount(p.montant())
                        });
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private record DetailsFacture(
            List<LigneFactureDTO> lignes,
            List<PaiementDTO> paiements
    ) {
    }

    private void genererBrouillon() {
        ConsultationFacturableDTO consultation = (ConsultationFacturableDTO) cmbConsultations.getSelectedItem();
        if (consultation == null) {
            JOptionPane.showMessageDialog(this,
                    "Aucune consultation terminée non facturée n'est sélectionnée.",
                    "Facturation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String numero = txtNumeroFacture.getText().trim();
        if (numero.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Saisissez un numéro de facture.",
                    "Facturation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        btnGenererBrouillon.setEnabled(false);
        new SwingWorker<FactureDTO, Void>() {
            @Override
            protected FactureDTO doInBackground() throws Exception {
                return factureController.genererBrouillon(consultation.id(), numero);
            }

            @Override
            protected void done() {
                try {
                    FactureDTO creee = get();
                    JOptionPane.showMessageDialog(CaissePanel.this,
                            "Brouillon de facture " + creee.numero() + " généré ("
                                    + DisplayFormats.formatAmount(creee.total()) + ").",
                            "Facture créée", JOptionPane.INFORMATION_MESSAGE);
                    proposerNouveauNumero();
                    chargerDonnees();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    btnGenererBrouillon.setEnabled(true);
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private void validerFactureSelectionnee() {
        FactureDTO f = factureSelectionnee();
        if (f == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Valider définitivement la facture " + f.numero() + " ("
                        + DisplayFormats.formatAmount(f.total()) + ") ?",
                "Validation de facture", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        new SwingWorker<FactureDTO, Void>() {
            @Override
            protected FactureDTO doInBackground() throws Exception {
                return factureController.validerFacture(f.id());
            }

            @Override
            protected void done() {
                try {
                    get();
                    chargerDonnees();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private void encaisserFactureSelectionnee() {
        FactureDTO f = factureSelectionnee();
        if (f == null) {
            return;
        }
        JTextField txtMontant = new JTextField(f.reste().toPlainString());
        JComboBox<String> cmbMode = new JComboBox<>(new String[]{"ESPECES", "CARTE", "CHEQUE", "VIREMENT"});
        JTextField txtReference = new JTextField("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.add(new FormFieldPanel("Montant à encaisser (reste : " + DisplayFormats.formatAmount(f.reste()) + ")",
                txtMontant, true));
        form.add(new FormFieldPanel("Mode de paiement", cmbMode, true));
        form.add(new FormFieldPanel("Référence unique", txtReference, true));

        int res = JOptionPane.showConfirmDialog(
                this, form, "Encaisser un paiement — " + f.numero(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }

        BigDecimal montant;
        try {
            montant = new BigDecimal(txtMontant.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Montant numérique invalide.",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String mode = (String) cmbMode.getSelectedItem();
        String ref = txtReference.getText().trim();

        new SwingWorker<PaiementDTO, Void>() {
            @Override
            protected PaiementDTO doInBackground() throws Exception {
                return caisseController.encaisser(f.id(), montant, mode, ref);
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(CaissePanel.this,
                            "Paiement enregistré avec succès.", "Encaissement", JOptionPane.INFORMATION_MESSAGE);
                    chargerDonnees();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private void annulerFactureSelectionnee() {
        FactureDTO f = factureSelectionnee();
        if (f == null) {
            return;
        }
        String motif = JOptionPane.showInputDialog(
                this, "Motif obligatoire d'annulation de la facture " + f.numero() + " :");
        if (motif == null) {
            return;
        }

        new SwingWorker<FactureDTO, Void>() {
            @Override
            protected FactureDTO doInBackground() throws Exception {
                return factureController.annulerFacture(f.id(), motif);
            }

            @Override
            protected void done() {
                try {
                    get();
                    chargerDonnees();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                }
            }
        }.execute();
    }

    private void exporterPdfSelection() {
        FactureDTO f = factureSelectionnee();
        if (f == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Enregistrer la facture en PDF");
        chooser.setFileFilter(new FileNameExtensionFilter("Document PDF (*.pdf)", "pdf"));
        String nomFichier = f.numero().replaceAll("[^a-zA-Z0-9._-]", "_") + ".pdf";
        chooser.setSelectedFile(new File(nomFichier));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File cible = chooser.getSelectedFile();
        if (!cible.getName().toLowerCase().endsWith(".pdf")) {
            cible = new File(cible.getParentFile(), cible.getName() + ".pdf");
        }
        Path destination = cible.toPath();

        new SwingWorker<Path, Void>() {
            @Override
            protected Path doInBackground() throws Exception {
                List<LigneFactureDTO> lignes = factureController.listerLignesFacture(f.id());
                List<PaiementDTO> paiements = caisseController.listerPaiementsFacture(f.id());
                return FacturePdfExporter.exporter(f, lignes, paiements, destination);
            }

            @Override
            protected void done() {
                try {
                    Path chemin = get();
                    int ouvrir = JOptionPane.showConfirmDialog(CaissePanel.this,
                            "Facture PDF générée avec succès :\n" + chemin.toAbsolutePath()
                                    + "\n\nVoulez-vous ouvrir le PDF maintenant ?",
                            "Export PDF réussi", JOptionPane.YES_NO_OPTION);
                    if (ouvrir == JOptionPane.YES_OPTION && Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().open(chemin.toFile());
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    afficherErreur(ex.getCause());
                } catch (Exception ex) {
                    afficherErreur(ex);
                }
            }
        }.execute();
    }

    private void afficherErreur(Throwable cause) {
        String message = cause == null || cause.getMessage() == null || cause.getMessage().isBlank()
                ? "Une erreur est survenue lors de l'opération."
                : cause.getMessage();
        JOptionPane.showMessageDialog(this, message, "Caisse / Facturation", JOptionPane.ERROR_MESSAGE);
    }
}
