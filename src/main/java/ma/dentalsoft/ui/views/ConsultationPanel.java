package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.domain.Intervention;
import ma.dentalsoft.security.SessionManager;
import ma.dentalsoft.service.CatalogueActesService;
import ma.dentalsoft.service.api.ConsultationService;
import ma.dentalsoft.service.impl.ConsultationServiceImpl;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.forms.FormFieldPanel;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTheme;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class ConsultationPanel extends JPanel {
    private final ConsultationService service;
    private final CatalogueActesService catalogueActesService;
    private Consultation consultationCourante;

    private JComboBox<Acte> cmbActe;
    private JTextField txtDent;
    private JTextField txtQuantite;
    private JTextField txtPrix;
    private JTextArea txtObservation;
    private JTextArea txtRecapitulatif;
    private JLabel lblStatut;
    private JLabel lblConsultation;
    private JLabel lblTotal;
    private JLabel lblNombreActes;
    private JLabel lblRdv;
    private JButton btnSuspendre;
    private JButton btnReprendre;
    private JButton btnTerminer;
    private JButton btnAnnuler;
    private JButton btnEnregistrerObservation;
    private JButton btnAjouter;
    private int nombreActes;

    public ConsultationPanel(Long dossierId, Long medecinId, Long rdvId) throws SQLException {
        this(dossierId, medecinId, rdvId, null);
    }

    public ConsultationPanel(Long consultationId) throws SQLException {
        this(null, null, null, consultationId);
    }

    private ConsultationPanel(Long dossierId, Long medecinId, Long rdvId, Long consultationId)
            throws SQLException {
        UiTheme.install();
        service = new ConsultationServiceImpl();
        catalogueActesService = new CatalogueActesService();

        setLayout(new BorderLayout(0, 16));
        setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        setBackground(UiColors.BACKGROUND);

        add(creerEnTete(), BorderLayout.NORTH);
        add(creerContenu(), BorderLayout.CENTER);

        consultationCourante = consultationId == null
                ? service.demarrerConsultation(dossierId, medecinId, rdvId)
                : service.trouverConsultation(consultationId);
        txtObservation.setText(consultationCourante.getObservation() == null
                ? ""
                : consultationCourante.getObservation());
        actualiserStatut();
        actualiserResume();
        actualiserRecapitulatif();
    }

    private JPanel creerEnTete() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel titre = new JLabel("Consultation médicale");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);

        JLabel sousTitre = new JLabel("Interventions, suivi clinique et récapitulatif");
        sousTitre.setFont(UiTypography.body());
        sousTitre.setForeground(UiColors.SECONDARY);

        JPanel titres = new JPanel(new GridLayout(2, 1, 0, 2));
        titres.setOpaque(false);
        titres.add(titre);
        titres.add(sousTitre);

        lblStatut = creerBadge("EN COURS", UiColors.SUCCESS);
        lblConsultation = new JLabel("Consultation");
        lblConsultation.setFont(UiTypography.caption());
        lblConsultation.setForeground(UiColors.SECONDARY);

        JPanel metadonnees = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        metadonnees.setOpaque(false);
        metadonnees.add(lblConsultation);
        metadonnees.add(lblStatut);
        JButton btnHistorique = ButtonFactory.create("Historique", ButtonStyles.OUTLINED);
        btnHistorique.addActionListener(event -> ouvrirHistorique());
        metadonnees.add(btnHistorique);
        JButton btnOrdonnance = ButtonFactory.create("Ordonnance", ButtonStyles.OUTLINED);
        btnOrdonnance.addActionListener(event -> ouvrirOrdonnances());
        metadonnees.add(btnOrdonnance);
        JButton btnCertificat = ButtonFactory.create("Certificat", ButtonStyles.OUTLINED);
        btnCertificat.addActionListener(event -> ouvrirCertificats());
        metadonnees.add(btnCertificat);

        header.add(titres, BorderLayout.WEST);
        header.add(metadonnees, BorderLayout.EAST);
        return header;
    }

    private JPanel creerContenu() throws SQLException {
        JPanel contenu = new JPanel(new BorderLayout(0, 14));
        contenu.setOpaque(false);

        contenu.add(creerResume(), BorderLayout.NORTH);

        CardPanel formulaire = creerFormulaire();
        CardPanel recapitulatif = creerRecapitulatif();
        JPanel espaceTravail = new JPanel(new GridBagLayout());
        espaceTravail.setOpaque(false);

        GridBagConstraints gauche = new GridBagConstraints();
        gauche.gridx = 0;
        gauche.gridy = 0;
        gauche.weightx = 0.40;
        gauche.weighty = 1;
        gauche.fill = GridBagConstraints.BOTH;
        gauche.insets = new Insets(0, 0, 0, 12);
        espaceTravail.add(formulaire, gauche);

        GridBagConstraints droite = new GridBagConstraints();
        droite.gridx = 1;
        droite.gridy = 0;
        droite.weightx = 0.60;
        droite.weighty = 1;
        droite.fill = GridBagConstraints.BOTH;
        droite.insets = new Insets(0, 12, 0, 0);
        espaceTravail.add(recapitulatif, droite);
        contenu.add(espaceTravail, BorderLayout.CENTER);
        return contenu;
    }

    private JPanel creerResume() {
        JPanel resume = new JPanel(new GridLayout(1, 3, 12, 0));
        resume.setOpaque(false);

        lblRdv = new JLabel("RDV —");
        lblNombreActes = new JLabel("0");
        lblTotal = new JLabel("0,00 MAD");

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

    private CardPanel creerFormulaire() throws SQLException {
        CardPanel card = new CardPanel(new BorderLayout(0, 14));

        JLabel titre = new JLabel("Ajouter une intervention");
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.TEXT);
        card.add(titre, BorderLayout.NORTH);

        JPanel champs = new JPanel(new GridBagLayout());
        champs.setOpaque(false);

        cmbActe = new JComboBox<>();
        txtDent = new JTextField();
        txtQuantite = new JTextField("1");
        txtPrix = new JTextField();
        txtPrix.setEditable(false);
        txtObservation = new JTextArea(3, 20);
        txtObservation.setLineWrap(true);
        txtObservation.setWrapStyleWord(true);
        actualiserCatalogueActes();
        cmbActe.addActionListener(event -> actualiserPrixActe());

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.gridx = 0;
        c.gridy = 0;
        c.insets = new Insets(0, 0, 10, 0);
        champs.add(new FormFieldPanel("Acte du catalogue", cmbActe, true), c);

        c.gridy = 1;
        champs.add(new FormFieldPanel("Dent concernée", txtDent, false), c);

        c.gridy = 2;
        champs.add(new FormFieldPanel("Prix unitaire (MAD)", txtPrix, true), c);

        c.gridy = 3;
        champs.add(new FormFieldPanel("Quantité", txtQuantite, true), c);

        c.gridy = 4;
        champs.add(new FormFieldPanel("Observation clinique", new JScrollPane(txtObservation), false), c);

        JPanel actions = new JPanel(new GridLayout(0, 3, 8, 8));
        actions.setOpaque(false);

        btnAjouter = ButtonFactory.create("Ajouter l'acte", ButtonStyles.PRIMARY);
        btnAjouter.addActionListener(event -> ajouterIntervention());

        btnSuspendre = ButtonFactory.create("Suspendre", ButtonStyles.OUTLINED);
        btnSuspendre.addActionListener(event -> suspendreConsultation());

        btnReprendre = ButtonFactory.create("Reprendre", ButtonStyles.SECONDARY);
        btnReprendre.setEnabled(false);
        btnReprendre.addActionListener(event -> reprendreConsultation());

        btnTerminer = ButtonFactory.create("Terminer", ButtonStyles.OUTLINED);
        btnTerminer.addActionListener(event -> terminerConsultation());

        btnAnnuler = ButtonFactory.create("Annuler", ButtonStyles.DANGER);
        btnAnnuler.addActionListener(event -> annulerConsultation());

        btnEnregistrerObservation = ButtonFactory.create("Enregistrer note", ButtonStyles.OUTLINED);
        btnEnregistrerObservation.addActionListener(event -> enregistrerObservation());

        JButton btnCatalogue = ButtonFactory.create("Gérer le catalogue", ButtonStyles.OUTLINED);
        btnCatalogue.addActionListener(event -> ouvrirCatalogueActes());

        actions.add(btnCatalogue);
        actions.add(btnEnregistrerObservation);
        actions.add(btnSuspendre);
        actions.add(btnReprendre);
        actions.add(btnTerminer);
        actions.add(btnAnnuler);
        actions.add(btnAjouter);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(champs, BorderLayout.CENTER);
        center.add(actions, BorderLayout.SOUTH);
        card.add(center, BorderLayout.CENTER);
        return card;
    }

    private CardPanel creerRecapitulatif() {
        CardPanel card = new CardPanel(new BorderLayout(0, 12));

        JLabel titre = new JLabel("Récapitulatif");
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.TEXT);
        card.add(titre, BorderLayout.NORTH);

        txtRecapitulatif = new JTextArea(14, 34);
        txtRecapitulatif.setEditable(false);
        txtRecapitulatif.setOpaque(true);
        txtRecapitulatif.setBackground(UiColors.BACKGROUND);
        txtRecapitulatif.setForeground(UiColors.TEXT);
        txtRecapitulatif.setFont(UiTypography.body());
        txtRecapitulatif.setMargin(new Insets(14, 14, 14, 14));

        JScrollPane scroll = new JScrollPane(txtRecapitulatif);
        scroll.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void ajouterIntervention() {
        try {
            Acte acte = (Acte) cmbActe.getSelectedItem();
            if (acte == null) {
                throw new IllegalStateException("Ajoutez d'abord un acte actif dans le catalogue.");
            }
            String dent = txtDent.getText().trim();
            int quantite = Integer.parseInt(txtQuantite.getText().trim());

            service.ajouterIntervention(
                    consultationCourante.getId(),
                    acte.getId(),
                    dent.isEmpty() ? null : dent,
                    quantite
            );

            actualiserResume();
            actualiserRecapitulatif();

            txtDent.setText("");
            txtQuantite.setText("1");
            cmbActe.requestFocus();
        } catch (NumberFormatException ex) {
            afficherErreur("Quantité invalide", "Veuillez saisir une quantité entière valide.");
        } catch (Exception ex) {
            afficherErreur("Impossible d'ajouter l'acte", ex.getMessage());
        }
    }

    private void ouvrirCatalogueActes() {
        try {
            CatalogueActesDialog dialogue = new CatalogueActesDialog(
                    SwingUtilities.getWindowAncestor(this),
                    catalogueActesService
            );
            dialogue.setVisible(true);
            actualiserCatalogueActes();
        } catch (SQLException ex) {
            afficherErreur("Catalogue indisponible", ex.getMessage());
        }
    }

    private void ouvrirHistorique() {
        try {
            List<Consultation> consultations = service.listerConsultationsDossier(
                    consultationCourante.getDossierId()
            );
            if (consultations.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Aucune consultation trouvée pour ce dossier.");
                return;
            }

            String[] options = consultations.stream()
                    .map(consultation -> "#" + consultation.getId()
                            + " — " + consultation.getDateConsultation()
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
        } catch (Exception ex) {
            afficherErreur("Historique indisponible", ex.getMessage());
        }
    }

    private void ouvrirOrdonnances() {
        try {
            new OrdonnanceDialog(SwingUtilities.getWindowAncestor(this),
                    consultationCourante.getId(), consultationCourante.getDossierId(),
                    consultationCourante.getStatut()).setVisible(true);
        } catch (SQLException ex) {
            afficherErreur("Ordonnances indisponibles", ex.getMessage());
        }
    }

    private void ouvrirCertificats() {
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
            frame.setSize(new Dimension(1050, 760));
            frame.setLocationRelativeTo(this);
            frame.setContentPane(new ConsultationPanel(consultationId));
            frame.setVisible(true);
        } catch (SQLException ex) {
            afficherErreur("Consultation indisponible", ex.getMessage());
        }
    }

    private void actualiserCatalogueActes() throws SQLException {
        Acte selection = cmbActe == null ? null : (Acte) cmbActe.getSelectedItem();
        Long idSelection = selection == null ? null : selection.getId();
        cmbActe.removeAllItems();
        for (Acte acte : catalogueActesService.listerActifs()) {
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
        txtPrix.setText(acte == null ? "" : acte.getPrix().setScale(2).toPlainString());
    }

    private void enregistrerObservation() {
        try {
            consultationCourante = service.enregistrerObservation(
                    consultationCourante.getId(), txtObservation.getText()
            );
            JOptionPane.showMessageDialog(
                    this, "L'observation a été enregistrée.", "Consultation", JOptionPane.INFORMATION_MESSAGE
            );
        } catch (Exception ex) {
            afficherErreur("Enregistrement impossible", ex.getMessage());
        }
    }

    private void suspendreConsultation() {
        try {
            consultationCourante = service.suspendreConsultation(consultationCourante.getId());
            txtRecapitulatif.append("\n\nConsultation suspendue.");
            actualiserStatut();
            actualiserResume();
        } catch (Exception ex) {
            afficherErreur("Suspension impossible", ex.getMessage());
        }
    }

    private void reprendreConsultation() {
        String rdv = JOptionPane.showInputDialog(
                this,
                "Identifiant du prochain rendez-vous :",
                "Reprendre la consultation",
                JOptionPane.QUESTION_MESSAGE
        );
        if (rdv == null || rdv.isBlank()) {
            return;
        }

        try {
            consultationCourante = service.reprendreConsultation(
                    consultationCourante.getId(),
                    Long.parseLong(rdv.trim())
            );
            txtRecapitulatif.append("\nConsultation reprise sur le RDV #" + rdv.trim() + ".");
            actualiserStatut();
            actualiserResume();
            actualiserRecapitulatif();
        } catch (NumberFormatException ex) {
            afficherErreur("RDV invalide", "Veuillez saisir un identifiant numérique.");
        } catch (Exception ex) {
            afficherErreur("Reprise impossible", ex.getMessage());
        }
    }

    private void terminerConsultation() {
        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Voulez-vous terminer cette consultation ?",
                "Terminer la consultation",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            consultationCourante = service.terminerConsultation(consultationCourante.getId());
            txtRecapitulatif.append("\n\nConsultation terminée.");
            actualiserStatut();
        } catch (Exception ex) {
            afficherErreur("Impossible de terminer la consultation", ex.getMessage());
        }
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

        try {
            consultationCourante = service.annulerConsultation(consultationCourante.getId());
            txtRecapitulatif.append("\n\nConsultation annulée.");
            actualiserStatut();
        } catch (Exception ex) {
            afficherErreur("Annulation impossible", ex.getMessage());
        }
    }

    private void actualiserResume() throws SQLException {
        lblRdv.setText(consultationCourante.getRdvId() == null
                ? "Sans RDV"
                : "RDV #" + consultationCourante.getRdvId());
        nombreActes = service.listerInterventions(consultationCourante.getId()).size();
        lblNombreActes.setText(String.valueOf(nombreActes));

        BigDecimal total = service.calculerTotalConsultation(consultationCourante.getId());
        lblTotal.setText(total.setScale(2).toPlainString() + " MAD");
    }

    private void actualiserRecapitulatif() throws SQLException {
        List<Intervention> interventions = service.listerInterventions(consultationCourante.getId());
        txtRecapitulatif.setText("Consultation #" + consultationCourante.getId()
                + "\nDossier médical : " + consultationCourante.getDossierId()
                + "\nRendez-vous : " + (consultationCourante.getRdvId() == null
                ? "Sans rendez-vous"
                : "#" + consultationCourante.getRdvId())
                + "\n\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━\nACTES RÉALISÉS\n");
        if (interventions.isEmpty()) {
            txtRecapitulatif.append("Aucun acte enregistré.");
            return;
        }
        for (Intervention intervention : interventions) {
            txtRecapitulatif.append("\n• " + intervention.getLibelleActeSnapshot()
                    + (intervention.getDent() == null ? "" : " — Dent " + intervention.getDent())
                    + " × " + intervention.getQuantite()
                    + " : " + intervention.getSousTotal().setScale(2).toPlainString() + " MAD");
        }
    }

    private void actualiserStatut() {
        String statut = consultationCourante.getStatut();
        lblConsultation.setText("Consultation #" + consultationCourante.getId());

        if ("SUSPENDUE".equals(statut)) {
            actualiserBadge("SUSPENDUE", UiColors.WARNING);
            btnSuspendre.setEnabled(false);
            btnReprendre.setEnabled(true);
            btnTerminer.setEnabled(false);
            btnAnnuler.setEnabled(true);
            btnAjouter.setEnabled(false);
            btnEnregistrerObservation.setEnabled(true);
        } else if ("TERMINEE".equals(statut)) {
            actualiserBadge("TERMINÉE", UiColors.SUCCESS);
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

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "false");
        SwingUtilities.invokeLater(() -> {
            UiTheme.install();
            if (SessionManager.getCurrentUserLogin() == null) {
                SessionManager.login("demo", "MEDECIN", 1L);
            }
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
                frame.setSize(new Dimension(1050, 760));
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
