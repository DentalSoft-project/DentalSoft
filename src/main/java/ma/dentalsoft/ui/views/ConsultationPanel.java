package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.domain.Intervention;
import ma.dentalsoft.security.SessionManager;
import ma.dentalsoft.ui.controllers.CatalogueActesController;
import ma.dentalsoft.ui.controllers.ConsultationController;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.forms.FormFieldPanel;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTheme;
import ma.dentalsoft.ui.theme.UiTypography;
import ma.dentalsoft.ui.views.dashboard.DashboardCharts;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;

public class ConsultationPanel extends JPanel {
    private final ConsultationController service;
    private final CatalogueActesController catalogueActesService;
    private Consultation consultationCourante;

    private JComboBox<Acte> cmbActe;
    private JTextField txtDent;
    private JTextField txtQuantite;
    private JTextField txtPrix;
    private JTextArea txtObservation;
    private DefaultTableModel interventionsModel;
    private JTable tableInterventions;
    private JButton btnModifierIntervention;
    private JButton btnSupprimerIntervention;
    private JLabel lblTotalRecap;
    private JLabel lblMetaRecap;
    private JLabel lblStatut;
    private JLabel lblConsultation;
    private JLabel lblTotal;
    private JLabel lblNombreActes;
    private JLabel lblRdv;
    private JButton btnSuspendre;
    private JButton btnReprendre;
    private JButton btnTerminer;
    private JButton btnAnnuler;
    private JButton btnOrdonnance;
    private JButton btnCertificat;
    private JButton btnEnregistrerObservation;
    private JButton btnAjouter;
    private ma.dentalsoft.ui.components.SchemaDentairePanel schemaDentaire;
    private JLabel lblDentSelectionneeTitre;
    private JLabel lblDentSelectionneeNom;
    private List<Intervention> interventionsCourantes = List.of();
    private BigDecimal totalCourant = BigDecimal.ZERO;
    private boolean operationEnCours;

    private record ConsultationData(
            Consultation consultation,
            List<Intervention> interventions,
            BigDecimal total,
            List<Acte> actes
    ) {
    }

    public ConsultationPanel(Long dossierId, Long medecinId, Long rdvId) throws SQLException {
        this(dossierId, medecinId, rdvId, null);
    }

    public ConsultationPanel(Long consultationId) throws SQLException {
        this(null, null, null, consultationId);
    }

    private ConsultationPanel(Long dossierId, Long medecinId, Long rdvId, Long consultationId)
            throws SQLException {
        UiTheme.install();
        service = new ConsultationController();
        catalogueActesService = new CatalogueActesController();

        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        setOpaque(false);

        add(creerEnTete(), BorderLayout.NORTH);
        add(creerContenu(), BorderLayout.CENTER);

        initialiserConsultation(consultationId, dossierId, medecinId, rdvId);
    }

    private JPanel creerEnTete() {
        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);

        lblStatut = creerBadge("EN COURS", UiColors.SUCCESS);
        lblConsultation = new JLabel("Consultation");
        lblConsultation.setFont(UiTypography.bold(16));
        lblConsultation.setForeground(UiColors.PRIMARY);

        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        gauche.setOpaque(false);
        gauche.add(lblConsultation);
        gauche.add(lblStatut);

