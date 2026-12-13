package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.DossierMedical;
import ma.dentalsoft.domain.Patient;
import ma.dentalsoft.service.api.DossierMedicalService;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class DossierMedicalDialog extends JDialog {

    private final DossierMedicalService dossierService;
    private final Patient patient;
    private final JTextArea zoneObservations = new JTextArea();
    private DossierMedical dossierActuel;

    public DossierMedicalDialog(Frame parent, Patient patient, DossierMedicalService dossierService) {
        super(parent, "Dossier Médical - " + patient.getNomComplet(), true);
        this.patient = patient;
        this.dossierService = dossierService;

        setSize(600, 500);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));

        initUI();
        chargerDossier();
    }

    private void initUI() {
        JPanel entete = new JPanel(new BorderLayout());
        entete.setBorder(new EmptyBorder(15, 20, 15, 20));
        entete.setBackground(UiColors.SURFACE);

        JLabel titre = new JLabel("Dossier Médical : " + patient.getNom() + " " + patient.getPrenom());
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        entete.add(titre, BorderLayout.WEST);
        add(entete, BorderLayout.NORTH);

        JPanel centre = new JPanel(new BorderLayout(0, 10));
        centre.setBorder(new EmptyBorder(0, 20, 0, 20));
        centre.setOpaque(false);

        JLabel labelObs = new JLabel("Observations cliniques (Confidentiel - Médecin uniquement)");
        labelObs.setFont(UiTypography.label());
        centre.add(labelObs, BorderLayout.NORTH);

        zoneObservations.setLineWrap(true);
        zoneObservations.setWrapStyleWord(true);
        zoneObservations.setFont(UiTypography.body());
        JScrollPane scroll = new JScrollPane(zoneObservations);
        centre.add(scroll, BorderLayout.CENTER);

        add(centre, BorderLayout.CENTER);

        JPanel bas = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bas.setBorder(new EmptyBorder(10, 20, 15, 20));
        bas.setOpaque(false);

        JButton btnFermer = ButtonFactory.create("Fermer", ButtonStyles.OUTLINED);
        JButton btnSauvegarder = ButtonFactory.create("Sauvegarder", ButtonStyles.PRIMARY);

        btnFermer.addActionListener(e -> dispose());
        btnSauvegarder.addActionListener(e -> sauvegarder());

        bas.add(btnFermer);
        bas.add(btnSauvegarder);
        add(bas, BorderLayout.SOUTH);
    }

    private void chargerDossier() {
        try {
            dossierActuel = dossierService.trouverParPatientId(patient.getId());
            zoneObservations.setText(dossierActuel.getObservations() != null ? dossierActuel.getObservations() : "");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            dispose();
        }
    }

    private void sauvegarder() {
        try {
            dossierService.modifierObservations(dossierActuel.getId(), zoneObservations.getText());
            JOptionPane.showMessageDialog(this, "Dossier mis à jour.", "Succès", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }
}