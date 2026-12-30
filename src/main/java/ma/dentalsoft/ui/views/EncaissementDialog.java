package ma.dentalsoft.ui.views;

import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.PaiementDTO;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.forms.FormFieldPanel;
import ma.dentalsoft.ui.controllers.CaisseController;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Formulaire modal d'encaissement d'une facture validée (M6, RG-10).
 * Affiche le montant total, le montant déjà payé et le reste à payer,
 * permet la saisie du montant réellement reçu et le choix du mode de paiement.
 */
final class EncaissementDialog extends JDialog {

    private static final Color COULEUR_DANGER = UiColors.DANGER;
    private static final Color COULEUR_SUCCES = new Color(0x086A58);

    private record ModePaiementOption(String code, String libelle) {
        @Override
        public String toString() {
            return libelle;
        }
    }

    private static final ModePaiementOption[] MODES_PAIEMENT = {
            new ModePaiementOption("ESPECES", "Espèces"),
            new ModePaiementOption("CARTE", "Carte bancaire"),
            new ModePaiementOption("VIREMENT", "Virement")
    };

    private final FactureDTO facture;
    private final CaisseController caisseController;
    private final Consumer<PaiementDTO> onSuccess;
    private final String referenceIdempotente = UUID.randomUUID().toString();

    private final JTextField champMontant;
    private final JComboBox<ModePaiementOption> comboMode = new JComboBox<>(MODES_PAIEMENT);
    private final JLabel labelErreur = new JLabel(" ");
    private final JButton btnAnnuler = ButtonFactory.create("Annuler", ButtonStyles.OUTLINED);
    private final JButton btnValider = ButtonFactory.create("Valider le paiement", ButtonStyles.PRIMARY);

    private EncaissementDialog(Window parent, FactureDTO facture, CaisseController caisseController,
                               Consumer<PaiementDTO> onSuccess) {
        super(parent, "Encaisser la facture — " + facture.numero(), ModalityType.APPLICATION_MODAL);
        this.facture = Objects.requireNonNull(facture, "facture est obligatoire");
        this.caisseController = Objects.requireNonNull(caisseController, "caisseController est obligatoire");
        this.onSuccess = onSuccess;

        BigDecimal resteInitial = facture.reste() != null
                ? facture.reste().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        this.champMontant = new JTextField(resteInitial.toPlainString());

        construireInterface();
        configurerActions();
        pack();
        setMinimumSize(new Dimension(480, 360));
        setLocationRelativeTo(parent);
    }

    static void ouvrir(Component source, FactureDTO facture, CaisseController caisseController,
                       Consumer<PaiementDTO> onSuccess) {
        if (facture == null || caisseController == null) {
            return;
        }
        Window parent = SwingUtilities.getWindowAncestor(source);
        new EncaissementDialog(parent, facture, caisseController, onSuccess).setVisible(true);
    }

    private void construireInterface() {
        setLayout(new BorderLayout(0, 12));
        getContentPane().setBackground(UiColors.BACKGROUND);

        JPanel conteneur = new JPanel();
        conteneur.setOpaque(false);
        conteneur.setLayout(new BoxLayout(conteneur, BoxLayout.Y_AXIS));
        conteneur.setBorder(new EmptyBorder(16, 18, 8, 18));

        JLabel titre = new JLabel("Facture " + facture.numero() + " — Consultation #" + facture.consultationId());
        titre.setFont(UiTypography.sectionTitle());
        titre.setForeground(UiColors.PRIMARY);
        titre.setAlignmentX(LEFT_ALIGNMENT);
        conteneur.add(titre);
        conteneur.add(Box.createVerticalStrut(10));

        // Résumé : montant total, montant déjà payé, reste à payer
        CardPanel resume = new CardPanel(new GridLayout(1, 3, 12, 0), 12, 10);
        resume.setAlignmentX(LEFT_ALIGNMENT);
        resume.add(creerBlocMontant("Montant total", facture.total(), UiColors.TEXT));
        resume.add(creerBlocMontant("Déjà payé", facture.totalPaye(), COULEUR_SUCCES));
        resume.add(creerBlocMontant("Reste à payer", facture.reste(), UiColors.PRIMARY));
        conteneur.add(resume);
        conteneur.add(Box.createVerticalStrut(14));

        champMontant.setFont(UiTypography.body());
        champMontant.setToolTipText("Saisissez le montant réellement reçu du patient (en DH)");
        comboMode.setFont(UiTypography.body());

        FormFieldPanel champMontantPanel = new FormFieldPanel("Montant reçu du patient (DH)", champMontant, true);
        champMontantPanel.setAlignmentX(LEFT_ALIGNMENT);
        FormFieldPanel champModePanel = new FormFieldPanel("Mode de paiement", comboMode, true);
        champModePanel.setAlignmentX(LEFT_ALIGNMENT);

        conteneur.add(champMontantPanel);
        conteneur.add(Box.createVerticalStrut(10));
        conteneur.add(champModePanel);
        conteneur.add(Box.createVerticalStrut(8));

        labelErreur.setFont(UiTypography.caption());
        labelErreur.setForeground(COULEUR_DANGER);
        labelErreur.setAlignmentX(LEFT_ALIGNMENT);
        conteneur.add(labelErreur);

        JPanel pied = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        pied.setOpaque(false);
        pied.setBorder(new EmptyBorder(0, 14, 6, 14));
        pied.add(btnAnnuler);
        pied.add(btnValider);

        add(conteneur, BorderLayout.CENTER);
        add(pied, BorderLayout.SOUTH);
    }