        // Tous les boutons (Cycle de vie + Historique/Ordonnance/Certificat) sur UNE seule barre compacte
        btnSuspendre = new ma.dentalsoft.ui.components.PillButton("⏸ Suspendre", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnSuspendre.addActionListener(event -> suspendreConsultation());

        btnReprendre = new ma.dentalsoft.ui.components.PillButton("▶ Reprendre", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnReprendre.setEnabled(false);
        btnReprendre.addActionListener(event -> reprendreConsultation());

        btnTerminer = new ma.dentalsoft.ui.components.PillButton("✓ Clôturer", ma.dentalsoft.ui.components.PillButton.Style.NAVY_PRIMARY);
        btnTerminer.addActionListener(event -> terminerConsultation());

        btnAnnuler = new ma.dentalsoft.ui.components.PillButton("✕ Annuler", ma.dentalsoft.ui.components.PillButton.Style.DANGER_SOFT);
        btnAnnuler.addActionListener(event -> annulerConsultation());

        JButton btnAntecedents = new ma.dentalsoft.ui.components.PillButton("Antécédents/Allergies", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnAntecedents.setToolTipText("Consulter ou mettre à jour les antécédents médicaux et allergies du patient");
        btnAntecedents.addActionListener(event -> ouvrirAntecedentsAllergies());

        JButton btnHistorique = new ma.dentalsoft.ui.components.PillButton("Historique", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnHistorique.addActionListener(event -> ouvrirHistorique());

        btnOrdonnance = new ma.dentalsoft.ui.components.PillButton("Ordonnance", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnOrdonnance.setToolTipText("Disponible uniquement après clôture de la consultation");
        btnOrdonnance.setEnabled(false);
        btnOrdonnance.addActionListener(event -> ouvrirOrdonnances());

        btnCertificat = new ma.dentalsoft.ui.components.PillButton("Certificat", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnCertificat.setToolTipText("Disponible uniquement après clôture de la consultation");
        btnCertificat.setEnabled(false);
        btnCertificat.addActionListener(event -> ouvrirCertificats());

        JPanel droite = new JPanel(new ma.dentalsoft.ui.components.WrapLayout(FlowLayout.LEFT, 6, 4));
        droite.setOpaque(false);
        for (JButton b : new JButton[]{btnSuspendre, btnReprendre, btnTerminer, btnAnnuler, btnAntecedents, btnHistorique, btnOrdonnance, btnCertificat}) {
            b.setBorder(BorderFactory.createEmptyBorder(5, 11, 5, 11));
            droite.add(b);
        }

        header.add(gauche, BorderLayout.NORTH);
        header.add(droite, BorderLayout.CENTER);
        return header;
    }

    private JPanel creerContenu() {
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);

        lblRdv = new JLabel("RDV —");
        lblNombreActes = new JLabel("0");
        lblTotal = new JLabel(ma.dentalsoft.shared.formatting.DisplayFormats.formatAmount(BigDecimal.ZERO));

        // Partie supérieure : Schéma dentaire interactif (gauche 50%) + Détails du soin (droite 50%)
        CardPanel carteSchema = new CardPanel(new BorderLayout(0, 6), 14, 10);
        JPanel enteteSchema = new JPanel(new BorderLayout(0, 4));
        enteteSchema.setOpaque(false);
        JLabel titreSchema = new JLabel("Schéma dentaire (clic = sélection multiple)");
        titreSchema.setFont(UiTypography.bold(13));
        titreSchema.setForeground(new Color(0x0F3559));

        JPanel raccourcisDents = new JPanel(new ma.dentalsoft.ui.components.WrapLayout(FlowLayout.LEFT, 4, 2));
        raccourcisDents.setOpaque(false);
        JButton btnSup = new ma.dentalsoft.ui.components.PillButton("Arcade sup.", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        JButton btnInf = new ma.dentalsoft.ui.components.PillButton("Arcade inf.", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        JButton btnTout = new ma.dentalsoft.ui.components.PillButton("Toutes", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        JButton btnEff = new ma.dentalsoft.ui.components.PillButton("Effacer", ma.dentalsoft.ui.components.PillButton.Style.DANGER_SOFT);
        for (JButton b : new JButton[]{btnSup, btnInf, btnTout, btnEff}) {
            b.setFont(UiTypography.caption());
            b.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
            raccourcisDents.add(b);
        }
        enteteSchema.add(titreSchema, BorderLayout.NORTH);
        enteteSchema.add(raccourcisDents, BorderLayout.SOUTH);

        schemaDentaire = new ma.dentalsoft.ui.components.SchemaDentairePanel();
        btnSup.addActionListener(e -> schemaDentaire.selectionnerArcadeSup());
        btnInf.addActionListener(e -> schemaDentaire.selectionnerArcadeInf());
        btnTout.addActionListener(e -> schemaDentaire.selectionnerTout());
        btnEff.addActionListener(e -> schemaDentaire.effacerSelection());

        carteSchema.add(enteteSchema, BorderLayout.NORTH);
        carteSchema.add(schemaDentaire, BorderLayout.CENTER);

        CardPanel formulaire = creerFormulaire();
        schemaDentaire.setOnSelectionChanged(dents -> {
            String formatted = ma.dentalsoft.ui.components.SchemaDentairePanel.formaterSelection(dents);
            if (txtDent != null) txtDent.setText(formatted);
            if (lblDentSelectionneeTitre != null && lblDentSelectionneeNom != null) {
                if (dents.isEmpty()) {
                    lblDentSelectionneeTitre.setText("Soin global (sans dent spécifique)");
                    lblDentSelectionneeNom.setText("Cliquez sur une ou plusieurs dents sur le schéma");
                } else if (dents.size() == 1) {
                    int fdi = dents.iterator().next();
                    lblDentSelectionneeTitre.setText("Dent " + fdi);
                    lblDentSelectionneeNom.setText(ma.dentalsoft.ui.components.SchemaDentairePanel.libelleAnatomique(fdi));
                } else {
                    lblDentSelectionneeTitre.setText(dents.size() + " dents sélectionnées");
                    lblDentSelectionneeNom.setText(formatted);
                }
            }
        });

        JPanel hautTravail = new JPanel(new GridBagLayout());
        hautTravail.setOpaque(false);

        GridBagConstraints gauche = new GridBagConstraints();
        gauche.gridx = 0;
        gauche.gridy = 0;
        gauche.weightx = 0.50;
        gauche.weighty = 1;
        gauche.fill = GridBagConstraints.BOTH;
        gauche.insets = new Insets(0, 0, 0, 10);
        hautTravail.add(carteSchema, gauche);

        GridBagConstraints droite = new GridBagConstraints();
        droite.gridx = 1;
        droite.gridy = 0;
        droite.weightx = 0.50;
        droite.weighty = 1;
        droite.fill = GridBagConstraints.BOTH;
        droite.insets = new Insets(0, 0, 0, 0);
        hautTravail.add(formulaire, droite);

        hautTravail.setPreferredSize(new Dimension(0, 385));

        // Partie inférieure : Historique des soins / Interventions + Radio panoramique
        CardPanel recapitulatif = creerRecapitulatif();
        recapitulatif.setPreferredSize(new Dimension(0, 260));

        // Empilage vertical adaptatif dans un ScrollablePagePanel (suit la largeur du viewport)
        JPanel pile = new ma.dentalsoft.ui.components.ScrollablePagePanel(new BorderLayout(0, 12));
        pile.setOpaque(false);
        pile.add(hautTravail, BorderLayout.NORTH);
        pile.add(recapitulatif, BorderLayout.CENTER);

        JScrollPane scrollGlobal = ma.dentalsoft.ui.components.ScrollablePagePanel.wrap(pile);
        scrollGlobal.getViewport().setOpaque(false);

        contenu.add(scrollGlobal, BorderLayout.CENTER);
        return contenu;
    }

    private JPanel creerResume() {
        JPanel resume = new JPanel(new GridLayout(1, 3, 12, 0));
        resume.setOpaque(false);

        lblRdv = new JLabel("RDV —");
        lblNombreActes = new JLabel("0");
        lblTotal = new JLabel(ma.dentalsoft.shared.formatting.DisplayFormats.formatAmount(BigDecimal.ZERO));

        resume.add(creerCarteResume("Rendez-vous", lblRdv, UiColors.PRIMARY));
        resume.add(creerCarteResume("Actes enregistrés", lblNombreActes, UiColors.ACCENT));
        resume.add(creerCarteResume("Montant total", lblTotal, UiColors.SUCCESS));
        return resume;
    }

    private JPanel creerCarteResume(String titre, JLabel valeur, java.awt.Color couleur) {
        CardPanel carte = new CardPanel(new BorderLayout(8, 2));
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 4, 0, 0, couleur),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        JLabel libelle = new JLabel(titre);
        libelle.setFont(UiTypography.caption());
        libelle.setForeground(UiColors.SECONDARY);

        valeur.setFont(UiTypography.bold(UiTypography.SECTION_TITLE_SIZE));
        valeur.setForeground(UiColors.TEXT);

        carte.add(libelle, BorderLayout.NORTH);
        carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }

    private CardPanel creerFormulaire() {
        CardPanel card = new CardPanel(new BorderLayout(0, 8), 14, 12);

        JPanel enteteSoin = new JPanel(new BorderLayout(0, 6));
        enteteSoin.setOpaque(false);
        JLabel titre = new JLabel("Détails du soin");
        titre.setFont(UiTypography.bold(15));
        titre.setForeground(UiColors.PRIMARY);

        // Bandeau dent sélectionnée compact (style maquette « Dent 16 — Première molaire... »)
        JPanel bandeauDent = new JPanel(new BorderLayout(8, 1));
        bandeauDent.setBackground(new Color(0xEEF6FC));
        bandeauDent.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xCDE3F5), 1, true),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        lblDentSelectionneeTitre = new JLabel("Dent 16");
        lblDentSelectionneeTitre.setFont(UiTypography.bold(14));
        lblDentSelectionneeTitre.setForeground(UiColors.PRIMARY);
        lblDentSelectionneeNom = new JLabel(ma.dentalsoft.ui.components.SchemaDentairePanel.libelleAnatomique(16));
        lblDentSelectionneeNom.setFont(UiTypography.caption());
        lblDentSelectionneeNom.setForeground(UiColors.SECONDARY);
        bandeauDent.add(lblDentSelectionneeTitre, BorderLayout.NORTH);
        bandeauDent.add(lblDentSelectionneeNom, BorderLayout.SOUTH);

        enteteSoin.add(titre, BorderLayout.NORTH);
        enteteSoin.add(bandeauDent, BorderLayout.SOUTH);
        card.add(enteteSoin, BorderLayout.NORTH);

        // Grille compacte 2 colonnes : AUCUN champ coupé !
        JPanel champs = new JPanel(new GridBagLayout());
        champs.setOpaque(false);

        cmbActe = new JComboBox<>();
        txtDent = new JTextField("16");
        txtQuantite = new JTextField("1");
        txtPrix = new JTextField();
        txtPrix.setToolTipText("Prix appliqué à cette intervention (modifiable sans affecter le catalogue)");
        txtObservation = new JTextArea(2, 20);
        txtObservation.setLineWrap(true);
        txtObservation.setWrapStyleWord(true);
        cmbActe.addActionListener(event -> actualiserPrixActe());

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridy = 0;
        c.gridx = 0;
        c.weightx = 0.72;
        c.insets = new Insets(0, 0, 6, 8);
        champs.add(new FormFieldPanel("Type de soin / Acte", cmbActe, true), c);

        c.gridx = 1;
        c.weightx = 0.28;
        c.insets = new Insets(0, 0, 6, 0);
        champs.add(new FormFieldPanel("Dent (FDI)", txtDent, false), c);

        c.gridy = 1;
        c.gridx = 0;
        c.weightx = 0.72;
        c.insets = new Insets(0, 0, 6, 8);
        champs.add(new FormFieldPanel("Prix unitaire (MAD)", txtPrix, true), c);

        c.gridx = 1;
        c.weightx = 0.28;
        c.insets = new Insets(0, 0, 6, 0);
        champs.add(new FormFieldPanel("Quantité", txtQuantite, true), c);

        c.gridy = 2;
        c.gridx = 0;
        c.gridwidth = 2;
        c.weightx = 1.0;
        c.weighty = 1.0;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(0, 0, 0, 0);
        JScrollPane spObs = new JScrollPane(txtObservation);
        spObs.setPreferredSize(new Dimension(200, 48));
        champs.add(new FormFieldPanel("Observation clinique", spObs, false), c);

        JPanel actionsEdition = new JPanel(new GridLayout(1, 3, 8, 0));
        actionsEdition.setOpaque(false);
        actionsEdition.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        btnAjouter = new ma.dentalsoft.ui.components.PillButton("+ Ajouter le soin", ma.dentalsoft.ui.components.PillButton.Style.TEAL_PRIMARY);
        btnAjouter.setEnabled(false);
        btnAjouter.addActionListener(event -> ajouterIntervention());

        btnEnregistrerObservation = new ma.dentalsoft.ui.components.PillButton("Enregistrer note", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnEnregistrerObservation.addActionListener(event -> enregistrerObservation());

        JButton btnCatalogue = new ma.dentalsoft.ui.components.PillButton("Catalogue", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnCatalogue.addActionListener(event -> ouvrirCatalogueActes());

        actionsEdition.add(btnAjouter);
        actionsEdition.add(btnEnregistrerObservation);
        actionsEdition.add(btnCatalogue);

        card.add(champs, BorderLayout.CENTER);
        card.add(actionsEdition, BorderLayout.SOUTH);
        return card;
    }

    private void initialiserConsultation(Long consultationId, Long dossierId, Long medecinId, Long rdvId) {
        setOperationEnCours(true);
        new SwingWorker<ConsultationData, Void>() {
            @Override
            protected ConsultationData doInBackground() throws Exception {
                Consultation consultation;
                if (consultationId != null) {
                    consultation = service.trouverConsultation(consultationId);
                } else {
                    Consultation existante = null;
                    if (dossierId != null && rdvId != null) {
                        for (Consultation c : service.listerConsultationsDossier(dossierId)) {
                            if (rdvId.equals(c.getRdvId()) && !"ANNULEE".equals(c.getStatut())) {
                                existante = c;
                                break;
                            }
                        }
                    }
                    consultation = existante != null
                            ? existante
                            : service.demarrerConsultation(dossierId, medecinId, rdvId);
                }
                return chargerDonneesConsultation(consultation.getId(), consultation);
            }

            @Override
            protected void done() {
                try {
                    afficherDonnees(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Chargement interrompu", "Le chargement de la consultation a été interrompu.");
                } catch (ExecutionException ex) {
                    afficherErreur("Consultation indisponible", messageErreur(ex.getCause()));
                } finally {
                    setOperationEnCours(false);
                }
            }
        }.execute();
    }

    private ConsultationData chargerDonneesConsultation(Long consultationId, Consultation consultation)
            throws SQLException {
        List<Intervention> interventions = service.listerInterventions(consultationId);
        BigDecimal total = service.calculerTotalConsultation(consultationId);
        List<Acte> actes = catalogueActesService.listerActifs();
        return new ConsultationData(consultation, interventions, total, actes);
    }

    private void afficherDonnees(ConsultationData donnees) {
        consultationCourante = donnees.consultation();
        interventionsCourantes = donnees.interventions();
        totalCourant = donnees.total();
        txtObservation.setText(consultationCourante.getObservation() == null
                ? ""
                : consultationCourante.getObservation());
        afficherCatalogueActes(donnees.actes());
        actualiserStatut();
        actualiserResume();
        actualiserRecapitulatif();
        setOperationEnCours(operationEnCours);
    }

    private void executerMutation(String titreErreur, Callable<?> mutation, Runnable apresSucces) {
        if (consultationCourante == null || operationEnCours) {
            return;
        }
        Long consultationId = consultationCourante.getId();
        setOperationEnCours(true);
        new SwingWorker<ConsultationData, Void>() {
            @Override
            protected ConsultationData doInBackground() throws Exception {
                mutation.call();
                Consultation consultation = service.trouverConsultation(consultationId);
                return chargerDonneesConsultation(consultationId, consultation);
            }

            @Override
            protected void done() {
                try {
                    afficherDonnees(get());
                    if (apresSucces != null) {
                        apresSucces.run();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    afficherErreur(titreErreur, "L'opération a été interrompue.");
                } catch (ExecutionException ex) {
                    afficherErreur(titreErreur, messageErreur(ex.getCause()));
                } finally {
                    setOperationEnCours(false);
                }
            }
        }.execute();
    }

    private void setOperationEnCours(boolean enCours) {
        operationEnCours = enCours;
        boolean consultationChargee = consultationCourante != null;
        boolean consultationEnCours = consultationChargee
                && "EN_COURS".equals(consultationCourante.getStatut());
        boolean consultationSuspendue = consultationChargee
                && "SUSPENDUE".equals(consultationCourante.getStatut());
        if (btnAjouter != null) {
            btnAjouter.setEnabled(!enCours && consultationEnCours && cmbActe.getSelectedItem() != null);
            btnEnregistrerObservation.setEnabled(!enCours && consultationChargee
                    && (consultationEnCours || consultationSuspendue));
            btnSuspendre.setEnabled(!enCours && consultationEnCours);
            btnReprendre.setEnabled(!enCours && consultationSuspendue);
            btnTerminer.setEnabled(!enCours && consultationEnCours);
            btnAnnuler.setEnabled(!enCours && (consultationEnCours || consultationSuspendue));
        }
        if (cmbActe != null) {
            cmbActe.setEnabled(!enCours && consultationEnCours);
            txtDent.setEnabled(!enCours && consultationEnCours);
            txtQuantite.setEnabled(!enCours && consultationEnCours);
            txtPrix.setEnabled(!enCours && consultationEnCours);
            txtObservation.setEnabled(!enCours && (consultationEnCours || consultationSuspendue));
        }
        actualiserBoutonsIntervention();
    }

    private void actualiserBoutonsIntervention() {
        if (btnModifierIntervention == null || btnSupprimerIntervention == null || tableInterventions == null) {
            return;
        }
        boolean consultationEnCours = consultationCourante != null
                && "EN_COURS".equals(consultationCourante.getStatut());
        boolean ligneChoisie = interventionSelectionnee() != null;
        boolean actif = !operationEnCours && consultationEnCours && ligneChoisie;
        btnModifierIntervention.setEnabled(actif);
        btnSupprimerIntervention.setEnabled(actif);
    }

    private Intervention interventionSelectionnee() {
        if (tableInterventions == null) {
            return null;
        }
        int row = tableInterventions.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int modelRow = tableInterventions.convertRowIndexToModel(row);
        return modelRow >= 0 && modelRow < interventionsCourantes.size()
                ? interventionsCourantes.get(modelRow)
                : null;
    }

    private CardPanel creerRecapitulatif() {
        CardPanel card = new CardPanel(new BorderLayout(0, 12));

        JPanel entete = new JPanel(new BorderLayout(8, 0));
        entete.setOpaque(false);
        JLabel titre = new JLabel("Interventions réalisées");
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(DashboardCharts.NAVY);

        btnModifierIntervention = new ma.dentalsoft.ui.components.PillButton("Modifier", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnModifierIntervention.setEnabled(false);
        btnModifierIntervention.addActionListener(e -> modifierInterventionSelectionnee());

        btnSupprimerIntervention = new ma.dentalsoft.ui.components.PillButton("Supprimer", ma.dentalsoft.ui.components.PillButton.Style.DANGER_SOFT);
        btnSupprimerIntervention.setEnabled(false);
        btnSupprimerIntervention.addActionListener(e -> supprimerInterventionSelectionnee());

        JPanel barreActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        barreActions.setOpaque(false);
        barreActions.add(btnModifierIntervention);
        barreActions.add(btnSupprimerIntervention);
        entete.add(titre, BorderLayout.WEST);
        entete.add(barreActions, BorderLayout.EAST);
        card.add(entete, BorderLayout.NORTH);

        interventionsModel = new DefaultTableModel(
                new String[]{"Acte clinique", "Dent", "Qté", "Prix unitaire", "Sous-total"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tableInterventions = new JTable(interventionsModel);
        tableInterventions.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableInterventions.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualiserBoutonsIntervention();
            }
        });
        tableInterventions.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && btnModifierIntervention.isEnabled()) {
                    modifierInterventionSelectionnee();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(tableInterventions);
        ma.dentalsoft.ui.components.ModernTableStyler.apply(tableInterventions, scroll);

        // Tableau à gauche + Radio panoramique dentaire à droite (fidèle à la maquette)
        JPanel corpsRecap = new JPanel(new BorderLayout(14, 0));
        corpsRecap.setOpaque(false);
        corpsRecap.add(scroll, BorderLayout.CENTER);
        corpsRecap.add(new ma.dentalsoft.ui.components.RadioPanoramiquePanel(), BorderLayout.EAST);
        card.add(corpsRecap, BorderLayout.CENTER);

        JPanel pied = new JPanel(new BorderLayout(12, 0));
        pied.setOpaque(false);
        pied.setBorder(BorderFactory.createEmptyBorder(4, 2, 0, 2));
        lblMetaRecap = new JLabel(" ");
        lblMetaRecap.setFont(UiTypography.caption());
        lblMetaRecap.setForeground(UiColors.SECONDARY);
        lblTotalRecap = DashboardCharts.pill(
                "Total : " + DisplayFormats.formatAmount(BigDecimal.ZERO),
                DashboardCharts.SOFT_TEAL_BG,
                new Color(0x0F766E));
        pied.add(lblMetaRecap, BorderLayout.WEST);
        pied.add(lblTotalRecap, BorderLayout.EAST);
        card.add(pied, BorderLayout.SOUTH);
        return card;
    }

    private void modifierInterventionSelectionnee() {
        Intervention selection = interventionSelectionnee();
        if (selection == null || consultationCourante == null) {
            return;
        }
        JTextField champDent = new JTextField(selection.getDent() == null ? "" : selection.getDent(), 16);
        JTextField champQte = new JTextField(String.valueOf(selection.getQuantite()), 8);
        JTextField champPrix = new JTextField(
                selection.getPrixUnitaire() == null
                        ? ""
                        : selection.getPrixUnitaire().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
                10);
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.gridx = 0; g.gridy = 0; form.add(new JLabel("Acte :"), g);
        g.gridx = 1; form.add(new JLabel(selection.getLibelleActeSnapshot()), g);
        g.gridx = 0; g.gridy = 1; form.add(new JLabel("Dent concernée :"), g);
        g.gridx = 1; form.add(champDent, g);
        g.gridx = 0; g.gridy = 2; form.add(new JLabel("Quantité :"), g);
        g.gridx = 1; form.add(champQte, g);
        g.gridx = 0; g.gridy = 3; form.add(new JLabel("Prix appliqué (MAD) :"), g);
        g.gridx = 1; form.add(champPrix, g);

        int choix = JOptionPane.showConfirmDialog(
                this, form, "Modifier l'intervention", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            int nouvelleQte = Integer.parseInt(champQte.getText().trim());
            BigDecimal nouveauPrix = new BigDecimal(champPrix.getText().trim().replace(',', '.'));
            String nouvelleDent = champDent.getText().trim();
            Long consultationId = consultationCourante.getId();
            Long interventionId = selection.getId();
            executerMutation("Modification impossible",
                    () -> service.modifierIntervention(
                            consultationId, interventionId,
                            nouvelleDent.isEmpty() ? null : nouvelleDent, nouvelleQte, nouveauPrix),
                    null);
        } catch (NumberFormatException ex) {
            afficherErreur("Saisie invalide", "Veuillez saisir une quantité entière positive et un prix numérique valide.");
        }
    }

    private void supprimerInterventionSelectionnee() {
        Intervention selection = interventionSelectionnee();
        if (selection == null || consultationCourante == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Supprimer l'acte « " + selection.getLibelleActeSnapshot() + " » de cette consultation ?",
                "Supprimer l'intervention",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        Long consultationId = consultationCourante.getId();
        Long interventionId = selection.getId();
        executerMutation("Suppression impossible",
                () -> {
                    service.supprimerIntervention(consultationId, interventionId);
                    return null;
                },
                null);
    }

    private void ajouterIntervention() {
        try {
            Acte acte = (Acte) cmbActe.getSelectedItem();
            if (acte == null) {
                throw new IllegalStateException("Ajoutez d'abord un acte actif dans le catalogue.");
            }
            String dent = txtDent.getText().trim();
            int quantite = Integer.parseInt(txtQuantite.getText().trim());
            String textePrix = txtPrix.getText() == null ? "" : txtPrix.getText().trim().replace(',', '.');
            BigDecimal prixApplique = textePrix.isEmpty()
                    ? acte.getPrix()
                    : new BigDecimal(textePrix);

            Long consultationId = consultationCourante.getId();
            Long acteId = acte.getId();
            executerMutation("Impossible d'ajouter l'acte",
                    () -> service.ajouterIntervention(consultationId, acteId,
                            dent.isEmpty() ? null : dent, quantite, prixApplique),
                    () -> {
                        txtDent.setText("");
                        txtQuantite.setText("1");
                        actualiserPrixActe();
                        cmbActe.requestFocus();
                    });
        } catch (NumberFormatException ex) {
            afficherErreur("Saisie invalide", "Veuillez saisir une quantité entière et un prix numérique valides.");
        } catch (Exception ex) {
            afficherErreur("Impossible d'ajouter l'acte", ex.getMessage());
        }
    }

    private void ouvrirCatalogueActes() {
        try {
            CatalogueActesDialog dialogue = new CatalogueActesDialog(
                    SwingUtilities.getWindowAncestor(this),
                    catalogueActesService.getService(),
                    true
            );
            dialogue.setVisible(true);
            Acte choisi = dialogue.getActeChoisi();
            if (choisi != null) {
                for (int i = 0; i < cmbActe.getItemCount(); i++) {
                    Acte item = cmbActe.getItemAt(i);
                    if (item != null && choisi.getId().equals(item.getId())) {
                        cmbActe.setSelectedIndex(i);
                        break;
                    }
                }
                BigDecimal prixChoisi = dialogue.getPrixAppliqueChoisi();
                if (prixChoisi != null) {
                    txtPrix.setText(prixChoisi.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
                }
                txtPrix.requestFocusInWindow();
                txtPrix.selectAll();
            }
        } catch (SQLException ex) {
            afficherErreur("Catalogue indisponible", ex.getMessage());
        }
    }

    private void ouvrirAntecedentsAllergies() {
        if (consultationCourante == null || consultationCourante.getDossierId() == null) {
            return;
        }
        Long dossierId = consultationCourante.getDossierId();
        new SwingWorker<java.util.Optional<Long>, Void>() {
            @Override
            protected java.util.Optional<Long> doInBackground() throws Exception {
                return ma.dentalsoft.config.ApplicationContext.getInstance()
                        .getDossierMedicalService()
                        .trouverPatientIdParDossier(dossierId);
            }

            @Override
            protected void done() {
                try {
                    var opt = get();
                    if (opt.isEmpty()) {
                        afficherErreur("Antécédents/Allergies", "Patient introuvable pour ce dossier médical.");
                        return;
                    }
                    new AntecedentsAllergiesDialog(SwingUtilities.getWindowAncestor(ConsultationPanel.this), opt.get())
                            .setVisible(true);
                } catch (Exception ex) {
                    afficherErreur("Antécédents/Allergies", messageErreur(ex.getCause() != null ? ex.getCause() : ex));
                }
            }
        }.execute();
    }

    private void ouvrirHistorique() {
        if (consultationCourante == null || operationEnCours) {
            return;
        }
        Long dossierId = consultationCourante.getDossierId();
        setOperationEnCours(true);
        new SwingWorker<List<Consultation>, Void>() {
            @Override
            protected List<Consultation> doInBackground() throws Exception {
                return service.listerConsultationsDossier(dossierId);
            }

            @Override
            protected void done() {
                setOperationEnCours(false);
                try {
                    afficherHistorique(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Historique interrompu", "Le chargement de l'historique a été interrompu.");
                } catch (ExecutionException ex) {
                    afficherErreur("Historique indisponible", messageErreur(ex.getCause()));
                }
            }
        }.execute();
    }

    private void afficherHistorique(List<Consultation> consultations) {
            if (consultations.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Aucune consultation trouvée pour ce dossier.");
                return;
            }

            String[] options = consultations.stream()
                    .map(consultation -> "#" + consultation.getId()
                            + " — " + DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")
                            .format(consultation.getDateConsultation())
                            + " — " + consultation.getStatut())
                    .toArray(String[]::new);
            Object selection = JOptionPane.showInputDialog(
                    this,
                    "Sélectionnez une consultation à consulter :",
                    "Historique du dossier",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    options,
                    options[0]
            );
            if (selection == null) {
                return;
            }

            for (int index = 0; index < options.length; index++) {
                if (options[index].equals(selection)) {
                    ouvrirFenetreConsultation(consultations.get(index).getId());
                    return;
                }
            }
    }

    private void ouvrirOrdonnances() {
        if (consultationCourante == null || operationEnCours) {
            return;
        }
        try {
            new OrdonnanceDialog(SwingUtilities.getWindowAncestor(this),
                    consultationCourante.getId(), consultationCourante.getDossierId(),
                    consultationCourante.getStatut()).setVisible(true);
        } catch (SQLException ex) {
            afficherErreur("Ordonnances indisponibles", ex.getMessage());
        }
    }

    private void ouvrirCertificats() {
        if (consultationCourante == null || operationEnCours) {
            return;
        }
        try {
            new CertificatMedicalDialog(SwingUtilities.getWindowAncestor(this),
                    consultationCourante.getId(), consultationCourante.getDossierId(),
                    consultationCourante.getStatut()).setVisible(true);
        } catch (SQLException ex) {
            afficherErreur("Certificats indisponibles", ex.getMessage());
        }
    }

    private void ouvrirFenetreConsultation(Long consultationId) {
        try {
            javax.swing.JFrame frame = new javax.swing.JFrame("DentalSoft - Consultation #" + consultationId);
            frame.setDefaultCloseOperation(javax.swing.JFrame.DISPOSE_ON_CLOSE);
            frame.setSize(ma.dentalsoft.ui.theme.UiTheme.fitToScreen(1050, 760));
            frame.setLocationRelativeTo(this);
            frame.setContentPane(new ConsultationPanel(consultationId));
            frame.setVisible(true);
        } catch (SQLException ex) {
            afficherErreur("Consultation indisponible", ex.getMessage());
        }
    }

    private void chargerCatalogueActes() {
        setOperationEnCours(true);
        new SwingWorker<List<Acte>, Void>() {
            @Override
            protected List<Acte> doInBackground() throws Exception {
                return catalogueActesService.listerActifs();
            }

            @Override
            protected void done() {
                setOperationEnCours(false);
                try {
                    afficherCatalogueActes(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Catalogue interrompu", "Le chargement du catalogue a été interrompu.");
                } catch (ExecutionException ex) {
                    afficherErreur("Catalogue indisponible", messageErreur(ex.getCause()));
                }
            }
        }.execute();
    }

    private void afficherCatalogueActes(List<Acte> actes) {
        Acte selection = cmbActe == null ? null : (Acte) cmbActe.getSelectedItem();
        Long idSelection = selection == null ? null : selection.getId();
        cmbActe.removeAllItems();
        for (Acte acte : actes) {
            cmbActe.addItem(acte);
            if (acte.getId().equals(idSelection)) {
                cmbActe.setSelectedItem(acte);
            }
        }
        actualiserPrixActe();
        if (btnAjouter != null) {
            btnAjouter.setEnabled(cmbActe.getSelectedItem() != null
                    && "EN_COURS".equals(consultationCourante == null ? null : consultationCourante.getStatut()));
        }
    }

    private void actualiserPrixActe() {
        Acte acte = cmbActe == null ? null : (Acte) cmbActe.getSelectedItem();
        txtPrix.setText(acte == null
                ? ""
                : acte.getPrix().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
    }

    private void enregistrerObservation() {
        Long id = consultationCourante.getId();
        String observation = txtObservation.getText();
        executerMutation("Enregistrement impossible",
                () -> service.enregistrerObservation(id, observation),
                () -> JOptionPane.showMessageDialog(this, "L'observation a été enregistrée.",
                        "Consultation", JOptionPane.INFORMATION_MESSAGE));
    }

    private void suspendreConsultation() {
        Long id = consultationCourante.getId();
        executerMutation("Suspension impossible",
                () -> service.suspendreConsultation(id), null);
    }

    private void reprendreConsultation() {
        Long id = consultationCourante.getId();
        executerMutation("Reprise impossible",
                () -> service.reprendreConsultation(id, null), null);
    }

    private void terminerConsultation() {
        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Voulez-vous clôturer cette consultation ?\n"
                        + "La situation financière et la facture seront générées automatiquement et les secrétaires seront notifiées.",
                "Clôturer la consultation",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        Long id = consultationCourante.getId();
        Consultation snap = consultationCourante;
        List<Intervention> lignesSnap = List.copyOf(interventionsCourantes);
        BigDecimal totalSnap = totalCourant != null ? totalCourant : BigDecimal.ZERO;

        executerMutation("Impossible de clôturer la consultation", () -> {
            Consultation cloturee = service.terminerConsultation(id);
            boolean factureNotifiee = false;
            if (!lignesSnap.isEmpty()) {
                try {
                    var u = ma.dentalsoft.session.SessionManager.getInstance().getUtilisateur();
                    String medNom = u != null ? ("Dr. " + u.getNomComplet()) : "Médecin";
                    List<ma.dentalsoft.dto.FacturationClotureDTO.LigneCloture> lignes = lignesSnap.stream()
                            .map(i -> new ma.dentalsoft.dto.FacturationClotureDTO.LigneCloture(
                                    i.getLibelleActeSnapshot(), i.getQuantite(), i.getPrixUnitaire(), i.getSousTotal()))
                            .toList();
                    var dto = new ma.dentalsoft.dto.FacturationClotureDTO(
                            cloturee.getId(), snap.getDossierId(), snap.getRdvId(), snap.getMedecinId(),
                            null, medNom, lignes, totalSnap, java.time.LocalDateTime.now());
                    var factureService = ma.dentalsoft.config.ApplicationContext.getInstance()
                            .getBean(ma.dentalsoft.service.api.FactureService.class);
                    if (factureService != null) {
                        factureService.facturerConsultationCloturee(dto);
                        factureNotifiee = true;
                    }
                } catch (Exception ex) {
                    java.util.logging.Logger.getLogger(ConsultationPanel.class.getName())
                            .warning("Facturation automatique à la clôture : " + ex.getMessage());
                }
            }
            if (snap.getRdvId() != null) {
                try {
                    var fileAttenteService = ma.dentalsoft.config.ApplicationContext.getInstance()
                            .getBean(ma.dentalsoft.service.api.FileAttenteService.class);
                    if (fileAttenteService != null) {
                        if (!lignesSnap.isEmpty() && totalSnap.signum() > 0 && !factureNotifiee) {
                            fileAttenteService.passerEnAttentePaiement(snap.getRdvId());
                        } else if (lignesSnap.isEmpty() || totalSnap.signum() <= 0) {
                            fileAttenteService.cloturerPassage(snap.getRdvId());
                        }
                    }
                } catch (Exception ex) {
                    java.util.logging.Logger.getLogger(ConsultationPanel.class.getName())
                            .warning("Mise à jour statut RDV à la clôture : " + ex.getMessage());
                }
            }
            return cloturee;
        }, () -> ma.dentalsoft.ui.i18n.UiPopups.info(this,
                "Consultation clôturée. Vous pouvez désormais rédiger l'ordonnance et le certificat médical.\n"
                        + "La facture a été transmise aux secrétaires.",
                "Consultation clôturée"));
    }

    private void annulerConsultation() {
        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Voulez-vous vraiment annuler cette consultation ?",
                "Annuler la consultation",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        Long id = consultationCourante.getId();
        executerMutation("Annulation impossible",
                () -> service.annulerConsultation(id), null);
    }

    private void actualiserResume() {
        lblRdv.setText(consultationCourante.getRdvId() == null
                ? "Sans RDV"
                : "RDV #" + consultationCourante.getRdvId());
        lblNombreActes.setText(String.valueOf(interventionsCourantes.size()));

        lblTotal.setText(ma.dentalsoft.shared.formatting.DisplayFormats.formatAmount(totalCourant));
    }

    private void actualiserRecapitulatif() {
        interventionsModel.setRowCount(0);
        for (Intervention intervention : interventionsCourantes) {
            interventionsModel.addRow(new Object[]{
                    intervention.getLibelleActeSnapshot(),
                    intervention.getDent() == null || intervention.getDent().isBlank() ? "—" : intervention.getDent(),
                    intervention.getQuantite(),
                    DisplayFormats.formatAmount(intervention.getPrixUnitaire()),
                    DisplayFormats.formatAmount(intervention.getSousTotal())
            });
        }
        lblMetaRecap.setText("Consultation #" + consultationCourante.getId()
                + " · Dossier #" + consultationCourante.getDossierId()
                + (consultationCourante.getRdvId() == null ? " · Sans RDV" : " · RDV #" + consultationCourante.getRdvId()));
        lblTotalRecap.setText("Total : " + DisplayFormats.formatAmount(totalCourant));
        if (schemaDentaire != null) {
            java.util.Set<Integer> traitees = new java.util.HashSet<>();
            for (Intervention inter : interventionsCourantes) {
                traitees.addAll(ma.dentalsoft.ui.components.SchemaDentairePanel.parserDents(inter.getDent()));
            }
            schemaDentaire.setDentsTraitees(traitees);
        }
        actualiserBoutonsIntervention();
    }

    private void actualiserStatut() {
        String statut = consultationCourante.getStatut() == null
                ? ""
                : consultationCourante.getStatut().trim().toUpperCase(java.util.Locale.ROOT);
        lblConsultation.setText("Consultation #" + consultationCourante.getId());
        boolean cloturee = "TERMINEE".equals(statut) || "TERMINE".equals(statut)
                || "CLOTURE".equals(statut) || "CLOTUREE".equals(statut) || "VALIDEE".equals(statut);
        if (btnOrdonnance != null) btnOrdonnance.setEnabled(cloturee);
        if (btnCertificat != null) btnCertificat.setEnabled(cloturee);

        if ("SUSPENDUE".equals(statut)) {
            actualiserBadge("SUSPENDUE", UiColors.WARNING);
            btnSuspendre.setEnabled(false);
            btnReprendre.setEnabled(true);
            btnTerminer.setEnabled(false);
            btnAnnuler.setEnabled(true);
            btnAjouter.setEnabled(false);
            btnEnregistrerObservation.setEnabled(true);
        } else if (cloturee) {
            actualiserBadge("CLÔTURÉE", UiColors.SUCCESS);
            btnSuspendre.setEnabled(false);
            btnReprendre.setEnabled(false);
            btnTerminer.setEnabled(false);
            btnAnnuler.setEnabled(false);
            btnAjouter.setEnabled(false);
            btnEnregistrerObservation.setEnabled(false);
        } else if ("ANNULEE".equals(statut)) {
            actualiserBadge("ANNULÉE", UiColors.DANGER);
            btnSuspendre.setEnabled(false);
            btnReprendre.setEnabled(false);
            btnTerminer.setEnabled(false);
            btnAnnuler.setEnabled(false);
            btnAjouter.setEnabled(false);
            btnEnregistrerObservation.setEnabled(false);
        } else {
            actualiserBadge("EN COURS", UiColors.ACCENT);
            btnSuspendre.setEnabled(true);
            btnReprendre.setEnabled(false);
            btnTerminer.setEnabled(true);
            btnAnnuler.setEnabled(true);
            btnAjouter.setEnabled(cmbActe.getSelectedItem() != null);
            btnEnregistrerObservation.setEnabled(true);
        }
    }

    private void actualiserBadge(String text, java.awt.Color color) {
        lblStatut.setText(text);
        lblStatut.setOpaque(true);
        lblStatut.setBackground(color);
        lblStatut.setForeground(java.awt.Color.WHITE);
        lblStatut.setFont(UiTypography.bold(UiTypography.CAPTION_SIZE));
        lblStatut.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
    }

    private JLabel creerBadge(String text, java.awt.Color color) {
        JLabel badge = new JLabel(text);
        badge.setOpaque(true);
        badge.setBackground(color);
        badge.setForeground(java.awt.Color.WHITE);
        badge.setFont(UiTypography.bold(UiTypography.CAPTION_SIZE));
        badge.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        return badge;
    }

    private void afficherErreur(String titre, String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                titre,
                JOptionPane.ERROR_MESSAGE
        );
    }

    private String messageErreur(Throwable erreur) {
        if (erreur == null) {
            return "Une erreur inattendue est survenue.";
        }
        Throwable cause = erreur;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        if (cause instanceof SQLException) {
            return "La base de données est indisponible. Vérifiez la connexion et réessayez.";
        }
        String message = cause.getMessage();
        return message == null || message.isBlank() ? cause.getClass().getSimpleName() : message;
    }

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "false");
        SwingUtilities.invokeLater(() -> {
            UiTheme.install();
            if (!SessionManager.hasAccess("MEDECIN")) {
                JOptionPane.showMessageDialog(
                        null,
                        "Ouvrez la gestion des consultations depuis une session médecin authentifiée.",
                        "Accès refusé",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }
            Long medecinId = SessionManager.getCurrentMedecinId();
            if (medecinId == null) {
                JOptionPane.showMessageDialog(
                        null,
                        "Le compte médecin connecté n'est associé à aucun identifiant médecin.",
                        "Session médecin incomplète",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }

            try {
                ConsultationPanel panel = new ConsultationPanel(1L, medecinId, null);

                javax.swing.JFrame frame = new javax.swing.JFrame("DentalSoft - Consultation");
                frame.setDefaultCloseOperation(javax.swing.JFrame.EXIT_ON_CLOSE);
                frame.setSize(ma.dentalsoft.ui.theme.UiTheme.fitToScreen(1050, 760));
                frame.setLocationRelativeTo(null);
                frame.setContentPane(panel);
                frame.setVisible(true);
                frame.toFront();
                frame.requestFocus();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(
                        null, ex.getMessage(), "Erreur de stockage", JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}
