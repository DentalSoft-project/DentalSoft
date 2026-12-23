package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Role;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcParametresRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcParametresRepository.ParametresCabinetDTO;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Objects;

/**
 * Écran « Paramètres système » sans SQL direct (délègue à {@link JdbcParametresRepository}).
 */
public final class ParametresSystemePanel extends JPanel {

    private final JdbcParametresRepository repository = new JdbcParametresRepository();
    private final Runnable onOpenProfil;
    private final boolean editable;

    private final JTextField txtNomCabinet = new JTextField(28);
    private final JTextField txtAdresse = new JTextField(28);
    private final JTextField txtTel = new JTextField(20);
    private final JTextField txtEmail = new JTextField(24);
    private final JTextField txtHoraires = new JTextField(24);
    private final JTextField txtDureeRdv = new JTextField(8);
    private final JTextField txtDevise = new JTextField(8);
    private final JTextField txtRappelHeures = new JTextField(8);
    private final JCheckBox chkBackupAuto = new JCheckBox("Activer la sauvegarde quotidienne automatique");
    private final JLabel lblStatut = new JLabel(" ");

    public ParametresSystemePanel(SessionManager session, Runnable onOpenProfil) {
        Objects.requireNonNull(session, "session");
        this.onOpenProfil = onOpenProfil;
        this.editable = session.aLeRole(Role.ADMIN);
        initUi();
        charger();
    }

    private void initUi() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UiColors.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JLabel titre = new JLabel("Paramètres du cabinet & système");
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        JLabel sous = new JLabel(editable
                ? "Configurez l'identité du cabinet, les règles de rendez-vous et les options système."
                : "Informations générales du cabinet (modification réservée à l'administrateur).");
        sous.setFont(UiTypography.body());
        sous.setForeground(UiColors.SECONDARY);

        JPanel titres = new JPanel(new BorderLayout(0, 2));
        titres.setOpaque(false);
        titres.add(titre, BorderLayout.NORTH);
        titres.add(sous, BorderLayout.SOUTH);

        JButton btnProfil = ButtonFactory.create("Mon profil & Apparence", ButtonStyles.OUTLINED);
        btnProfil.addActionListener(e -> {
            if (onOpenProfil != null) {
                onOpenProfil.run();
            }
        });
        JButton btnSave = ButtonFactory.create("Enregistrer les paramètres", ButtonStyles.PRIMARY);
        btnSave.setVisible(editable);
        btnSave.addActionListener(e -> enregistrer());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(btnProfil);
        if (editable) {
            actions.add(btnSave);
        }

        JPanel entete = new JPanel(new BorderLayout(12, 0));
        entete.setOpaque(false);
        entete.add(titres, BorderLayout.WEST);
        entete.add(actions, BorderLayout.EAST);
        add(entete, BorderLayout.NORTH);

        CardPanel carteCabinet = new CardPanel(new GridBagLayout(), 20, 14);
        ajouterLigne(carteCabinet, 0, "Nom du cabinet :", txtNomCabinet);
        ajouterLigne(carteCabinet, 1, "Adresse :", txtAdresse);
        ajouterLigne(carteCabinet, 2, "Téléphone :", txtTel);
        ajouterLigne(carteCabinet, 3, "Email du cabinet :", txtEmail);
        ajouterLigne(carteCabinet, 4, "Horaires d'ouverture :", txtHoraires);
        ajouterLigne(carteCabinet, 5, "Durée RDV par défaut (min) :", txtDureeRdv);
        ajouterLigne(carteCabinet, 6, "Devise facturation :", txtDevise);
        ajouterLigne(carteCabinet, 7, "Rappel RDV avant (heures) :", txtRappelHeures);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 1;
        gbc.gridy = 8;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(10, 8, 4, 8);
        chkBackupAuto.setOpaque(false);
        chkBackupAuto.setEnabled(editable);
        carteCabinet.add(chkBackupAuto, gbc);

        for (JTextField f : new JTextField[]{
                txtNomCabinet, txtAdresse, txtTel, txtEmail, txtHoraires, txtDureeRdv, txtDevise, txtRappelHeures}) {
            f.setEditable(editable);
        }

        JPanel conteneur = new JPanel(new BorderLayout(0, 10));
        conteneur.setOpaque(false);
        conteneur.add(carteCabinet, BorderLayout.NORTH);
        lblStatut.setFont(UiTypography.caption());
        lblStatut.setForeground(UiColors.SECONDARY);
        conteneur.add(lblStatut, BorderLayout.SOUTH);

        JScrollPane scroll = new JScrollPane(conteneur);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiColors.BACKGROUND);
        add(scroll, BorderLayout.CENTER);
    }

    private void ajouterLigne(JPanel p, int row, String label, JTextField field) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.gridy = row;
        gbc.gridx = 0;
        gbc.anchor = GridBagConstraints.EAST;
        JLabel l = new JLabel(label);
        l.setFont(UiTypography.bold(12));
        l.setForeground(UiColors.TEXT);
        p.add(l, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        p.add(field, gbc);
    }

    private void charger() {
        try {
            ParametresCabinetDTO dto = repository.charger();
            txtNomCabinet.setText(dto.nomCabinet());
            txtAdresse.setText(dto.adresse());
            txtTel.setText(dto.telephone());
            txtEmail.setText(dto.email());
            txtHoraires.setText(dto.horaires());
            txtDureeRdv.setText(dto.dureeRdvMin());
            txtDevise.setText(dto.devise());
            txtRappelHeures.setText(dto.rappelHeures());
            chkBackupAuto.setSelected(dto.backupAuto());
            lblStatut.setText("Paramètres chargés depuis la base de données.");
        } catch (Exception ex) {
            lblStatut.setText("Impossible de charger les paramètres : " + ex.getMessage());
        }
    }

    private void enregistrer() {
        if (!editable) {
            return;
        }
        try {
            repository.enregistrer(new ParametresCabinetDTO(
                    txtNomCabinet.getText().trim(),
                    txtAdresse.getText().trim(),
                    txtTel.getText().trim(),
                    txtEmail.getText().trim(),
                    txtHoraires.getText().trim(),
                    txtDureeRdv.getText().trim(),
                    txtDevise.getText().trim(),
                    txtRappelHeures.getText().trim(),
                    chkBackupAuto.isSelected()
            ));
            lblStatut.setText("Paramètres enregistrés avec succès.");
            JOptionPane.showMessageDialog(this, "Paramètres mis à jour.", "Paramètres", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur d'enregistrement : " + ex.getMessage(),
                    "Paramètres", JOptionPane.ERROR_MESSAGE);
        }
    }
}
