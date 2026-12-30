package ma.dentalsoft.ui.views;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.StatutDocumentMedical;
import ma.dentalsoft.dto.CertificatMedicalDTO;
import ma.dentalsoft.dto.CertificatMedicalSaisieDTO;
import ma.dentalsoft.service.CertificatMedicalService;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTheme;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.print.PrinterException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.ExecutionException;

public final class CertificatMedicalDialog extends JDialog {
    private final long consultationId;
    private final long dossierId;
    private final boolean consultationAnnulee;
    private final CertificatMedicalService service;
    private final TableauCertificatsModel historiqueModel = new TableauCertificatsModel();
    private final JTable tableauHistorique = new JTable(historiqueModel);
    private final JTextField txtDateDebut = new JTextField(DisplayFormats.formatDate(LocalDate.now()));
    private final JTextField txtDateFin = new JTextField(DisplayFormats.formatDate(LocalDate.now()));
    private final JTextArea txtMotif = new JTextArea(4, 32);
    private final JTextArea txtNote = new JTextArea(4, 32);
    private final JLabel lblDuree = new JLabel();
    private final JLabel lblMode = new JLabel("Nouveau certificat");
    private final JButton btnEnregistrer = ButtonFactory.create("Créer le certificat", ButtonStyles.PRIMARY);
    private final JButton btnModifier = ButtonFactory.create("Modifier la sélection", ButtonStyles.OUTLINED);
    private final JButton btnAnnuler = ButtonFactory.create("Annuler le certificat", ButtonStyles.DANGER);
    private final JButton btnImprimer = ButtonFactory.create("Imprimer", ButtonStyles.OUTLINED);
    private final JButton btnNouveau = ButtonFactory.create("Nouveau certificat", ButtonStyles.SECONDARY);
    private JTabbedPane onglets;
    private Long certificatEnCoursModification;
    private List<CertificatMedicalDTO> historique = List.of();

