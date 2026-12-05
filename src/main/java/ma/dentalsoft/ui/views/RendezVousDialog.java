package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.service.api.RendezVousService;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Boîte de dialogue pour créer un nouveau rendez-vous.
 */
public class RendezVousDialog extends JDialog {

    private final RendezVousService service;
    private final Long medecinId;
    private final Long dossierId; // Pour l'instant, on le passe en paramètre

    // Composants
    private JTextField txtDateDebut;
    private JTextField txtHeureDebut;
    private JTextField txtHeureFin;
    private JTextField txtMotif;
    private JButton btnEnregistrer;
    private JButton btnAnnuler;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HEURE_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    public RendezVousDialog(JFrame parent, RendezVousService service, Long medecinId, Long dossierId) {
        super(parent, "Nouveau Rendez-vous", true);
        this.service = service;
        this.medecinId = medecinId;
        this.dossierId = dossierId;
        initComponents();
        setSize(400, 300);
        setLocationRelativeTo(parent);
    }

    private void initComponents() {
        setLayout(new BorderLayout(10, 10));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        // --- Formulaire ---
        JPanel panelForm = new JPanel(new GridBagLayout());
        panelForm.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Date
        gbc.gridx = 0; gbc.gridy = 0;
        panelForm.add(new JLabel("Date (jj/mm/aaaa) :"), gbc);
        gbc.gridx = 1;
        txtDateDebut = new JTextField(15);
        txtDateDebut.setText(LocalDate.now().format(DATE_FORMAT));
        panelForm.add(txtDateDebut, gbc);

        // Heure début
        gbc.gridx = 0; gbc.gridy = 1;
        panelForm.add(new JLabel("Heure début (HH:mm) :"), gbc);
        gbc.gridx = 1;
        txtHeureDebut = new JTextField(15);
        txtHeureDebut.setText("09:00");
        panelForm.add(txtHeureDebut, gbc);

        // Heure fin
        gbc.gridx = 0; gbc.gridy = 2;
        panelForm.add(new JLabel("Heure fin (HH:mm) :"), gbc);
        gbc.gridx = 1;
        txtHeureFin = new JTextField(15);
        txtHeureFin.setText("09:30");
        panelForm.add(txtHeureFin, gbc);

        // Motif
        gbc.gridx = 0; gbc.gridy = 3;
        panelForm.add(new JLabel("Motif :"), gbc);
        gbc.gridx = 1;
        txtMotif = new JTextField(15);
        panelForm.add(txtMotif, gbc);

        // --- Boutons ---
        JPanel panelBoutons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnEnregistrer = new JButton("Enregistrer");
        btnAnnuler = new JButton("Annuler");
        panelBoutons.add(btnEnregistrer);
        panelBoutons.add(btnAnnuler);

        // --- Ajout ---
        add(panelForm, BorderLayout.CENTER);
        add(panelBoutons, BorderLayout.SOUTH);

        // --- Écouteurs ---
        btnEnregistrer.addActionListener(e -> enregistrer());
        btnAnnuler.addActionListener(e -> dispose());
    }

    private void enregistrer() {
        try {
            // Récupérer les valeurs
            LocalDate date = LocalDate.parse(txtDateDebut.getText().trim(), DATE_FORMAT);
            LocalTime heureDebut = LocalTime.parse(txtHeureDebut.getText().trim(), HEURE_FORMAT);
            LocalTime heureFin = LocalTime.parse(txtHeureFin.getText().trim(), HEURE_FORMAT);

            LocalDateTime debut = LocalDateTime.of(date, heureDebut);
            LocalDateTime fin = LocalDateTime.of(date, heureFin);

            // Créer le RDV
            RendezVous rdv = new RendezVous();
            rdv.setDossierId(dossierId);
            rdv.setMedecinId(medecinId);
            rdv.setDebut(debut);
            rdv.setFin(fin);
            rdv.setMotif(txtMotif.getText().trim());
            rdv.setStatut("PLANIFIE");

            // Appeler le service
            service.planifier(rdv, 1L); // TODO: remplacer par l'ID de l'utilisateur connecté

            JOptionPane.showMessageDialog(this, "RDV créé avec succès.", "Succès", JOptionPane.INFORMATION_MESSAGE);
            dispose();

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Erreur : " + ex.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }
}