package ma.dentalsoft.ui.views;

import ma.dentalsoft.dto.DossierMedicalDTO;
import ma.dentalsoft.security.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTheme;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

public class TestSecurityFrame extends JFrame {

    public TestSecurityFrame() {
        UiTheme.install();

        setTitle("DentalSoft - Contrôle d'accès aux dossiers");
        setSize(760, 420);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        getContentPane().setBackground(UiColors.BACKGROUND);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        root.setBackground(UiColors.BACKGROUND);

        JLabel titre = new JLabel("Confidentialité du dossier médical");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);

        JLabel sousTitre = new JLabel("Test des droits d'accès selon le rôle connecté");
        sousTitre.setFont(UiTypography.body());
        sousTitre.setForeground(UiColors.SECONDARY);

        JPanel header = new JPanel(new GridLayout(2, 1, 0, 4));
        header.setOpaque(false);
        header.add(titre);
        header.add(sousTitre);
        root.add(header, BorderLayout.NORTH);

        DossierMedicalDTO dossier =
                new DossierMedicalDTO(1L, 10L, "Allergie à la pénicilline");

        JLabel lblRole = new JLabel("Aucun rôle actif");
        lblRole.setFont(UiTypography.bold(UiTypography.BODY_SIZE));
        lblRole.setForeground(UiColors.SECONDARY);

        JTextField txtNotes = new JTextField();
        txtNotes.setEditable(false);
        txtNotes.setColumns(24);
        txtNotes.setText("Sélectionnez un rôle pour afficher les notes.");

        JPanel informations = new JPanel(new GridLayout(2, 1, 0, 12));
        informations.setOpaque(false);
        informations.add(lblRole);

        JPanel notesPanel = new JPanel(new BorderLayout(0, 6));
        notesPanel.setOpaque(false);
        JLabel notesLabel = new JLabel("Notes cliniques");
        notesLabel.setFont(UiTypography.label());
        notesLabel.setForeground(UiColors.SECONDARY);
        notesPanel.add(notesLabel, BorderLayout.NORTH);
        notesPanel.add(txtNotes, BorderLayout.CENTER);
        informations.add(notesPanel);

        JButton btnSecretaire = ButtonFactory.create(
                "Simuler secrétaire",
                ButtonStyles.OUTLINED
        );
        JButton btnMedecin = ButtonFactory.create(
                "Simuler médecin",
                ButtonStyles.PRIMARY
        );

        btnSecretaire.addActionListener(event -> {
            SessionManager.login("secretaire", "SECRETAIRE");
            lblRole.setText("Rôle actif : secrétaire");
            lblRole.setForeground(UiColors.WARNING);
            txtNotes.setText(
                    dossier.getObservationsCliniques() == null
                            ? "Accès refusé : données confidentielles"
                            : dossier.getObservationsCliniques()
            );
        });

        btnMedecin.addActionListener(event -> {
            SessionManager.login("docteur", "MEDECIN");
            lblRole.setText("Rôle actif : médecin");
            lblRole.setForeground(UiColors.SUCCESS);
            txtNotes.setText(dossier.getObservationsCliniques());
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(btnSecretaire);
        actions.add(btnMedecin);

        CardPanel card = new CardPanel(new BorderLayout(0, 18));
        card.add(informations, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        root.add(card, BorderLayout.CENTER);

        setContentPane(root);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TestSecurityFrame().setVisible(true));
    }
}
