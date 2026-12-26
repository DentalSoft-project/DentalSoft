package ma.dentalsoft.ui.views;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.DossierMedical;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.CertificatMedicalDTO;
import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.OrdonnanceDTO;
import ma.dentalsoft.dto.PatientRow;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.dto.SituationFinanciereDTO;
import ma.dentalsoft.service.CertificatMedicalService;
import ma.dentalsoft.service.DossierMedicalService;
import ma.dentalsoft.service.OrdonnanceService;
import ma.dentalsoft.service.api.ConsultationService;
import ma.dentalsoft.service.api.FactureService;
import ma.dentalsoft.service.api.RendezVousService;
import ma.dentalsoft.service.api.SituationFinanciereService;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.i18n.I18nManager;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.DonutChartPanel;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts.DonutSlice;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Fiche / Dossier médical complet d'un patient, fidèle à la maquette
 * « Dossier médical – Situation financière » :
 * - Bandeau identité patient + 3 KPI (RDV, Consultations, Solde dû)
 * - 6 onglets : Informations | Consultations | Rendez-vous | Certificats | Ordonnances | Situation financière
 * Aucun SQL dans l'interface : passe exclusivement par les services métier sur SwingWorker.
 */
public class PatientDetailPanel extends JPanel {

    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_DATETIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final SessionManager session;
    private final Runnable onRetour;
    private final Consumer<String> onNavigate;

    private PatientRow patient;
    private DossierMedical dossier;
    private List<Consultation> consultations = List.of();
    private List<FactureDTO> facturesPatient = List.of();
    private List<CertificatMedicalDTO> certificatsPatient = List.of();
    private List<OrdonnanceDTO> ordonnancesPatient = List.of();
    private SituationFinanciereDTO situationFinanciere;

    // Header widgets
    private final ma.dentalsoft.ui.components.AvatarBadge avatarPatient = new ma.dentalsoft.ui.components.AvatarBadge(58, true);
    private final JLabel lblNom = new JLabel("Patient");
    private final JLabel lblMeta = new JLabel("—");
    private final JLabel lblKpiRdv = new JLabel("0");
    private final JLabel lblKpiConsults = new JLabel("0");
    private final JLabel lblKpiSolde = new JLabel("0,00 DH");

    // Modern pill tab bar + CardLayout (fidèle aux maquettes)
    private final java.awt.CardLayout ongletsLayout = new java.awt.CardLayout();
    private final JPanel ongletsContenu = new JPanel(ongletsLayout);
    private final java.util.Map<String, JButton> ongletBoutons = new java.util.LinkedHashMap<>();
    private final java.awt.CardLayout consultVueLayout = new java.awt.CardLayout();
    private final JPanel consultVueConteneur = new JPanel(consultVueLayout);
    private final JPanel consultDetailHolder = new JPanel(new BorderLayout());

    // Onglet 1 : Informations & Notes cliniques
    private final JLabel lblInfoIdentite = new JLabel("—");
    private final JTextArea txtNotesCliniques = new JTextArea(6, 40);
    private final JButton btnEnregistrerNotes = new ma.dentalsoft.ui.components.PillButton("✓ Enregistrer les notes", ma.dentalsoft.ui.components.PillButton.Style.TEAL_PRIMARY);

    // Onglet 2 : Consultations
    private final DefaultTableModel consultModel = nonEditableModel("ID", "Date", "RDV #", "Statut", "Observation");
    private final JTable tableConsults = new JTable(consultModel);
    private final JButton btnNouvelleConsult = new ma.dentalsoft.ui.components.PillButton("+ Nouvelle consultation", ma.dentalsoft.ui.components.PillButton.Style.TEAL_PRIMARY);
    private final JButton btnOuvrirConsult = new ma.dentalsoft.ui.components.PillButton("Ouvrir la consultation", ma.dentalsoft.ui.components.PillButton.Style.NAVY_PRIMARY);

    // Onglet 3 : Rendez-vous
    private final DefaultTableModel rdvModel = nonEditableModel("N° RDV", "Date & Heure", "Médecin", "Motif", "Statut");
    private final JTable tableRdvs = new JTable(rdvModel);
    private final JButton btnNouveauRdv = new ma.dentalsoft.ui.components.PillButton("+ Nouveau rendez-vous", ma.dentalsoft.ui.components.PillButton.Style.TEAL_PRIMARY);

    // Signature manuscrite du praticien (partagée entre Ordonnances & Certificats + export PDF)
    private java.io.File fichierSignature;
    private long signatureVersion = System.currentTimeMillis();

    // Onglet 4 : Certificats (+ aperçu papier live fidèle à la maquette)
    private final DefaultTableModel certModel = nonEditableModel("ID", "Consultation #", "Émission", "Du", "Au", "Durée (j)", "Motif", "Statut");
    private final JTable tableCerts = new JTable(certModel);
    private final JButton btnGererCert = new ma.dentalsoft.ui.components.PillButton("+ Délivrer / Gérer certificat", ma.dentalsoft.ui.components.PillButton.Style.TEAL_PRIMARY);
    private final javax.swing.JEditorPane apercuCertificat = creerFeuilleApercu();

    // Onglet 5 : Ordonnances (+ aperçu papier live fidèle à la maquette)
    private final DefaultTableModel ordModel = nonEditableModel("ID", "Consultation #", "Date", "Nb médicaments", "Statut");
    private final JTable tableOrds = new JTable(ordModel);
    private final JButton btnGererOrd = new ma.dentalsoft.ui.components.PillButton("+ Rédiger / Gérer ordonnance", ma.dentalsoft.ui.components.PillButton.Style.TEAL_PRIMARY);
    private final javax.swing.JEditorPane apercuOrdonnance = creerFeuilleApercu();
    private final JTextArea txtConseilsOrdonnance = new JTextArea(
            "Éviter les aliments chauds pendant 24h. Maintenir une hygiène bucco-dentaire douce et régulière.", 3, 28);

    // Onglet 6 : Situation financière (maquette)
    private final JLabel lblSfTotalSoins = new JLabel("0,00 DH");
    private final JLabel lblSfTotalPaye = new JLabel("0,00 DH");
    private final JLabel lblSfReste = new JLabel("0,00 DH");
    private final JLabel lblSfTotalPied = new JLabel("Total : 0,00 DH");
    private final DefaultTableModel sfFacturesModel = nonEditableModel("Date", "Désignation / N° Facture", "Montant", "Payé", "Reste", "Statut");
    private final JTable tableSfFactures = new JTable(sfFacturesModel);
    private final DonutChartPanel donutSituation = new DonutChartPanel("Payé");
    private final JLabel lblDonutPaye = new JLabel("0,00 DH");
    private final JLabel lblDonutReste = new JLabel("0,00 DH");
    private final JLabel lblDonutTotal = new JLabel("0,00 DH");

    private final JLabel lblMajPied = new JLabel("Chargement du dossier...");

    public PatientDetailPanel(SessionManager session, Runnable onRetour, Consumer<String> onNavigate) {
        this.session = Objects.requireNonNull(session, "session");
        this.onRetour = onRetour;
        this.onNavigate = onNavigate;
        construireInterface();
    }