    public CertificatMedicalDialog(Window owner, long consultationId, long dossierId, String statutConsultation)
            throws SQLException {
        super(owner, "Certificats — consultation #" + consultationId, ModalityType.APPLICATION_MODAL);
        UiTheme.install();
        this.consultationId = consultationId;
        this.dossierId = dossierId;
        consultationAnnulee = "ANNULEE".equals(statutConsultation);
        service = ApplicationContext.getInstance().getCertificatMedicalService();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new java.awt.Dimension(820, 560));
        setSize(ma.dentalsoft.ui.theme.UiTheme.fitToScreen(980, 670));
        setLocationRelativeTo(owner);
        setContentPane(creerContenu());
        if (UiTheme.isDarkMode()) {
            UiTheme.applyThemeToTree(this);
        }
        btnEnregistrer.setEnabled(!consultationAnnulee);
        actualiserDuree();
        SwingUtilities.invokeLater(this::chargerHistorique);
    }

    private JPanel creerContenu() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        root.setBackground(UiColors.BACKGROUND);

        JLabel titre = new JLabel("Certificats médicaux — consultation #" + consultationId);
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sousTitre = new JLabel("Dossier médical #" + dossierId
                + " — la durée est calculée à partir des dates inclusives.");
        sousTitre.setFont(UiTypography.body());
        sousTitre.setForeground(UiColors.SECONDARY);
        JPanel entete = new JPanel(new GridLayout(2, 1, 0, 4));
        entete.setOpaque(false);
        entete.add(titre);
        entete.add(sousTitre);
        root.add(entete, BorderLayout.NORTH);

        onglets = new JTabbedPane();
        onglets.addTab("Rédiger", creerOngletRedaction());
        onglets.addTab("Historique", creerOngletHistorique());
        root.add(onglets, BorderLayout.CENTER);

        JButton btnFermer = ButtonFactory.create("Fermer", ButtonStyles.SECONDARY);
        btnFermer.addActionListener(event -> dispose());
        JPanel pied = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pied.setOpaque(false);
        pied.add(btnFermer);
        root.add(pied, BorderLayout.SOUTH);
        return root;
    }

    private JPanel creerOngletRedaction() {
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(BorderFactory.createEmptyBorder(14, 8, 8, 8));
        root.setOpaque(false);

        JPanel dates = new JPanel(new GridLayout(0, 2, 10, 8));
        dates.setOpaque(false);
        dates.add(new JLabel("Date de début (jj/mm/aaaa)"));
        dates.add(txtDateDebut);
        dates.add(new JLabel("Date de fin (jj/mm/aaaa)"));
        dates.add(txtDateFin);
        dates.add(new JLabel("Durée calculée"));
        dates.add(lblDuree);

        txtMotif.setLineWrap(true);
        txtMotif.setWrapStyleWord(true);
        txtNote.setLineWrap(true);
        txtNote.setWrapStyleWord(true);
        JPanel textes = new JPanel(new GridLayout(0, 1, 0, 8));
        textes.setOpaque(false);
        textes.add(creerChamp("Motif du certificat", txtMotif));
        textes.add(creerChamp("Note du médecin (facultative)", txtNote));

        DocumentListener datesListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                actualiserDuree();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                actualiserDuree();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                actualiserDuree();
            }
        };
        txtDateDebut.getDocument().addDocumentListener(datesListener);
        txtDateFin.getDocument().addDocumentListener(datesListener);

        JPanel formulaire = new JPanel(new BorderLayout(0, 12));
        formulaire.setOpaque(false);
        formulaire.add(dates, BorderLayout.NORTH);
        formulaire.add(textes, BorderLayout.CENTER);

        btnEnregistrer.addActionListener(event -> enregistrer());
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        lblMode.setFont(UiTypography.label());
        lblMode.setForeground(UiColors.SECONDARY);
        JButton btnSignerDirect = new ma.dentalsoft.ui.components.PillButton("✍ Signer", ma.dentalsoft.ui.components.PillButton.Style.OUTLINED);
        btnSignerDirect.addActionListener(event -> {
            var u = ma.dentalsoft.session.SessionManager.getInstance().getUtilisateur();
            new ma.dentalsoft.ui.components.SignaturePadDialog(this, u != null ? u.getLogin() : "praticien").setVisible(true);
        });
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        boutons.setOpaque(false);
        boutons.add(btnSignerDirect);
        boutons.add(btnEnregistrer);
        actions.add(lblMode, BorderLayout.WEST);
        actions.add(boutons, BorderLayout.EAST);

        root.add(formulaire, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        return root;
    }

    private JPanel creerChamp(String libelle, JTextArea saisie) {
        JPanel champ = new JPanel(new BorderLayout(0, 5));
        champ.setOpaque(false);
        JLabel label = new JLabel(libelle);
        label.setFont(UiTypography.label());
        label.setForeground(UiColors.SECONDARY);
        champ.add(label, BorderLayout.NORTH);
        champ.add(new JScrollPane(saisie), BorderLayout.CENTER);
        return champ;
    }

    private JPanel creerOngletHistorique() {
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(BorderFactory.createEmptyBorder(14, 8, 8, 8));
        root.setOpaque(false);
        tableauHistorique.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableauHistorique.setRowHeight(28);
        tableauHistorique.setFillsViewportHeight(true);
        tableauHistorique.getSelectionModel().addListSelectionListener(event -> actualiserActionsHistorique());
        root.add(new JScrollPane(tableauHistorique), BorderLayout.CENTER);

        btnModifier.addActionListener(event -> chargerPourModification());
        btnAnnuler.addActionListener(event -> annulerSelection());
        btnImprimer.addActionListener(event -> imprimerSelection());
        JButton btnSignerApercu = new ma.dentalsoft.ui.components.PillButton("✍ Aperçu, Signer & PDF", ma.dentalsoft.ui.components.PillButton.Style.TEAL_PRIMARY);
        btnSignerApercu.addActionListener(event -> {
            int row = tableauHistorique.getSelectedRow();
            if (row < 0 || row >= historique.size()) {
                JOptionPane.showMessageDialog(this, "Sélectionnez un certificat dans l'historique.", "Aperçu & Signature", JOptionPane.WARNING_MESSAGE);
                return;
            }
            ApercuDocumentMedicalDialog.ouvrirCertificat(this, historique.get(row));
        });
        JButton btnActualiser = ButtonFactory.create("Actualiser", ButtonStyles.OUTLINED);
        btnActualiser.addActionListener(event -> actualiserHistoriqueAvecErreur());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(btnActualiser);
        actions.add(btnModifier);
        actions.add(btnAnnuler);
        actions.add(btnSignerApercu);
        actions.add(btnImprimer);
        root.add(actions, BorderLayout.SOUTH);
        actualiserActionsHistorique();
        return root;
    }

    private void enregistrer() {
        try {
            LocalDate debut = LocalDate.parse(txtDateDebut.getText().trim(),
                    java.time.format.DateTimeFormatter.ofPattern("dd/MM/uuuu")
                            .withResolverStyle(java.time.format.ResolverStyle.STRICT));
            LocalDate fin = LocalDate.parse(txtDateFin.getText().trim(),
                    java.time.format.DateTimeFormatter.ofPattern("dd/MM/uuuu")
                            .withResolverStyle(java.time.format.ResolverStyle.STRICT));
            CertificatMedicalSaisieDTO saisie = new CertificatMedicalSaisieDTO(
                    consultationId, debut, fin, txtMotif.getText(), txtNote.getText());
            Long idModification = certificatEnCoursModification;
            executerOperation("Enregistrement impossible",
                    () -> idModification == null ? service.creer(saisie)
                            : service.modifier(idModification, saisie),
                    enregistre -> {
                        nouveauCertificat();
                        JOptionPane.showMessageDialog(this, "Certificat #" + enregistre.id() + " enregistré.",
                                "Certificat médical", JOptionPane.INFORMATION_MESSAGE);
                        chargerHistorique();
                    });
        } catch (DateTimeParseException ex) {
            afficherErreur("Date invalide", "Saisissez les dates au format jj/mm/aaaa.");
        } catch (RuntimeException ex) {
            afficherErreur("Enregistrement impossible", ex.getMessage());
        }
    }

    private void chargerPourModification() {
        CertificatMedicalDTO selection = certificatSelectionne();
        if (selection == null || selection.statut() != StatutDocumentMedical.ACTIF || consultationAnnulee) {
            return;
        }
        certificatEnCoursModification = selection.id();
        txtDateDebut.setText(DisplayFormats.formatDate(selection.dateDebut()));
        txtDateFin.setText(DisplayFormats.formatDate(selection.dateFin()));
        txtMotif.setText(selection.motif());
        txtNote.setText(selection.noteMedecin() == null ? "" : selection.noteMedecin());
        btnEnregistrer.setText("Enregistrer les modifications");
        lblMode.setText("Modification du certificat #" + selection.id());
        onglets.setSelectedIndex(0);
    }

    private void annulerSelection() {
        CertificatMedicalDTO selection = certificatSelectionne();
        if (selection == null || selection.statut() != StatutDocumentMedical.ACTIF) {
            return;
        }
        String motif = JOptionPane.showInputDialog(this,
                "Motif de l'annulation :", "Annuler le certificat", JOptionPane.QUESTION_MESSAGE);
        if (motif == null) {
            return;
        }
        executerOperation("Annulation impossible",
                () -> service.annuler(selection.id(), motif),
                resultat -> SwingUtilities.invokeLater(this::chargerHistorique));
    }

    private void nouveauCertificat() {
        certificatEnCoursModification = null;
        txtDateDebut.setText(DisplayFormats.formatDate(LocalDate.now()));
        txtDateFin.setText(DisplayFormats.formatDate(LocalDate.now()));
        txtMotif.setText("");
        txtNote.setText("");
        btnEnregistrer.setText("Créer le certificat");
        btnEnregistrer.setEnabled(!consultationAnnulee);
        lblMode.setText("Nouveau certificat");
        actualiserDuree();
    }

    private void actualiserDuree() {
        try {
            LocalDate debut = LocalDate.parse(txtDateDebut.getText().trim(),
                    java.time.format.DateTimeFormatter.ofPattern("dd/MM/uuuu")
                            .withResolverStyle(java.time.format.ResolverStyle.STRICT));
            LocalDate fin = LocalDate.parse(txtDateFin.getText().trim(),
                    java.time.format.DateTimeFormatter.ofPattern("dd/MM/uuuu")
                            .withResolverStyle(java.time.format.ResolverStyle.STRICT));
            long duree = java.time.temporal.ChronoUnit.DAYS.between(debut, fin) + 1;
            if (duree <= 0) {
                lblDuree.setText("Dates invalides");
                lblDuree.setForeground(UiColors.DANGER);
                return;
            }
            lblDuree.setText(duree + (duree == 1 ? " jour" : " jours"));
            lblDuree.setForeground(UiColors.SUCCESS);
        } catch (DateTimeParseException | NullPointerException ex) {
            lblDuree.setText("Saisir les deux dates");
            lblDuree.setForeground(UiColors.SECONDARY);
        }
    }

    private void actualiserHistoriqueAvecErreur() {
        chargerHistorique();
    }

    private void chargerHistorique() {
        lblMode.setText("Chargement de l'historique…");
        setChargement(true);
        new SwingWorker<List<CertificatMedicalDTO>, Void>() {
            @Override
            protected List<CertificatMedicalDTO> doInBackground() throws Exception {
                return service.listerParConsultation(consultationId);
            }

            @Override
            protected void done() {
                try {
                    historique = get();
                    historiqueModel.setCertificats(historique);
                    lblMode.setText(certificatEnCoursModification == null
                            ? "Nouveau certificat" : "Modification du certificat #" + certificatEnCoursModification);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    afficherErreur("Chargement interrompu", "Le chargement des certificats a été interrompu.");
                } catch (ExecutionException ex) {
                    afficherErreur("Historique indisponible", messageErreur(ex.getCause()));
                } finally {
                    setChargement(false);
                }
            }
        }.execute();
    }

    private <T> void executerOperation(String titreErreur,
                                       TacheDocument<T> tache,
                                       java.util.function.Consumer<T> succes) {
        setChargement(true);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return tache.executer();
            }

            @Override
            protected void done() {
                try {
                    succes.accept(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    afficherErreur(titreErreur, "L'opération a été interrompue.");
                } catch (ExecutionException ex) {
                    afficherErreur(titreErreur, messageErreur(ex.getCause()));
                } finally {
                    setChargement(false);
                }
            }
        }.execute();
    }

    private void setChargement(boolean chargement) {
        tableauHistorique.setEnabled(!chargement);
        btnNouveau.setEnabled(!chargement);
        if (chargement) {
            btnEnregistrer.setEnabled(false);
            btnModifier.setEnabled(false);
            btnAnnuler.setEnabled(false);
            btnImprimer.setEnabled(false);
        } else {
            btnEnregistrer.setEnabled(!consultationAnnulee);
            actualiserActionsHistorique();
        }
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
        return message == null || message.isBlank() ? "Une erreur inattendue est survenue." : message;
    }

    @FunctionalInterface
    private interface TacheDocument<T> {
        T executer() throws Exception;
    }

    private void actualiserActionsHistorique() {
        CertificatMedicalDTO selection = certificatSelectionne();
        boolean actif = selection != null && selection.statut() == StatutDocumentMedical.ACTIF;
        btnModifier.setEnabled(actif && !consultationAnnulee);
        btnAnnuler.setEnabled(actif);
        btnImprimer.setEnabled(selection != null);
    }

    private void imprimerSelection() {
        CertificatMedicalDTO selection = certificatSelectionne();
        if (selection == null) {
            return;
        }
        String contenu = "CERTIFICAT MÉDICAL\n\n"
                + "Consultation : #" + selection.consultationId() + "\n"
                + "Dossier médical : #" + selection.dossierId() + "\n"
                + "Date d'émission : " + DisplayFormats.formatDate(selection.dateEmission()) + "\n\n"
                + "Je soussigné(e), médecin du cabinet, certifie que le patient concerné "
                + "nécessite un repos médical pour le motif suivant :\n\n"
                + selection.motif() + "\n\n"
                + "Période : du " + DisplayFormats.formatDate(selection.dateDebut())
                + " au " + DisplayFormats.formatDate(selection.dateFin())
                + " inclus (" + selection.dureeJours() + " jours).\n\n"
                + "État : " + selection.statut() + "\n\n"
                + "Fait le " + DisplayFormats.formatDate(selection.dateEmission()) + "\n\n"
                + "Signature et cachet du médecin : ______________________________";
        JTextArea document = new JTextArea(contenu);
        try {
            if (document.print(null, new java.text.MessageFormat("Certificat médical DentalSoft"),
                    true, null, null, true)) {
                JOptionPane.showMessageDialog(this, "Impression envoyée.",
                        "Certificat médical", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (PrinterException ex) {
            afficherErreur("Impression impossible", ex.getMessage());
        }
    }

    private CertificatMedicalDTO certificatSelectionne() {
        int ligne = tableauHistorique.getSelectedRow();
        return ligne < 0 ? null
                : historiqueModel.getCertificat(tableauHistorique.convertRowIndexToModel(ligne));
    }

    private void afficherErreur(String titre, String message) {
        JOptionPane.showMessageDialog(this, message, titre, JOptionPane.ERROR_MESSAGE);
    }

    private static final class TableauCertificatsModel extends AbstractTableModel {
        private static final String[] COLONNES = {"ID", "Émis le", "Période", "Jours", "Motif", "État"};
        private List<CertificatMedicalDTO> certificats = List.of();

        private void setCertificats(List<CertificatMedicalDTO> certificats) {
            this.certificats = List.copyOf(certificats);
            fireTableDataChanged();
        }

        private CertificatMedicalDTO getCertificat(int ligne) {
            return certificats.get(ligne);
        }

        @Override
        public int getRowCount() {
            return certificats.size();
        }

        @Override
        public int getColumnCount() {
            return COLONNES.length;
        }

        @Override
        public String getColumnName(int colonne) {
            return COLONNES[colonne];
        }

        @Override
        public Object getValueAt(int ligne, int colonne) {
            CertificatMedicalDTO certificat = certificats.get(ligne);
            return switch (colonne) {
                case 0 -> certificat.id();
                case 1 -> DisplayFormats.formatDate(certificat.dateEmission());
                case 2 -> DisplayFormats.formatDate(certificat.dateDebut())
                        + " — " + DisplayFormats.formatDate(certificat.dateFin());
                case 3 -> certificat.dureeJours();
                case 4 -> certificat.motif();
                case 5 -> certificat.statut();
                default -> throw new IndexOutOfBoundsException("Colonne inconnue : " + colonne);
            };
        }
    }
}
