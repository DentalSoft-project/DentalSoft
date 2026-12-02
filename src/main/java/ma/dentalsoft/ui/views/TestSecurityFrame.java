package ma.dentalsoft.ui.views;

import ma.dentalsoft.dto.DossierMedicalDTO;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.session.SessionManager;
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

        JLabel lblRole = new JLabel("Aucune session active");
        lblRole.setFont(UiTypography.bold(UiTypography.BODY_SIZE));
        lblRole.setForeground(UiColors.SECONDARY);

        JTextField txtNotes = new JTextField();
        txtNotes.setEditable(false);
        txtNotes.setColumns(24);
        txtNotes.setText("Connectez-vous pour vérifier les droits d'accès.");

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

        JButton btnVerifier = ButtonFactory.create("Vérifier l'accès", ButtonStyles.PRIMARY);
        btnVerifier.addActionListener(event -> {
            var session = SessionManager.getInstance();
            var utilisateur = session.getUtilisateur();
            if (utilisateur == null) {
                lblRole.setText("Aucune session active");
                lblRole.setForeground(UiColors.SECONDARY);
                txtNotes.setText("Connectez-vous pour vérifier les droits d'accès.");
                return;
            }
            lblRole.setText("Rôle actif : " + utilisateur.getRole().getCode());
            if (session.peut(Permission.DOSSIER_CLINIQUE_CONSULTER)) {
                lblRole.setForeground(UiColors.SUCCESS);
                txtNotes.setText(dossier.getObservationsCliniques());
            } else {
                lblRole.setForeground(UiColors.WARNING);
                txtNotes.setText("Accès refusé : données confidentielles");
            }
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(btnVerifier);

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