    public void chargerPatient(PatientRow row) {
        this.patient = Objects.requireNonNull(row, "patient");
        this.dossier = null;
        this.consultations = List.of();
        this.facturesPatient = List.of();
        this.situationFinanciere = null;

        // Mise à jour immédiate de l'en-tête
        avatarPatient.setIdentity("patient_" + row.id(), row.prenom(), row.nom(), !row.archive());
        lblNom.setText(row.nomComplet());
        consultVueLayout.show(consultVueConteneur, "LISTE_CONSULTS");
        selectionnerOnglet("SITUATION_FINANCIERE");
        int age = row.dateNaissance() != null ? Period.between(row.dateNaissance(), LocalDate.now()).getYears() : 0;
        String ass = (row.assurance() == null || row.assurance().isBlank()) ? "Sans assurance" : row.assurance();
        lblMeta.setText(String.format("N° Patient : PAT-%05d   •   %d ans   •   %s   •   %s",
                row.id(), age, row.telephone() != null ? row.telephone() : "—", ass));
        lblInfoIdentite.setText("<html><b>Nom complet :</b> " + row.nomComplet()
                + " &nbsp;&nbsp;|&nbsp;&nbsp; <b>Date de naissance :</b> "
                + (row.dateNaissance() != null ? row.dateNaissance().format(FMT_DATE) : "—")
                + " &nbsp;&nbsp;|&nbsp;&nbsp; <b>CIN :</b> " + (row.cin() != null ? row.cin() : "—")
                + "<br><b>Téléphone :</b> " + (row.telephone() != null ? row.telephone() : "—")
                + " &nbsp;&nbsp;|&nbsp;&nbsp; <b>Assurance :</b> " + ass + "</html>");

        boolean estMedecin = session.aLeRole(Role.MEDECIN);
        btnNouvelleConsult.setVisible(estMedecin);
        btnOuvrirConsult.setVisible(estMedecin);
        btnNouveauRdv.setVisible(session.peut(Permission.RDV_CREER));
        btnGererCert.setVisible(estMedecin);
        btnGererOrd.setVisible(estMedecin);
        btnEnregistrerNotes.setVisible(estMedecin && session.peut(Permission.DOSSIER_CLINIQUE_MODIFIER));
        txtNotesCliniques.setEditable(estMedecin && session.peut(Permission.DOSSIER_CLINIQUE_MODIFIER));

        rafraichirDonnees();
    }