    private JPanel creerBlocMontant(String libelle, BigDecimal montant, Color couleur) {
        JPanel bloc = new JPanel(new BorderLayout(0, 4));
        bloc.setOpaque(false);
        bloc.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 4));

        JLabel lblTitre = new JLabel(libelle);
        lblTitre.setFont(UiTypography.caption());
        lblTitre.setForeground(UiColors.SECONDARY);

        JLabel lblValeur = new JLabel(formaterMontant(montant), SwingConstants.LEFT);
        lblValeur.setFont(UiTypography.bold(15));
        lblValeur.setForeground(couleur);

        bloc.add(lblTitre, BorderLayout.NORTH);
        bloc.add(lblValeur, BorderLayout.CENTER);
        return bloc;
    }

    private void configurerActions() {
        btnAnnuler.addActionListener(e -> dispose());
        btnValider.addActionListener(e -> validerEtEnregistrer());
        getRootPane().setDefaultButton(btnValider);
    }

    private void validerEtEnregistrer() {
        labelErreur.setText(" ");
        BigDecimal montant = parserMontant(champMontant.getText());
        if (montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
            labelErreur.setText("Veuillez saisir un montant strictement positif (ex. 250.00).");
            champMontant.requestFocusInWindow();
            return;
        }
        try {
            montant = montant.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            labelErreur.setText("Le montant doit comporter au maximum deux décimales.");
            champMontant.requestFocusInWindow();
            return;
        }
        if (facture.reste() != null && montant.compareTo(facture.reste()) > 0) {
            labelErreur.setText("Le montant dépasse le reste à payer (" + formaterMontant(facture.reste()) + ").");
            champMontant.requestFocusInWindow();
            return;
        }
        ModePaiementOption modeOption = (ModePaiementOption) comboMode.getSelectedItem();
        if (modeOption == null) {
            labelErreur.setText("Veuillez sélectionner un mode de paiement.");
            return;
        }

        BigDecimal montantFinal = montant;
        String modeCode = modeOption.code();
        btnValider.setEnabled(false);
        btnAnnuler.setEnabled(false);

        new SwingWorker<PaiementDTO, Void>() {
            @Override
            protected PaiementDTO doInBackground() throws Exception {
                return caisseController.encaisser(facture.id(), montantFinal, modeCode, referenceIdempotente);
            }

            @Override
            protected void done() {
                try {
                    PaiementDTO paiement = get();
                    dispose();
                    if (onSuccess != null) {
                        onSuccess.accept(paiement);
                    }
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    labelErreur.setText(cause.getMessage() != null
                            ? cause.getMessage() : "Échec de l'enregistrement du paiement.");
                    btnValider.setEnabled(true);
                    btnAnnuler.setEnabled(true);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    btnValider.setEnabled(true);
                    btnAnnuler.setEnabled(true);
                }
            }
        }.execute();
    }

    private static BigDecimal parserMontant(String texte) {
        if (texte == null || texte.isBlank()) {
            return null;
        }
        try {
            String normalise = texte.trim().replace(" ", "").replace(",", ".");
            return new BigDecimal(normalise);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String formaterMontant(BigDecimal montant) {
        if (montant == null) {
            return "0,00 DH";
        }
        return DisplayFormats.formatAmount(montant.setScale(2, RoundingMode.HALF_UP));
    }
}
