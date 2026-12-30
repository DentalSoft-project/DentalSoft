package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Role;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcParametresRepository.ParametresCabinetDTO;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.ScrollablePagePanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.controllers.ParametresController;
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
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Objects;

/**
 * Écran « Paramètres système » (passe par {@link ParametresController}).
 */
public final class ParametresSystemePanel extends JPanel {

    private final ParametresController controller = new ParametresController();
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
        setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));

        JButton btnProfil = ButtonFactory.create("Mon profil & Apparence", ButtonStyles.OUTLINED);
        btnProfil.addActionListener(e -> {
            if (onOpenProfil != null) {
                onOpenProfil.run();
            }
        });
        JButton btnSave = ButtonFactory.create("Enregistrer les paramètres", ButtonStyles.PRIMARY);
        btnSave.addActionListener(e -> enregistrer());

        String titrePage = editable ? "Paramètres globaux du système" : "Paramètres du cabinet & système";
        String sousTitre = editable
                ? "Règles globales appliquées à tous les cabinets (l'identité de chaque cabinet se gère dans « Cabinets & équipes »)."
                : "Informations générales du cabinet (modification réservée à l'administrateur).";
        JPanel entete = editable
                ? ScrollablePagePanel.creerEntetePage(titrePage, sousTitre, btnProfil, btnSave)
                : ScrollablePagePanel.creerEntetePage(titrePage, sousTitre, btnProfil);
        add(entete, BorderLayout.NORTH);

        CardPanel carteCabinet = new CardPanel(new GridBagLayout(), 20, 14);
        int row = 0;
        if (!editable) {
            ajouterLigne(carteCabinet, row++, "Nom du cabinet :", txtNomCabinet);
            ajouterLigne(carteCabinet, row++, "Adresse :", txtAdresse);
            ajouterLigne(carteCabinet, row++, "Téléphone :", txtTel);
            ajouterLigne(carteCabinet, row++, "Email du cabinet :", txtEmail);
        }
        ajouterLigne(carteCabinet, row++, "Horaires d'ouverture par défaut :", txtHoraires);
        ajouterLigne(carteCabinet, row++, "Durée RDV par défaut (min) :", txtDureeRdv);
        ajouterLigne(carteCabinet, row++, "Devise facturation :", txtDevise);
        ajouterLigne(carteCabinet, row++, "Rappel RDV avant (heures) :", txtRappelHeures);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 1;
        gbc.gridy = row;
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
        lblStatut.setText("Chargement des paramètres…");
        new SwingWorker<ParametresCabinetDTO, Void>() {
            @Override
            protected ParametresCabinetDTO doInBackground() throws Exception {
                return controller.charger();
            }

            @Override
            protected void done() {
                try {
                    ParametresCabinetDTO dto = get();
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
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    lblStatut.setText("Impossible de charger les paramètres : " + cause.getMessage());
                }
            }
        }.execute();
    }

    private void enregistrer() {
        if (!editable) {
            return;
        }
        ParametresCabinetDTO dto = new ParametresCabinetDTO(
                "",
                "",
                "",
                "",
                txtHoraires.getText().trim(),
                txtDureeRdv.getText().trim(),
                txtDevise.getText().trim(),
                txtRappelHeures.getText().trim(),
                chkBackupAuto.isSelected()
        );
        lblStatut.setText("Enregistrement en cours…");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                controller.enregistrer(dto);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    lblStatut.setText("Paramètres enregistrés avec succès.");
                    JOptionPane.showMessageDialog(ParametresSystemePanel.this,
                            "Paramètres mis à jour.", "Paramètres", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    lblStatut.setText("Erreur d'enregistrement : " + cause.getMessage());
                    JOptionPane.showMessageDialog(ParametresSystemePanel.this,
                            "Erreur d'enregistrement : " + cause.getMessage(),
                            "Paramètres", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