    public void rafraichirDonnees() {
        if (patient == null) return;
        lblMajPied.setText("Chargement des données du patient...");
        final long patientId = patient.id();
        new SwingWorker<PatientDossierSnapshot, Void>() {
            @Override
            protected PatientDossierSnapshot doInBackground() {
                var ctx = ApplicationContext.getInstance();
                DossierMedical d = null;
                try {
                    DossierMedicalService dms = ctx.getDossierMedicalService();
                    Optional<DossierMedical> opt = dms.trouverParPatient(patientId);
                    d = opt.orElse(null);
                } catch (Exception ignored) {}

                List<Consultation> cons = List.of();
                List<RendezVousRow> rdvs = List.of();
                List<CertificatMedicalDTO> certs = List.of();
                List<OrdonnanceDTO> ords = List.of();
                SituationFinanciereDTO sf = null;
                List<FactureDTO> factures = List.of();

                if (d != null) {
                    long dossierId = d.getId();
                    try {
                        ConsultationService cs = ctx.getBean(ConsultationService.class);
                        if (cs != null && session.peut(Permission.CONSULTATIONS_CONSULTER)) {
                            cons = cs.listerConsultationsDossier(dossierId);
                        }
                    } catch (Exception ignored) {}

                    try {
                        RendezVousService rs = ctx.getBean(RendezVousService.class);
                        if (rs != null) {
                            rdvs = rs.getRendezVousParPatient(dossierId);
                        }
                    } catch (Exception ignored) {}

                    try {
                        if (session.aLeRole(Role.MEDECIN) && session.peut(Permission.CERTIFICATS_CONSULTER)) {
                            CertificatMedicalService cms = ctx.getBean(CertificatMedicalService.class);
                            if (cms != null) certs = cms.listerParDossier(dossierId);
                        }
                    } catch (Exception ignored) {}

                    try {
                        if (session.aLeRole(Role.MEDECIN) && session.peut(Permission.ORDONNANCES_CONSULTER)) {
                            OrdonnanceService os = ctx.getBean(OrdonnanceService.class);
                            if (os != null) ords = os.listerParDossier(dossierId);
                        }
                    } catch (Exception ignored) {}

                    try {
                        SituationFinanciereService sfs = ctx.getBean(SituationFinanciereService.class);
                        if (sfs != null) sf = sfs.obtenirParDossier(dossierId);
                    } catch (Exception ignored) {}

                    try {
                        FactureService fs = ctx.getBean(FactureService.class);
                        if (fs != null && sf != null) {
                            long sfId = sf.id();
                            factures = fs.listerFactures().stream()
                                    .filter(f -> f.situationFinanciereId() != null && f.situationFinanciereId() == sfId)
                                    .toList();
                        }
                    } catch (Exception ignored) {}
                }
                return new PatientDossierSnapshot(d, cons, rdvs, certs, ords, sf, factures);
            }

            @Override
            protected void done() {
                try {
                    appliquerSnapshot(get());
                } catch (Exception ex) {
                    lblMajPied.setText("Erreur de chargement : " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void appliquerSnapshot(PatientDossierSnapshot s) {
        this.dossier = s.dossier();
        this.consultations = s.consultations();
        this.situationFinanciere = s.sf();
        this.facturesPatient = s.factures();
        this.certificatsPatient = s.certs();
        this.ordonnancesPatient = s.ords();

        lblKpiRdv.setText(String.valueOf(s.rdvs().size()));
        lblKpiConsults.setText(String.valueOf(s.consultations().size()));

        BigDecimal totalSoins = s.sf() != null && s.sf().totalActes() != null ? s.sf().totalActes() : BigDecimal.ZERO;
        BigDecimal totalPaye = s.sf() != null && s.sf().totalPaye() != null ? s.sf().totalPaye() : BigDecimal.ZERO;
        BigDecimal reste = s.sf() != null && s.sf().credit() != null ? s.sf().credit() : BigDecimal.ZERO;

        lblKpiSolde.setText(DisplayFormats.formatAmount(reste));
        lblSfTotalSoins.setText(DisplayFormats.formatAmount(totalSoins));
        lblSfTotalPaye.setText(DisplayFormats.formatAmount(totalPaye));
        lblSfReste.setText(DisplayFormats.formatAmount(reste));
        lblSfTotalPied.setText("Total : " + DisplayFormats.formatAmount(totalSoins));
        lblDonutPaye.setText(DisplayFormats.formatAmount(totalPaye));
        lblDonutReste.setText(DisplayFormats.formatAmount(reste));
        lblDonutTotal.setText(DisplayFormats.formatAmount(totalSoins));

        int payeInt = totalPaye.setScale(0, RoundingMode.HALF_UP).intValue();
        int resteInt = reste.setScale(0, RoundingMode.HALF_UP).intValue();
        donutSituation.setSlices(List.of(
                new DonutSlice("Payé", Math.max(0, payeInt), DashboardCharts.NAVY),
                new DonutSlice("Reste dû", Math.max(0, resteInt), DashboardCharts.TEAL)
        ));

        // Notes cliniques
        if (dossier != null) {
            txtNotesCliniques.setText(dossier.getObservationsCliniques() != null ? dossier.getObservationsCliniques() : "");
        } else {
            txtNotesCliniques.setText("");
        }

        // Consultations
        consultModel.setRowCount(0);
        for (Consultation c : s.consultations()) {
            consultModel.addRow(new Object[]{
                    c.getId(),
                    c.getDateConsultation() != null ? c.getDateConsultation().format(FMT_DATETIME) : "—",
                    c.getRdvId() != null ? "#" + c.getRdvId() : "—",
                    c.getStatut(),
                    c.getObservation() != null ? c.getObservation() : "—"
            });
        }

        // RDVs
        rdvModel.setRowCount(0);
        for (RendezVousRow r : s.rdvs()) {
            rdvModel.addRow(new Object[]{
                    "#" + r.getId(),
                    r.getDebut() != null ? r.getDebut().format(FMT_DATETIME) : "—",
                    r.getNomMedecin() != null ? r.getNomMedecin() : "—",
                    r.getMotif() != null ? r.getMotif() : "Consultation",
                    r.getStatut()
            });
        }

        // Certificats
        certModel.setRowCount(0);
        for (CertificatMedicalDTO c : s.certs()) {
            certModel.addRow(new Object[]{
                    c.id(),
                    "#" + c.consultationId(),
                    c.dateEmission() != null ? c.dateEmission().format(FMT_DATE) : "—",
                    c.dateDebut() != null ? c.dateDebut().format(FMT_DATE) : "—",
                    c.dateFin() != null ? c.dateFin().format(FMT_DATE) : "—",
                    c.dureeJours(),
                    c.motif(),
                    c.statut()
            });
        }
        if (!s.certs().isEmpty()) {
            tableCerts.setRowSelectionInterval(0, 0);
            mettreAJourApercuCertificat(s.certs().get(0));
        } else {
            mettreAJourApercuCertificat(null);
        }

        // Ordonnances
        ordModel.setRowCount(0);
        for (OrdonnanceDTO o : s.ords()) {
            ordModel.addRow(new Object[]{
                    o.id(),
                    "#" + o.consultationId(),
                    o.dateOrdonnance() != null ? o.dateOrdonnance().format(FMT_DATE) : "—",
                    o.prescriptions().size(),
                    o.statut()
            });
        }
        if (!s.ords().isEmpty()) {
            tableOrds.setRowSelectionInterval(0, 0);
            mettreAJourApercuOrdonnance(s.ords().get(0));
        } else {
            mettreAJourApercuOrdonnance(null);
        }

        // Factures / Situation financière
        sfFacturesModel.setRowCount(0);
        for (FactureDTO f : s.factures()) {
            sfFacturesModel.addRow(new Object[]{
                    f.dateFacture() != null ? f.dateFacture().format(FMT_DATE) : "—",
                    f.numero() + " (Consultation #" + f.consultationId() + ")",
                    DisplayFormats.formatAmount(f.total()),
                    DisplayFormats.formatAmount(f.totalPaye()),
                    DisplayFormats.formatAmount(f.reste()),
                    f.statutReglement()
            });
        }

        lblMajPied.setText("Dernière mise à jour : " + java.time.LocalDateTime.now().format(FMT_DATETIME));
        if (I18nManager.getLangue() != I18nManager.Langue.FR) {
            I18nManager.translateTree(this);
        }
    }

    private void construireInterface() {
        setLayout(new BorderLayout(0, 8));
        setBackground(new Color(0xEFF6FC));
        setBorder(BorderFactory.createEmptyBorder(10, 18, 8, 18));

        // --- TOP : Barre retour + Bandeau Identité & KPIs + Barre d'onglets pilules (maquette) ---
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);

        JPanel navRow = new JPanel(new BorderLayout(10, 0));
        navRow.setOpaque(false);
        JButton btnRetour = ButtonFactory.create("← Retour aux patients", ButtonStyles.OUTLINED);
        btnRetour.addActionListener(e -> { if (onRetour != null) onRetour.run(); });
        JLabel titrePage = new JLabel("Dossier médical");
        titrePage.setFont(new Font(UiTypography.pageTitle().getFamily(), Font.BOLD, 22));
        titrePage.setForeground(new Color(0x0F3559));
        JButton btnRefresh = ButtonFactory.create("Actualiser", ButtonStyles.SECONDARY);
        btnRefresh.addActionListener(e -> rafraichirDonnees());

        JPanel leftNav = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftNav.setOpaque(false);
        leftNav.add(btnRetour);
        leftNav.add(titrePage);
        navRow.add(leftNav, BorderLayout.WEST);
        navRow.add(btnRefresh, BorderLayout.EAST);

        JPanel headerAndTabs = new JPanel(new BorderLayout(0, 10));
        headerAndTabs.setOpaque(false);
        headerAndTabs.add(creerBandeauPatient(), BorderLayout.NORTH);
        headerAndTabs.add(creerBarreOngletsPilules(), BorderLayout.SOUTH);

        top.add(navRow, BorderLayout.NORTH);
        top.add(headerAndTabs, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        // --- CENTER : Contenu des 6 onglets de la maquette ---
        ongletsContenu.setOpaque(false);
        ongletsContenu.add(creerOngletInformations(), "INFORMATIONS");
        ongletsContenu.add(creerOngletConsultations(), "CONSULTATIONS");
        ongletsContenu.add(creerOngletRdvs(), "RDV");
        ongletsContenu.add(creerOngletCertificats(), "CERTIFICATS");
        ongletsContenu.add(creerOngletOrdonnances(), "ORDONNANCES");
        ongletsContenu.add(creerOngletSituationFinanciere(), "SITUATION_FINANCIERE");
        add(ongletsContenu, BorderLayout.CENTER);
        selectionnerOnglet("SITUATION_FINANCIERE");

        // --- BOTTOM : Bandeau d'information doux (style maquette) ---
        JPanel footBar = new JPanel(new BorderLayout());
        footBar.setBackground(new Color(0xE4F5F8));
        footBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xC5E8EE), 1, true),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)));
        lblMajPied.setFont(UiTypography.caption());
        lblMajPied.setForeground(new Color(0x0F3559));
        footBar.add(lblMajPied, BorderLayout.WEST);
        add(footBar, BorderLayout.SOUTH);
    }

    private JPanel creerBarreOngletsPilules() {
        CardPanel bar = new CardPanel(new GridLayout(1, 6, 8, 0), 8, 6);
        ajouterBoutonOnglet(bar, "INFORMATIONS", "Informations");
        ajouterBoutonOnglet(bar, "CONSULTATIONS", "Consultations");
        ajouterBoutonOnglet(bar, "RDV", "Rendez-vous");
        ajouterBoutonOnglet(bar, "CERTIFICATS", "Certificats");
        ajouterBoutonOnglet(bar, "ORDONNANCES", "Ordonnances");
        ajouterBoutonOnglet(bar, "SITUATION_FINANCIERE", "Situation financière");
        return bar;
    }

    private void ajouterBoutonOnglet(JPanel bar, String cle, String libelle) {
        JButton btn = new JButton(libelle);
        btn.setFont(UiTypography.bold(13));
        btn.setFocusPainted(false);
        btn.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        btn.setContentAreaFilled(false);
        btn.setOpaque(true);
        btn.addActionListener(e -> selectionnerOnglet(cle));
        ongletBoutons.put(cle, btn);
        bar.add(btn);
    }

