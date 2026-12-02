package ma.dentalsoft.ui.views;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.dto.MedicamentDTO;
import ma.dentalsoft.dto.OrdonnanceDTO;
import ma.dentalsoft.dto.OrdonnanceDemandeDTO;
import ma.dentalsoft.dto.PrescriptionDTO;
import ma.dentalsoft.dto.PrescriptionSaisieDTO;
import ma.dentalsoft.service.MedicamentService;
import ma.dentalsoft.service.OrdonnanceService;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTheme;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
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
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public final class OrdonnanceDialog extends JDialog {
    private final long consultationId;
    private final long dossierId;
    private final boolean consultationAnnulee;
    private final OrdonnanceService ordonnanceService;
    private final MedicamentService medicamentService;
    private final List<PrescriptionSaisieDTO> lignesBrouillon = new ArrayList<>();
    private final TableauPrescriptionsModel lignesModel = new TableauPrescriptionsModel();
    private final TableauOrdonnancesModel historiqueModel = new TableauOrdonnancesModel();
    private final JTable tableauLignes = new JTable(lignesModel);
    private final JTable tableauHistorique = new JTable(historiqueModel);
    private final JTextField txtDate = new JTextField(LocalDate.now().toString());
    private final JComboBox<MedicamentDTO> cmbMedicament = new JComboBox<>();
    private final JTextField txtPosologie = new JTextField();
    private final JTextField txtQuantite = new JTextField("1");
    private final JTextField txtDuree = new JTextField("1");
    private final JTextArea txtInstructions = new JTextArea(2, 24);
    private final JButton btnEnregistrer = ButtonFactory.create("Créer l'ordonnance", ButtonStyles.PRIMARY);
    private final JButton btnModifier = ButtonFactory.create("Modifier la sélection", ButtonStyles.OUTLINED);
    private final JButton btnAnnuler = ButtonFactory.create("Annuler l'ordonnance", ButtonStyles.DANGER);
    private final JButton btnNouvelle = ButtonFactory.create("Nouvelle ordonnance", ButtonStyles.SECONDARY);
    private final JLabel lblMode = new JLabel("Nouvelle ordonnance");
    private JTabbedPane onglets;
    private Long ordonnanceEnCoursModification;
    private List<MedicamentDTO> medicaments = List.of();
    private List<OrdonnanceDTO> historique = List.of();

    public OrdonnanceDialog(Window owner, long consultationId, long dossierId, String statutConsultation)
            throws SQLException {
        super(owner, "Ordonnances — consultation #" + consultationId, ModalityType.APPLICATION_MODAL);
        UiTheme.install();
        this.consultationId = consultationId;
        this.dossierId = dossierId;
        consultationAnnulee = "ANNULEE".equals(statutConsultation);
        ApplicationContext context = ApplicationContext.getInstance();
        ordonnanceService = context.getOrdonnanceService();
        medicamentService = context.getMedicamentService();

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new java.awt.Dimension(850, 580));
        setSize(1050, 700);
        setLocationRelativeTo(owner);
        setContentPane(creerContenu());
        actualiserMedicaments();
        actualiserHistorique();
        btnEnregistrer.setEnabled(!consultationAnnulee);
    }

    private JPanel creerContenu() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        root.setBackground(UiColors.BACKGROUND);

        JLabel titre = new JLabel("Ordonnances de la consultation #" + consultationId);
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sousTitre = new JLabel("Dossier médical #" + dossierId
                + " — les médicaments prescrits sont conservés comme instantanés.");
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

        JPanel formulaire = new JPanel(new GridLayout(0, 2, 10, 8));
        formulaire.setOpaque(false);
        cmbMedicament.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    javax.swing.JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus
            ) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof MedicamentDTO medicament) {
                    setText(medicament.nom() + " — " + medicament.forme() + " — " + medicament.dosage());
                }
                return this;
            }
        });
        txtInstructions.setLineWrap(true);
        txtInstructions.setWrapStyleWord(true);

        formulaire.add(new JLabel("Date de l'ordonnance (AAAA-MM-JJ)"));
        formulaire.add(txtDate);
        formulaire.add(new JLabel("Médicament"));
        JPanel choixMedicament = new JPanel(new BorderLayout(6, 0));
        choixMedicament.setOpaque(false);
        choixMedicament.add(cmbMedicament, BorderLayout.CENTER);
        JButton btnGererMedicaments = ButtonFactory.create("Gérer", ButtonStyles.OUTLINED);
        btnGererMedicaments.addActionListener(event -> ouvrirCatalogueMedicaments());
        choixMedicament.add(btnGererMedicaments, BorderLayout.EAST);
        formulaire.add(choixMedicament);
        formulaire.add(new JLabel("Posologie"));
        formulaire.add(txtPosologie);
        formulaire.add(new JLabel("Quantité"));
        formulaire.add(txtQuantite);
        formulaire.add(new JLabel("Durée (jours)"));
        formulaire.add(txtDuree);
        formulaire.add(new JLabel("Instructions"));
        formulaire.add(new JScrollPane(txtInstructions));

        JButton btnAjouterLigne = ButtonFactory.create("Ajouter le médicament", ButtonStyles.OUTLINED);
        btnAjouterLigne.addActionListener(event -> ajouterLigne());
        JButton btnRetirerLigne = ButtonFactory.create("Retirer la ligne", ButtonStyles.DANGER);
        btnRetirerLigne.addActionListener(event -> retirerLigne());
        JPanel actionsLignes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionsLignes.setOpaque(false);
        actionsLignes.add(btnAjouterLigne);
        actionsLignes.add(btnRetirerLigne);

        tableauLignes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableauLignes.setRowHeight(26);
        tableauLignes.setFillsViewportHeight(true);

        JPanel centre = new JPanel(new BorderLayout(0, 8));
        centre.setOpaque(false);
        centre.add(actionsLignes, BorderLayout.NORTH);
        centre.add(new JScrollPane(tableauLignes), BorderLayout.CENTER);

        btnEnregistrer.addActionListener(event -> enregistrer());
        btnNouvelle.addActionListener(event -> nouvelleOrdonnance());
        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        lblMode.setFont(UiTypography.label());
        lblMode.setForeground(UiColors.SECONDARY);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(btnNouvelle);
        actions.add(btnEnregistrer);
        bas.add(lblMode, BorderLayout.WEST);
        bas.add(actions, BorderLayout.EAST);

        root.add(formulaire, BorderLayout.NORTH);
        root.add(centre, BorderLayout.CENTER);
        root.add(bas, BorderLayout.SOUTH);
        return root;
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
        JButton btnActualiser = ButtonFactory.create("Actualiser", ButtonStyles.OUTLINED);
        btnActualiser.addActionListener(event -> actualiserHistoriqueAvecErreur());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(btnActualiser);
        actions.add(btnModifier);
        actions.add(btnAnnuler);
        root.add(actions, BorderLayout.SOUTH);
        actualiserActionsHistorique();
        return root;
    }

    private void ajouterLigne() {
        try {
            MedicamentDTO medicament = (MedicamentDTO) cmbMedicament.getSelectedItem();
            if (medicament == null) {
                throw new IllegalStateException("Ajoutez d'abord un médicament actif au catalogue.");
            }
            int quantite = Integer.parseInt(txtQuantite.getText().trim());
            int duree = Integer.parseInt(txtDuree.getText().trim());
            lignesBrouillon.add(new PrescriptionSaisieDTO(medicament.id(),
                    txtPosologie.getText().trim(), quantite, duree, txtInstructions.getText().trim()));
            lignesModel.setLignes(lignesBrouillon, medicaments);
            txtPosologie.setText("");
            txtQuantite.setText("1");
            txtDuree.setText("1");
            txtInstructions.setText("");
        } catch (NumberFormatException ex) {
            afficherErreur("Saisie invalide", "La quantité et la durée doivent être des nombres entiers.");
        } catch (RuntimeException ex) {
            afficherErreur("Impossible d'ajouter la ligne", ex.getMessage());
        }
    }

    private void retirerLigne() {
        int ligne = tableauLignes.getSelectedRow();
        if (ligne < 0) {
            return;
        }
        lignesBrouillon.remove(tableauLignes.convertRowIndexToModel(ligne));
        lignesModel.setLignes(lignesBrouillon, medicaments);
    }

    private void enregistrer() {
        try {
            LocalDate date = txtDate.getText().isBlank()
                    ? null : LocalDate.parse(txtDate.getText().trim());
            OrdonnanceDTO enregistree;
            if (ordonnanceEnCoursModification == null) {
                enregistree = ordonnanceService.creer(new OrdonnanceDemandeDTO(
                        consultationId, date, List.copyOf(lignesBrouillon)));
            } else {
                enregistree = ordonnanceService.modifier(
                        ordonnanceEnCoursModification, date, List.copyOf(lignesBrouillon));
            }
            actualiserHistorique();
            nouvelleOrdonnance();
            JOptionPane.showMessageDialog(this, "Ordonnance #" + enregistree.id() + " enregistrée.",
                    "Ordonnance", JOptionPane.INFORMATION_MESSAGE);
        } catch (DateTimeParseException ex) {
            afficherErreur("Date invalide", "Saisissez une date au format AAAA-MM-JJ.");
        } catch (SQLException | RuntimeException ex) {
            afficherErreur("Enregistrement impossible", ex.getMessage());
        }
    }

    private void chargerPourModification() {
        OrdonnanceDTO selection = ordonnanceSelectionnee();
        if (selection == null || selection.statut() != ma.dentalsoft.domain.StatutDocumentMedical.ACTIF
                || consultationAnnulee) {
            return;
        }
        ordonnanceEnCoursModification = selection.id();
        txtDate.setText(selection.dateOrdonnance().toString());
        lignesBrouillon.clear();
        for (PrescriptionDTO prescription : selection.prescriptions()) {
            lignesBrouillon.add(new PrescriptionSaisieDTO(prescription.medicamentId(),
                    prescription.posologie(), prescription.quantite(), prescription.dureeJours(),
                    prescription.instructions()));
        }
        lignesModel.setLignes(lignesBrouillon, medicaments);
        btnEnregistrer.setText("Enregistrer les modifications");
        lblMode.setText("Modification de l'ordonnance #" + selection.id());
        onglets.setSelectedIndex(0);
    }

    private void annulerSelection() {
        OrdonnanceDTO selection = ordonnanceSelectionnee();
        if (selection == null || selection.statut() != ma.dentalsoft.domain.StatutDocumentMedical.ACTIF) {
            return;
        }
        String motif = JOptionPane.showInputDialog(this,
                "Motif de l'annulation :", "Annuler l'ordonnance", JOptionPane.QUESTION_MESSAGE);
        if (motif == null) {
            return;
        }
        try {
            ordonnanceService.annuler(selection.id(), motif);
            actualiserHistorique();
        } catch (SQLException | RuntimeException ex) {
            afficherErreur("Annulation impossible", ex.getMessage());
        }
    }

    private void nouvelleOrdonnance() {
        ordonnanceEnCoursModification = null;
        txtDate.setText(LocalDate.now().toString());
        lignesBrouillon.clear();
        lignesModel.setLignes(lignesBrouillon, medicaments);
        btnEnregistrer.setText("Créer l'ordonnance");
        btnEnregistrer.setEnabled(!consultationAnnulee);
        lblMode.setText("Nouvelle ordonnance");
    }

    private void ouvrirCatalogueMedicaments() {
        try {
            new CatalogueMedicamentsDialog(this, medicamentService).setVisible(true);
            actualiserMedicaments();
        } catch (SQLException ex) {
            afficherErreur("Catalogue indisponible", ex.getMessage());
        }
    }

    private void actualiserMedicaments() throws SQLException {
        medicaments = medicamentService.listerActifs();
        cmbMedicament.removeAllItems();
        for (MedicamentDTO medicament : medicaments) {
            cmbMedicament.addItem(medicament);
        }
        lignesModel.setLignes(lignesBrouillon, medicaments);
    }

    private void actualiserHistorique() throws SQLException {
        historique = ordonnanceService.listerParConsultation(consultationId);
        historiqueModel.setOrdonnances(historique);
        actualiserActionsHistorique();
    }

    private void actualiserHistoriqueAvecErreur() {
        try {
            actualiserHistorique();
        } catch (SQLException | RuntimeException ex) {
            afficherErreur("Historique indisponible", ex.getMessage());
        }
    }

    private void actualiserActionsHistorique() {
        OrdonnanceDTO selection = ordonnanceSelectionnee();
        boolean active = selection != null
                && selection.statut() == ma.dentalsoft.domain.StatutDocumentMedical.ACTIF;
        btnModifier.setEnabled(active && !consultationAnnulee);
        btnAnnuler.setEnabled(active);
    }

    private OrdonnanceDTO ordonnanceSelectionnee() {
        int ligne = tableauHistorique.getSelectedRow();
        return ligne < 0 ? null : historiqueModel.getOrdonnance(tableauHistorique.convertRowIndexToModel(ligne));
    }

    private void afficherErreur(String titre, String message) {
        JOptionPane.showMessageDialog(this, message, titre, JOptionPane.ERROR_MESSAGE);
    }

    private static String nomMedicament(Long id, List<MedicamentDTO> medicaments) {
        return medicaments.stream().filter(medicament -> medicament.id().equals(id))
                .findFirst().map(medicament -> medicament.nom() + " — "
                        + medicament.forme() + " — " + medicament.dosage())
                .orElse("Médicament #" + id);
    }

    private static final class TableauPrescriptionsModel extends AbstractTableModel {
        private static final String[] COLONNES = {
                "Médicament", "Posologie", "Qté", "Jours", "Instructions"
        };
        private List<PrescriptionSaisieDTO> lignes = List.of();
        private List<MedicamentDTO> medicaments = List.of();

        private void setLignes(List<PrescriptionSaisieDTO> lignes, List<MedicamentDTO> medicaments) {
            this.lignes = List.copyOf(lignes);
            this.medicaments = List.copyOf(medicaments);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return lignes.size();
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
            PrescriptionSaisieDTO prescription = lignes.get(ligne);
            return switch (colonne) {
                case 0 -> nomMedicament(prescription.medicamentId(), medicaments);
                case 1 -> prescription.posologie();
                case 2 -> prescription.quantite();
                case 3 -> prescription.dureeJours();
                case 4 -> prescription.instructions();
                default -> throw new IndexOutOfBoundsException("Colonne inconnue : " + colonne);
            };
        }
    }

    private static final class TableauOrdonnancesModel extends AbstractTableModel {
        private static final String[] COLONNES = {"ID", "Date", "État", "Médicaments"};
        private List<OrdonnanceDTO> ordonnances = List.of();

        private void setOrdonnances(List<OrdonnanceDTO> ordonnances) {
            this.ordonnances = List.copyOf(ordonnances);
            fireTableDataChanged();
        }

        private OrdonnanceDTO getOrdonnance(int ligne) {
            return ordonnances.get(ligne);
        }

        @Override
        public int getRowCount() {
            return ordonnances.size();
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
            OrdonnanceDTO ordonnance = ordonnances.get(ligne);
            String medicaments = ordonnance.prescriptions().stream()
                    .map(PrescriptionDTO::nomMedicament).distinct()
                    .reduce((a, b) -> a + ", " + b).orElse("");
            return switch (colonne) {
                case 0 -> ordonnance.id();
                case 1 -> ordonnance.dateOrdonnance();
                case 2 -> ordonnance.statut();
                case 3 -> medicaments;
                default -> throw new IndexOutOfBoundsException("Colonne inconnue : " + colonne);
            };
        }
    }
}
