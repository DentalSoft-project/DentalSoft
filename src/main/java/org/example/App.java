package org.example;

import ma.dentalsoft.security.SessionManager;
import ma.dentalsoft.service.CatalogueActesService;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTheme;
import ma.dentalsoft.ui.theme.UiTypography;
import ma.dentalsoft.ui.views.CatalogueActesDialog;
import ma.dentalsoft.ui.views.ConsultationPanel;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.SQLException;

public class App {
    public static void main(String[] args) {
        SessionManager.login("demo", "MEDECIN", 1L);
        SwingUtilities.invokeLater(App::afficherLanceur);
    }

    private static void afficherLanceur() {
        UiTheme.install();

        JFrame frame = new JFrame("DentalSoft - Démonstration");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(680, 320);
        frame.setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 20));
        root.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        root.setBackground(UiColors.BACKGROUND);

        JLabel titre = new JLabel("Modules de consultation");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);

        JLabel avertissement = new JLabel(
                "Mode démonstration : rôle médecin simulé, sans authentification."
        );
        avertissement.setFont(UiTypography.body());
        avertissement.setForeground(UiColors.SECONDARY);

        JPanel entete = new JPanel(new GridLayout(2, 1, 0, 6));
        entete.setOpaque(false);
        entete.add(titre);
        entete.add(avertissement);
        root.add(entete, BorderLayout.NORTH);

        JPanel actions = new JPanel(new GridLayout(1, 2, 12, 0));
        actions.setOpaque(false);

        var btnCatalogue = ButtonFactory.create("Afficher le catalogue", ButtonStyles.PRIMARY);
        btnCatalogue.addActionListener(event -> ouvrirCatalogue(frame));

        var btnConsultation = ButtonFactory.create("Ouvrir une consultation", ButtonStyles.OUTLINED);
        btnConsultation.addActionListener(event -> ConsultationPanel.main(new String[0]));

        actions.add(btnCatalogue);
        actions.add(btnConsultation);
        root.add(actions, BorderLayout.CENTER);

        frame.setContentPane(root);
        frame.setVisible(true);
    }

    private static void ouvrirCatalogue(JFrame owner) {
        try {
            new CatalogueActesDialog(owner, new CatalogueActesService()).setVisible(true);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    owner,
                    ex.getMessage(),
                    "Catalogue indisponible",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}