    private void selectionnerOnglet(String cle) {
        ongletsLayout.show(ongletsContenu, cle);
        ongletBoutons.forEach((k, b) -> {
            boolean actif = k.equals(cle);
            b.setBackground(actif ? new Color(0xE6FAF8) : Color.WHITE);
            b.setForeground(actif ? new Color(0x0E7490) : new Color(0x334155));
            b.setBorder(actif
                    ? BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 0, 3, 0, UiColors.ACCENT),
                            BorderFactory.createEmptyBorder(10, 12, 7, 12))
                    : BorderFactory.createEmptyBorder(10, 12, 10, 12));
        });
    }

    private JPanel creerBandeauPatient() {
        CardPanel card = new CardPanel(new BorderLayout(16, 0), 14, 10);

        // Gauche : Avatar circulaire + Nom + badge Actif + Meta
        JPanel left = new JPanel(new BorderLayout(14, 0));
        left.setOpaque(false);

        JPanel infos = new JPanel();
        infos.setOpaque(false);
        infos.setLayout(new BoxLayout(infos, BoxLayout.Y_AXIS));
        JPanel nomLigne = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        nomLigne.setOpaque(false);
        lblNom.setFont(new Font(UiTypography.pageTitle().getFamily(), Font.BOLD, 20));
        lblNom.setForeground(new Color(0x0F3559));
        JLabel badgeActif = DashboardCharts.pill("Patient Actif", UiColors.ACCENT, Color.WHITE);
        nomLigne.add(lblNom);
        nomLigne.add(badgeActif);

        lblMeta.setFont(UiTypography.caption());
        lblMeta.setForeground(UiColors.SECONDARY);
        infos.add(nomLigne);
        infos.add(Box.createVerticalStrut(4));
        infos.add(lblMeta);

        left.add(avatarPatient, BorderLayout.WEST);
        left.add(infos, BorderLayout.CENTER);

        // Droite : 3 mini-KPIs (RDV, Consultations, Solde dû)
        JPanel kpis = new JPanel(new GridLayout(1, 3, 12, 0));
        kpis.setOpaque(false);
        kpis.add(creerMiniKpi("RDV", lblKpiRdv, new Color(0xEEF6FC), new Color(0x0F3559)));
        kpis.add(creerMiniKpi("Consultations", lblKpiConsults, new Color(0xEEF6FC), new Color(0x0F3559)));
        kpis.add(creerMiniKpi("Solde dû", lblKpiSolde, new Color(0xE6FAF8), new Color(0x0E7490)));

        card.add(left, BorderLayout.CENTER);
        card.add(kpis, BorderLayout.EAST);
        return card;
    }

    private JPanel creerMiniKpi(String label, JLabel valueLabel, Color bg, Color fg) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setBackground(bg);
        p.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        valueLabel.setFont(new Font(UiTypography.body().getFamily(), Font.BOLD, 17));
        valueLabel.setForeground(fg);
        JLabel l = new JLabel(label);
        l.setFont(UiTypography.caption());
        l.setForeground(UiColors.SECONDARY);
        p.add(valueLabel, BorderLayout.NORTH);
        p.add(l, BorderLayout.SOUTH);
        return p;
    }

    private JPanel creerOngletInformations() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(12, 4, 4, 4));

        CardPanel carteId = new CardPanel(new BorderLayout(0, 6), 16, 14);
        JLabel t1 = new JLabel("Identité & Coordonnées du patient");
        t1.setFont(UiTypography.bold(14));
        t1.setForeground(UiColors.PRIMARY);
        carteId.add(t1, BorderLayout.NORTH);
        carteId.add(lblInfoIdentite, BorderLayout.CENTER);

        CardPanel carteNotes = new CardPanel(new BorderLayout(0, 8), 16, 14);
        JLabel t2 = new JLabel("Observations et notes cliniques confidentielles (Médecin)");
        t2.setFont(UiTypography.bold(14));
        t2.setForeground(UiColors.PRIMARY);
        txtNotesCliniques.setLineWrap(true);
        txtNotesCliniques.setWrapStyleWord(true);
        btnEnregistrerNotes.addActionListener(e -> enregistrerNotes());
        JPanel foot = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        foot.setOpaque(false);
        foot.add(btnEnregistrerNotes);
        carteNotes.add(t2, BorderLayout.NORTH);
        carteNotes.add(new JScrollPane(txtNotesCliniques), BorderLayout.CENTER);
        carteNotes.add(foot, BorderLayout.SOUTH);

        p.add(carteId, BorderLayout.NORTH);
        p.add(carteNotes, BorderLayout.CENTER);
        return p;
    }

    private JPanel creerOngletConsultations() {
        consultVueConteneur.setOpaque(false);

        CardPanel cardListe = new CardPanel(new BorderLayout(0, 10), 16, 14);
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Historique des consultations");
        title.setFont(UiTypography.bold(15));
        title.setForeground(UiColors.PRIMARY);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        btnNouvelleConsult.addActionListener(e -> ouvrirNouvelleConsultation());
        btnOuvrirConsult.addActionListener(e -> ouvrirConsultationSelectionnee());
        actions.add(btnNouvelleConsult);
        actions.add(btnOuvrirConsult);
        header.add(title, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);

        tableConsults.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane spConsults = new JScrollPane(tableConsults);
        ma.dentalsoft.ui.components.ModernTableStyler.apply(tableConsults, spConsults);
        cardListe.add(header, BorderLayout.NORTH);
        cardListe.add(spConsults, BorderLayout.CENTER);

        consultDetailHolder.setOpaque(false);
        consultVueConteneur.add(cardListe, "LISTE_CONSULTS");
        consultVueConteneur.add(consultDetailHolder, "DETAIL_CONSULT");
        consultVueLayout.show(consultVueConteneur, "LISTE_CONSULTS");
        return consultVueConteneur;
    }

    private JPanel creerOngletRdvs() {
        CardPanel card = new CardPanel(new BorderLayout(0, 10), 16, 14);
        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        JLabel title = new JLabel("Rendez-vous du patient");
        title.setFont(UiTypography.bold(15));
        title.setForeground(UiColors.PRIMARY);
        btnNouveauRdv.addActionListener(e -> ouvrirNouveauRendezVous());
        header.add(title, BorderLayout.WEST);
        header.add(btnNouveauRdv, BorderLayout.EAST);

        JScrollPane spRdvs = new JScrollPane(tableRdvs);
        ma.dentalsoft.ui.components.ModernTableStyler.apply(tableRdvs, spRdvs);
        card.add(header, BorderLayout.NORTH);
        card.add(spRdvs, BorderLayout.CENTER);
        return card;
    }

    private void ouvrirNouveauRendezVous() {
        if (dossier == null) {
            JOptionPane.showMessageDialog(this, "Aucun dossier médical associé à ce patient.",
                    "Rendez-vous", JOptionPane.WARNING_MESSAGE);
            return;
        }
        RendezVousService rdvService = ApplicationContext.getInstance().getBean(RendezVousService.class);
        if (rdvService == null) {
            JOptionPane.showMessageDialog(this, "Service de rendez-vous indisponible.",
                    "Rendez-vous", JOptionPane.ERROR_MESSAGE);
            return;
        }
        Utilisateur u = session.getUtilisateur();
        Long medecinPreselect = (u != null && session.aLeRole(Role.MEDECIN)) ? u.getIdUtilisateur() : null;
        RendezVousDialog dlg = new RendezVousDialog(
                SwingUtilities.getWindowAncestor(this),
                rdvService,
                medecinPreselect,
                dossier.getId(),
                null,
                null);
        dlg.setVisible(true);
        if (dlg.getRendezVousCree() != null) {
            rafraichirDonnees();
        }
    }

    /** Onglet Certificats — 2 colonnes fidèles à la maquette « certificat medical.png » (liste + aperçu papier + Imprimer). */
    private JPanel creerOngletCertificats() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        // Colonne gauche (56%) : Liste des certificats + bouton Délivrer / Gérer
        CardPanel left = new CardPanel(new BorderLayout(0, 10), 16, 14);
        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        JLabel title = new JLabel("Certificats médicaux délivrés");
        title.setFont(UiTypography.bold(15));
        title.setForeground(UiColors.PRIMARY);
        btnGererCert.addActionListener(e -> ouvrirDocumentSurConsultationCloturee(true));
        header.add(title, BorderLayout.WEST);
        header.add(btnGererCert, BorderLayout.EAST);

        tableCerts.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableCerts.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = tableCerts.getSelectedRow();
                if (row >= 0 && row < certificatsPatient.size()) {
                    mettreAJourApercuCertificat(certificatsPatient.get(row));
                }
            }
        });
        JScrollPane spCerts = new JScrollPane(tableCerts);
        ma.dentalsoft.ui.components.ModernTableStyler.apply(tableCerts, spCerts);
        JLabel noteRegle = new JLabel("Cliquez sur un certificat pour prévisualiser et imprimer. Création réservée aux consultations clôturées.");
        noteRegle.setFont(UiTypography.caption());
        noteRegle.setForeground(UiColors.SECONDARY);
        left.add(header, BorderLayout.NORTH);
        left.add(spCerts, BorderLayout.CENTER);
        left.add(noteRegle, BorderLayout.SOUTH);

        // Colonne droite (44%) : Aperçu papier du certificat + Signer + PDF + Imprimer
        CardPanel right = new CardPanel(new BorderLayout(0, 10), 16, 14);
        JPanel headPreview = new JPanel(new BorderLayout(6, 0));
        headPreview.setOpaque(false);
        JLabel titlePreview = new JLabel("Aperçu du certificat");
        titlePreview.setFont(UiTypography.bold(15));
        titlePreview.setForeground(UiColors.PRIMARY);

        JButton btnSignerCert = new ma.dentalsoft.ui.components.PillButton("✍ Signer", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnSignerCert.addActionListener(e -> ouvrirSignaturePad());
        JButton btnPdfCert = new ma.dentalsoft.ui.components.PillButton("⬇ PDF", ma.dentalsoft.ui.components.PillButton.Style.NAVY_PRIMARY);
        btnPdfCert.addActionListener(e -> exporterPdf(apercuCertificat, "Certificat_Medical"));
        JButton btnImprimerCert = new ma.dentalsoft.ui.components.PillButton("Imprimer", ma.dentalsoft.ui.components.PillButton.Style.TEAL_PRIMARY);
        btnImprimerCert.addActionListener(e -> imprimerDocument(apercuCertificat, "Certificat médical"));

        JPanel actionsPreviewCert = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        actionsPreviewCert.setOpaque(false);
        for (JButton b : new JButton[]{btnSignerCert, btnPdfCert, btnImprimerCert}) {
            b.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            actionsPreviewCert.add(b);
        }
        headPreview.add(titlePreview, BorderLayout.WEST);
        headPreview.add(actionsPreviewCert, BorderLayout.EAST);

        JScrollPane spPreview = new JScrollPane(apercuCertificat);
        spPreview.setBorder(BorderFactory.createLineBorder(new Color(0x7DD3FC), 2, true));
        spPreview.getViewport().setBackground(Color.WHITE);
        right.add(headPreview, BorderLayout.NORTH);
        right.add(spPreview, BorderLayout.CENTER);

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.gridy = 0;
        g.weighty = 1.0;
        g.gridx = 0; g.weightx = 0.56; g.insets = new Insets(0, 0, 0, 12);
        root.add(left, g);
        g.gridx = 1; g.weightx = 0.44; g.insets = new Insets(0, 0, 0, 0);
        root.add(right, g);
        return root;
    }

    /** Onglet Ordonnances — 2 colonnes fidèles à la maquette « ordonnance.png » (liste + conseils + aperçu papier + Imprimer). */
    private JPanel creerOngletOrdonnances() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        // Colonne gauche (56%) : Liste des ordonnances + Conseils et recommandations
        CardPanel left = new CardPanel(new BorderLayout(0, 10), 16, 14);
        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        JLabel title = new JLabel("Ordonnances médicales");
        title.setFont(UiTypography.bold(15));
        title.setForeground(UiColors.PRIMARY);
        btnGererOrd.addActionListener(e -> ouvrirDocumentSurConsultationCloturee(false));
        header.add(title, BorderLayout.WEST);
        header.add(btnGererOrd, BorderLayout.EAST);

        tableOrds.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableOrds.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = tableOrds.getSelectedRow();
                if (row >= 0 && row < ordonnancesPatient.size()) {
                    mettreAJourApercuOrdonnance(ordonnancesPatient.get(row));
                }
            }
        });
        JScrollPane spOrds = new JScrollPane(tableOrds);
        ma.dentalsoft.ui.components.ModernTableStyler.apply(tableOrds, spOrds);

        // Bloc Conseils et recommandations (comme sur la maquette ordonnance.png)
        JPanel blocConseils = new JPanel(new BorderLayout(0, 6));
        blocConseils.setOpaque(false);
        JLabel lblConseils = new JLabel("Conseils et recommandations (affichés sur l'aperçu)");
        lblConseils.setFont(UiTypography.bold(12));
        lblConseils.setForeground(UiColors.PRIMARY);
        txtConseilsOrdonnance.setLineWrap(true);
        txtConseilsOrdonnance.setWrapStyleWord(true);
        txtConseilsOrdonnance.setFont(UiTypography.body());
        txtConseilsOrdonnance.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void sync() {
                int r = tableOrds.getSelectedRow();
                OrdonnanceDTO sel = (r >= 0 && r < ordonnancesPatient.size()) ? ordonnancesPatient.get(r) : null;
                mettreAJourApercuOrdonnance(sel);
            }
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { sync(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { sync(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { sync(); }
        });
        blocConseils.add(lblConseils, BorderLayout.NORTH);
        blocConseils.add(new JScrollPane(txtConseilsOrdonnance), BorderLayout.CENTER);

        left.add(header, BorderLayout.NORTH);
        left.add(spOrds, BorderLayout.CENTER);
        left.add(blocConseils, BorderLayout.SOUTH);

        // Colonne droite (44%) : Aperçu papier de l'ordonnance + Signer + PDF + Imprimer
        CardPanel right = new CardPanel(new BorderLayout(0, 10), 16, 14);
        JPanel headPreview = new JPanel(new BorderLayout(6, 0));
        headPreview.setOpaque(false);
        JLabel titlePreview = new JLabel("Aperçu de l'ordonnance");
        titlePreview.setFont(UiTypography.bold(15));
        titlePreview.setForeground(UiColors.PRIMARY);

        JButton btnSignerOrd = new ma.dentalsoft.ui.components.PillButton("✍ Signer", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnSignerOrd.addActionListener(e -> ouvrirSignaturePad());
        JButton btnPdfOrd = new ma.dentalsoft.ui.components.PillButton("⬇ PDF", ma.dentalsoft.ui.components.PillButton.Style.NAVY_PRIMARY);
        btnPdfOrd.addActionListener(e -> exporterPdf(apercuOrdonnance, "Ordonnance"));
        JButton btnImprimerOrd = new ma.dentalsoft.ui.components.PillButton("Imprimer", ma.dentalsoft.ui.components.PillButton.Style.TEAL_PRIMARY);
        btnImprimerOrd.addActionListener(e -> imprimerDocument(apercuOrdonnance, "Ordonnance médicale"));

        JPanel actionsPreviewOrd = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        actionsPreviewOrd.setOpaque(false);
        for (JButton b : new JButton[]{btnSignerOrd, btnPdfOrd, btnImprimerOrd}) {
            b.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            actionsPreviewOrd.add(b);
        }
        headPreview.add(titlePreview, BorderLayout.WEST);
        headPreview.add(actionsPreviewOrd, BorderLayout.EAST);

        JScrollPane spPreview = new JScrollPane(apercuOrdonnance);
        spPreview.setBorder(BorderFactory.createLineBorder(new Color(0x7DD3FC), 2, true));
        spPreview.getViewport().setBackground(Color.WHITE);
        right.add(headPreview, BorderLayout.NORTH);
        right.add(spPreview, BorderLayout.CENTER);

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.gridy = 0;
        g.weighty = 1.0;
        g.gridx = 0; g.weightx = 0.56; g.insets = new Insets(0, 0, 0, 12);
        root.add(left, g);
        g.gridx = 1; g.weightx = 0.44; g.insets = new Insets(0, 0, 0, 0);
        root.add(right, g);
        return root;
    }

    private static javax.swing.JEditorPane creerFeuilleApercu() {
        javax.swing.JEditorPane pane = new javax.swing.JEditorPane("text/html", "");
        pane.setEditable(false);
        pane.setBackground(Color.WHITE);
        pane.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        return pane;
    }

    private void mettreAJourApercuOrdonnance(OrdonnanceDTO ord) {
        String nomPatient = patient != null ? esc(patient.nomComplet()) : "—";
        String numPat = patient != null ? String.format("PAT-%05d", patient.id()) : "—";
        String medecin = session.getUtilisateur() != null ? esc(session.getUtilisateur().getNomComplet()) : "Dr. Médecin";
        String date = (ord != null && ord.dateOrdonnance() != null)
                ? ord.dateOrdonnance().format(FMT_DATE)
                : java.time.LocalDate.now().format(FMT_DATE);

        StringBuilder medsHtml = new StringBuilder();
        if (ord == null || ord.prescriptions().isEmpty()) {
            medsHtml.append("<p style='color:#64748B;font-style:italic;'>Sélectionnez une ordonnance dans la liste ou créez-en une depuis une consultation clôturée.</p>");
        } else {
            medsHtml.append("<ul style='margin:6px 0 10px 16px;padding:0;'>");
            for (ma.dentalsoft.dto.PrescriptionDTO pr : ord.prescriptions()) {
                medsHtml.append("<li style='margin-bottom:8px;'><b>")
                        .append(esc(pr.nomMedicament())).append(" ")
                        .append(esc(pr.dosage() != null ? pr.dosage() : "")).append("</b>")
                        .append(pr.forme() != null && !pr.forme().isBlank() ? " (" + esc(pr.forme()) + ")" : "")
                        .append("<br><span style='color:#334155;'>")
                        .append(esc(pr.posologie() != null ? pr.posologie() : "Selon prescription"))
                        .append(" · ").append(pr.dureeJours()).append(" jours · Qté : ").append(pr.quantite())
                        .append("</span>");
                if (pr.instructions() != null && !pr.instructions().isBlank()) {
                    medsHtml.append("<br><span style='color:#0E7490;font-size:10px;'>")
                            .append(esc(pr.instructions())).append("</span>");
                }
                medsHtml.append("</li>");
            }
            medsHtml.append("</ul>");
        }

        String conseils = esc(txtConseilsOrdonnance.getText()).replace("\n", "<br>");
        String html = "<html><body style='font-family:Segoe UI,sans-serif;font-size:11px;color:#0F172A;'>"
                + "<div style='border-bottom:2px solid #0D9488;padding-bottom:8px;margin-bottom:10px;'>"
                + "<table width='100%'><tr>"
                + "<td><b style='font-size:16px;color:#0F3559;'>DentalSoft</b><br>"
                + "<span style='font-size:10px;color:#64748B;'>Cabinet dentaire YOU SMILE · Casablanca</span></td>"
                + "<td align='right'><b style='color:#0D9488;font-size:12px;'>ORDONNANCE MÉDICALE</b><br>"
                + "<span style='font-size:10px;color:#64748B;'>Date : " + date + "</span></td>"
                + "</tr></table></div>"
                + "<div style='background:#F0F9FF;padding:8px 10px;margin-bottom:10px;'>"
                + "<b>Patient :</b> " + nomPatient + " &nbsp;&nbsp; <b>N° :</b> " + numPat
                + "</div>"
                + "<b style='color:#0F3559;'>Médicaments prescrits :</b>"
                + medsHtml
                + "<div style='background:#F8FAFC;border-left:3px solid #0D9488;padding:6px 10px;margin-top:8px;'>"
                + "<b style='color:#0F3559;'>Conseils &amp; recommandations :</b><br>" + conseils
                + "</div>"
                + "<div style='margin-top:16px;text-align:right;'>"
                + "<span style='color:#64748B;font-size:10px;'>Signature &amp; cachet du praticien</span><br>"
                + blocSignatureHtml()
                + "<b style='color:#0F3559;font-size:12px;'>" + medecin + "</b>"
                + "</div></body></html>";
        apercuOrdonnance.setText(html);
        apercuOrdonnance.setCaretPosition(0);
    }

    private void mettreAJourApercuCertificat(CertificatMedicalDTO cert) {
        String nomPatient = patient != null ? esc(patient.nomComplet()) : "—";
        String medecin = session.getUtilisateur() != null ? esc(session.getUtilisateur().getNomComplet()) : "Dr. Médecin";
        String dateEm = (cert != null && cert.dateEmission() != null)
                ? cert.dateEmission().format(FMT_DATE)
                : java.time.LocalDate.now().format(FMT_DATE);

        String corps;
        if (cert == null) {
            corps = "<p style='color:#64748B;font-style:italic;margin:16px 0;'>"
                    + "Sélectionnez un certificat dans la liste ou délivrez-en un nouveau depuis une consultation clôturée."
                    + "</p>";
        } else {
            String du = cert.dateDebut() != null ? cert.dateDebut().format(FMT_DATE) : "—";
            String au = cert.dateFin() != null ? cert.dateFin().format(FMT_DATE) : "—";
            corps = "<p style='line-height:1.55;margin:10px 0;'>Je soussigné(e), <b>" + medecin
                    + "</b>, chirurgien-dentiste au Cabinet YOU SMILE, certifie que le/la patient(e) <b>"
                    + nomPatient + "</b> a bénéficié de soins dentaires nécessitant un repos médical :</p>"
                    + "<div style='background:#E0F7FA;padding:8px 12px;margin:10px 0;text-align:center;'>"
                    + "<b style='color:#0E7490;font-size:12px;'>Du " + du + " au " + au
                    + " (" + cert.dureeJours() + " jour" + (cert.dureeJours() > 1 ? "s" : "") + ")</b>"
                    + "</div>"
                    + "<p><b>Motif :</b> " + esc(cert.motif() != null ? cert.motif() : "Soins dentaires") + "</p>"
                    + (cert.noteMedecin() != null && !cert.noteMedecin().isBlank()
                            ? "<p><b>Observations :</b> " + esc(cert.noteMedecin()) + "</p>" : "")
                    + "<p style='color:#475569;font-size:10px;margin-top:8px;'>Certificat délivré en main propre à l'intéressé(e) pour faire valoir ce que de droit.</p>";
        }

        String html = "<html><body style='font-family:Segoe UI,sans-serif;font-size:11px;color:#0F172A;'>"
                + "<div style='border-bottom:2px solid #0D9488;padding-bottom:8px;margin-bottom:10px;'>"
                + "<table width='100%'><tr>"
                + "<td><b style='font-size:16px;color:#0F3559;'>DentalSoft</b><br>"
                + "<span style='font-size:10px;color:#64748B;'>Cabinet dentaire YOU SMILE · Casablanca</span></td>"
                + "<td align='right'><span style='font-size:10px;color:#64748B;'>Casablanca, le " + dateEm + "</span></td>"
                + "</tr></table></div>"
                + "<div style='text-align:center;margin:8px 0 12px 0;'>"
                + "<b style='font-size:15px;color:#0F3559;letter-spacing:1px;'>CERTIFICAT MÉDICAL</b>"
                + "</div>"
                + corps
                + "<div style='margin-top:16px;text-align:right;'>"
                + "<span style='color:#64748B;font-size:10px;'>Signature &amp; cachet du médecin</span><br>"
                + blocSignatureHtml()
                + "<b style='color:#0F3559;font-size:12px;'>" + medecin + "</b>"
                + "</div></body></html>";
        apercuCertificat.setText(html);
        apercuCertificat.setCaretPosition(0);
    }

    private String blocSignatureHtml() {
        java.io.File sig = resoudreFichierSignature();
        if (sig != null && sig.exists()) {
            String uri = sig.toURI().toString() + "?v=" + signatureVersion;
            return "<img src='" + uri + "' width='155' height='58'/><br>";
        }
        return "<div style='height:28px;'></div>";
    }

    private java.io.File resoudreFichierSignature() {
        if (fichierSignature != null && fichierSignature.exists()) {
            return fichierSignature;
        }
        String login = session.getUtilisateur() != null ? session.getUtilisateur().getLogin() : "praticien";
        java.io.File defaut = ma.dentalsoft.ui.components.SignaturePadDialog.fichierParDefaut(login);
        if (defaut.exists()) {
            fichierSignature = defaut;
            return defaut;
        }
        return null;
    }

    private void ouvrirSignaturePad() {
        String login = session.getUtilisateur() != null ? session.getUtilisateur().getLogin() : "praticien";
        ma.dentalsoft.ui.components.SignaturePadDialog dlg =
                new ma.dentalsoft.ui.components.SignaturePadDialog(SwingUtilities.getWindowAncestor(this), login);
        dlg.setVisible(true);
        if (dlg.isValidee() && dlg.getFichierSignature() != null) {
            fichierSignature = dlg.getFichierSignature();
            signatureVersion = System.currentTimeMillis();
            int rOrd = tableOrds.getSelectedRow();
            mettreAJourApercuOrdonnance(rOrd >= 0 && rOrd < ordonnancesPatient.size() ? ordonnancesPatient.get(rOrd) : null);
            int rCert = tableCerts.getSelectedRow();
            mettreAJourApercuCertificat(rCert >= 0 && rCert < certificatsPatient.size() ? certificatsPatient.get(rCert) : null);
        }
    }

    private void exporterPdf(javax.swing.JEditorPane pane, String prefixe) {
        String nomPat = patient != null ? patient.nomComplet().replaceAll("[^a-zA-Z0-9_-]", "_") : "Patient";
        String date = java.time.LocalDate.now().toString();
        javax.swing.JFileChooser chooser = new javax.swing.JFileChooser();
        chooser.setDialogTitle("Enregistrer en PDF");
        chooser.setSelectedFile(new java.io.File(prefixe + "_" + nomPat + "_" + date + ".pdf"));
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Fichier PDF (*.pdf)", "pdf"));
        if (chooser.showSaveDialog(this) != javax.swing.JFileChooser.APPROVE_OPTION) {
            return;
        }
        java.io.File cible = chooser.getSelectedFile();
        if (!cible.getName().toLowerCase().endsWith(".pdf")) {
            cible = new java.io.File(cible.getAbsolutePath() + ".pdf");
        }
        try {
            ma.dentalsoft.ui.util.DocumentMedicalPdfExporter.exporterVersPdf(pane, cible);
            int choix = JOptionPane.showConfirmDialog(
                    this,
                    "PDF enregistré avec succès :\n" + cible.getAbsolutePath() + "\n\nVoulez-vous l'ouvrir maintenant ?",
                    "Export PDF", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
            if (choix == JOptionPane.YES_OPTION && java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(cible);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Erreur lors de la génération du PDF : " + ex.getMessage(),
                    "Export PDF", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void imprimerDocument(javax.swing.JEditorPane pane, String titre) {
        try {
            boolean ok = pane.print();
            if (ok) {
                JOptionPane.showMessageDialog(this, titre + " envoyé à l'imprimante.", "Impression", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur d'impression : " + ex.getMessage(), "Impression", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Onglet Situation financière — fidèle à la maquette « Dossier médical – Situation financière.png ». */
    private JPanel creerOngletSituationFinanciere() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.gridy = 0;
        g.weighty = 1.0;

        // Gauche (68%) : Résumé financier (3 KPIs) + Historique des factures & paiements
        CardPanel left = new CardPanel(new BorderLayout(0, 14), 18, 16);

        JPanel resumeWrap = new JPanel(new BorderLayout(0, 10));
        resumeWrap.setOpaque(false);
        JLabel lblRes = new JLabel("Résumé financier");
        lblRes.setFont(UiTypography.bold(15));
        lblRes.setForeground(UiColors.PRIMARY);

        JPanel kpiRow = new JPanel(new GridLayout(1, 3, 12, 0));
        kpiRow.setOpaque(false);
        kpiRow.add(creerKpiFinancier("Total des soins", lblSfTotalSoins, new Color(0xEEF4FA), UiColors.PRIMARY));
        kpiRow.add(creerKpiFinancier("Total payé", lblSfTotalPaye, new Color(0xE8FBF4), new Color(0x0F766E)));
        kpiRow.add(creerKpiFinancier("Reste à payer", lblSfReste, new Color(0xDDF6F8), new Color(0x0E7490)));
        resumeWrap.add(lblRes, BorderLayout.NORTH);
        resumeWrap.add(kpiRow, BorderLayout.CENTER);

        JPanel histWrap = new JPanel(new BorderLayout(0, 8));
        histWrap.setOpaque(false);
        JLabel lblHist = new JLabel("Historique des factures & paiements");
        lblHist.setFont(UiTypography.bold(15));
        lblHist.setForeground(UiColors.PRIMARY);
        JScrollPane spSf = new JScrollPane(tableSfFactures);
        ma.dentalsoft.ui.components.ModernTableStyler.apply(tableSfFactures, spSf);
        lblSfTotalPied.setFont(UiTypography.bold(14));
        lblSfTotalPied.setForeground(UiColors.PRIMARY);
        histWrap.add(lblHist, BorderLayout.NORTH);
        histWrap.add(spSf, BorderLayout.CENTER);
        histWrap.add(lblSfTotalPied, BorderLayout.SOUTH);

        left.add(resumeWrap, BorderLayout.NORTH);
        left.add(histWrap, BorderLayout.CENTER);

        // Droite (32%) : Boutons pilules d'action Caisse + Carte Donut "État de la situation"
        JPanel right = new JPanel(new BorderLayout(0, 12));
        right.setOpaque(false);

        CardPanel actionsCard = new CardPanel(new GridLayout(3, 1, 0, 10), 14, 14);
        JButton btnPaiement = new ma.dentalsoft.ui.components.PillButton("Ajouter un paiement +", ma.dentalsoft.ui.components.PillButton.Style.NAVY_PRIMARY);
        btnPaiement.addActionListener(e -> { if (onNavigate != null) onNavigate.accept("CAISSE"); });
        JButton btnFacture = new ma.dentalsoft.ui.components.PillButton("Générer une facture", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnFacture.addActionListener(e -> { if (onNavigate != null) onNavigate.accept("CAISSE"); });
        JButton btnRecu = new ma.dentalsoft.ui.components.PillButton("Imprimer un reçu", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnRecu.addActionListener(e -> { if (onNavigate != null) onNavigate.accept("CAISSE"); });
        actionsCard.add(btnPaiement);
        actionsCard.add(btnFacture);
        actionsCard.add(btnRecu);

        CardPanel donutCard = new CardPanel(new BorderLayout(0, 8), 14, 14);
        JLabel lblEtat = new JLabel("État de la situation");
        lblEtat.setFont(UiTypography.bold(14));
        lblEtat.setForeground(UiColors.PRIMARY);

        JPanel leg = new JPanel(new GridLayout(3, 2, 6, 4));
        leg.setOpaque(false);
        leg.add(new JLabel("● Payé"));
        leg.add(lblDonutPaye);
        leg.add(new JLabel("● Reste dû"));
        leg.add(lblDonutReste);
        leg.add(new JLabel("Total"));
        leg.add(lblDonutTotal);
        lblDonutPaye.setFont(UiTypography.bold(12));
        lblDonutReste.setFont(UiTypography.bold(12));
        lblDonutTotal.setFont(UiTypography.bold(12));

        donutCard.add(lblEtat, BorderLayout.NORTH);
        donutCard.add(donutSituation, BorderLayout.CENTER);
        donutCard.add(leg, BorderLayout.SOUTH);

        right.add(actionsCard, BorderLayout.NORTH);
        right.add(donutCard, BorderLayout.CENTER);

        g.gridx = 0; g.weightx = 0.68; g.insets = new Insets(0, 0, 0, 14);
        root.add(left, g);
        g.gridx = 1; g.weightx = 0.32; g.insets = new Insets(0, 0, 0, 0);
        root.add(right, g);
        return root;
    }

    private JPanel creerKpiFinancier(String titre, JLabel val, Color bg, Color fg) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(bg);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xD8E7F0), 1, true),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        JLabel t = new JLabel(titre);
        t.setFont(UiTypography.caption());
        t.setForeground(UiColors.SECONDARY);
        val.setFont(new Font(UiTypography.body().getFamily(), Font.BOLD, 20));
        val.setForeground(fg);
        p.add(t, BorderLayout.NORTH);
        p.add(val, BorderLayout.CENTER);
        return p;
    }

    private void enregistrerNotes() {
        if (dossier == null || patient == null) return;
        Utilisateur u = session.getUtilisateur();
        if (u == null) return;
        btnEnregistrerNotes.setEnabled(false);
        String notes = txtNotesCliniques.getText();
        new SwingWorker<DossierMedical, Void>() {
            @Override
            protected DossierMedical doInBackground() throws Exception {
                return ApplicationContext.getInstance().getDossierMedicalService()
                        .enregistrerNotes(dossier.getId(), patient.id(), notes, u.getIdUtilisateur());
            }

            @Override
            protected void done() {
                btnEnregistrerNotes.setEnabled(true);
                try {
                    dossier = get();
                    JOptionPane.showMessageDialog(PatientDetailPanel.this,
                            "Notes cliniques enregistrées.", "Dossier médical", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(PatientDetailPanel.this, ex.getMessage(),
                            "Dossier médical", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void ouvrirNouvelleConsultation() {
        if (dossier == null) {
            JOptionPane.showMessageDialog(this, "Aucun dossier médical trouvé pour ce patient.");
            return;
        }
        Utilisateur u = session.getUtilisateur();
        if (u == null) return;
        try {
            afficherConsultationInline(new ConsultationPanel(dossier.getId(), u.getIdUtilisateur(), null));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Consultation", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ouvrirConsultationSelectionnee() {
        int row = tableConsults.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une consultation dans la liste.");
            return;
        }
        Long id = (Long) consultModel.getValueAt(tableConsults.convertRowIndexToModel(row), 0);
        try {
            afficherConsultationInline(new ConsultationPanel(id));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Consultation", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void afficherConsultationInline(ConsultationPanel cp) {
        consultDetailHolder.removeAll();
        JPanel topBack = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        topBack.setOpaque(false);
        JButton btnBack = ButtonFactory.create("← Retour aux consultations du dossier", ButtonStyles.OUTLINED);
        btnBack.addActionListener(e -> {
            consultVueLayout.show(consultVueConteneur, "LISTE_CONSULTS");
            rafraichirDonnees();
        });
        topBack.add(btnBack);
        consultDetailHolder.add(topBack, BorderLayout.NORTH);
        consultDetailHolder.add(cp, BorderLayout.CENTER);
        consultDetailHolder.revalidate();
        consultDetailHolder.repaint();
        consultVueLayout.show(consultVueConteneur, "DETAIL_CONSULT");
    }

    private void ouvrirDocumentSurConsultationCloturee(boolean certificat) {
        Consultation cloturee = consultations.stream()
                .filter(c -> "TERMINEE".equals(c.getStatut()) || "CLOTURE".equals(c.getStatut()))
                .findFirst().orElse(null);
        if (cloturee == null) {
            JOptionPane.showMessageDialog(this,
                    "Aucune consultation clôturée pour ce patient.\n"
                            + "Clôturez d'abord une consultation dans l'onglet « Consultations » avant de rédiger "
                            + (certificat ? "un certificat médical." : "une ordonnance."),
                    "Clôture requise", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            if (certificat) {
                new CertificatMedicalDialog(SwingUtilities.getWindowAncestor(this),
                        cloturee.getId(), cloturee.getDossierId(), cloturee.getStatut()).setVisible(true);
            } else {
                new OrdonnanceDialog(SwingUtilities.getWindowAncestor(this),
                        cloturee.getId(), cloturee.getDossierId(), cloturee.getStatut()).setVisible(true);
            }
            rafraichirDonnees();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Document médical", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static DefaultTableModel nonEditableModel(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private static String initiales(String nom) {
        if (nom == null || nom.isBlank()) return "PT";
        String[] parts = nom.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
    }

    private record PatientDossierSnapshot(
            DossierMedical dossier,
            List<Consultation> consultations,
            List<RendezVousRow> rdvs,
            List<CertificatMedicalDTO> certs,
            List<OrdonnanceDTO> ords,
            SituationFinanciereDTO sf,
            List<FactureDTO> factures
    ) {}
}
