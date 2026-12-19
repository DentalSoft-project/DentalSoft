package ma.dentalsoft.ui.views;

import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.DossierMedical;
import ma.dentalsoft.dto.PatientRow;
import ma.dentalsoft.service.api.ConsultationService;
import ma.dentalsoft.service.impl.ConsultationServiceImpl;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.AvatarBadge;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.components.buttons.ButtonStyles;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.controllers.PatientController;
import ma.dentalsoft.ui.models.PatientTableModel;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

/** Point d'entrée des parcours cliniques du médecin depuis la navigation principale. */
final class EspaceCliniquePanel extends JPanel {

    enum Parcours {
        CONSULTATIONS,
        ORDONNANCES,
        CERTIFICATS
    }

    private static final int TAILLE_PAGE = 50;

    private final SessionManager session;
    private final PatientController patientController;
    private final Parcours parcours;
    private final PatientTableModel modelePatients = new PatientTableModel();
    private final JTable tableauPatients = new JTable(modelePatients);
    private final JTextField recherche = new JTextField();
    private final JLabel message = new JLabel("Sélectionnez un patient pour continuer.");
    private final JButton actionPrincipale = ButtonFactory.create(
            "Sélectionnez un patient", ButtonStyles.PRIMARY);
    private final JButton historique = ButtonFactory.create(
            "Historique des consultations", ButtonStyles.OUTLINED);

    EspaceCliniquePanel(
            SessionManager session, PatientController patientController, Parcours parcours) {
        this.session = session;
        this.patientController = patientController;
        this.parcours = parcours;

        setLayout(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        setBackground(UiColors.BACKGROUND);

        JLabel titre = new JLabel(titre());
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        add(titre, BorderLayout.NORTH);
        add(creerCartePatients(), BorderLayout.CENTER);

        actionPrincipale.addActionListener(event -> executerAction());
        historique.addActionListener(event -> afficherConsultationSelectionnee());
        tableauPatients.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableauPatients.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                actualiserActions();
            }
        });
        recherche.addActionListener(event -> chargerPatients());
        chargerPatients();
        actualiserActions();
    }

    private JPanel creerCartePatients() {
        CardPanel carte = new CardPanel(new BorderLayout(0, 10));
        JPanel barreRecherche = new JPanel(new BorderLayout(10, 0));
        barreRecherche.setOpaque(false);
        recherche.putClientProperty(
                com.formdev.flatlaf.FlatClientProperties.PLACEHOLDER_TEXT,
                "Nom, prénom, téléphone ou identifiant");
        JButton rechercher = ButtonFactory.create("Rechercher", ButtonStyles.OUTLINED);
        rechercher.addActionListener(event -> chargerPatients());
        barreRecherche.add(recherche, BorderLayout.CENTER);
        barreRecherche.add(rechercher, BorderLayout.EAST);

        TableStyler.applyTo(tableauPatients);
        tableauPatients.setRowHeight(46);
        tableauPatients.getColumnModel().getColumn(0).setPreferredWidth(210);
        tableauPatients.getColumnModel().getColumn(0).setCellRenderer(new TableCellRenderer() {
            private final JPanel cell = new JPanel(new BorderLayout(10, 0));
            private final AvatarBadge avatar = new AvatarBadge(32, false);
            private final JLabel nom = new JLabel();
            private final JLabel meta = new JLabel();
            {
                cell.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 8));
                JPanel txt = new JPanel(new GridLayout(2, 1));
                txt.setOpaque(false);
                nom.setFont(UiTypography.bold(13));
                meta.setFont(UiTypography.caption());
                meta.setForeground(UiColors.SECONDARY);
                txt.add(nom);
                txt.add(meta);
                cell.add(avatar, BorderLayout.WEST);
                cell.add(txt, BorderLayout.CENTER);
            }

            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int col) {
                PatientRow p = modelePatients.getRow(table.convertRowIndexToModel(row));
                avatar.setIdentity("patient_" + p.id(), p.prenom(), p.nom(), !p.archive());
                nom.setText(p.nomComplet());
                meta.setText(p.age() + " ans · " + (p.cin() == null || p.cin().isBlank() ? "Sans CIN" : p.cin()));
                cell.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
                cell.setOpaque(true);
                return cell;
            }
        });
        JScrollPane defilement = new JScrollPane(tableauPatients);
        defilement.setBorder(BorderFactory.createLineBorder(UiColors.BORDER));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(message);
        if (parcours == Parcours.CONSULTATIONS) {
            actions.add(historique);
        }
        actions.add(actionPrincipale);

        carte.add(barreRecherche, BorderLayout.NORTH);
        carte.add(defilement, BorderLayout.CENTER);
        carte.add(actions, BorderLayout.SOUTH);
        return carte;
    }

    private String titre() {
        return switch (parcours) {
            case CONSULTATIONS -> "Consultations";
            case ORDONNANCES -> "Ordonnances";
            case CERTIFICATS -> "Certificats médicaux";
        };
    }

    private void chargerPatients() {
        actionPrincipale.setEnabled(false);
        message.setText("Chargement des patients…");
        patientController.rechercher(recherche.getText().trim(), 1, TAILLE_PAGE, resultat -> {
            modelePatients.setRows(resultat.getElements());
            message.setText(resultat.getTotalElements() == 0
                    ? "Aucun patient trouvé."
                    : resultat.getTotalElements() + " patient(s)");
            actualiserActions();
        }, erreur -> {
            message.setText("Impossible de charger les patients.");
            JOptionPane.showMessageDialog(
                    this, erreur, "Patients indisponibles", JOptionPane.ERROR_MESSAGE);
        });
    }

    private void actualiserActions() {
        PatientRow patient = patientSelectionne();
        boolean selectionValide = patient != null;
        boolean peutDemarrer = selectionValide
                && (parcours != Parcours.CONSULTATIONS || !patient.archive());
        actionPrincipale.setEnabled(selectionValide && peutDemarrer);
        historique.setEnabled(parcours == Parcours.CONSULTATIONS && selectionValide);
        if (selectionValide && !peutDemarrer) {
            message.setText("Un patient archivé ne peut pas démarrer une nouvelle consultation.");
        }
        actionPrincipale.setText(switch (parcours) {
            case CONSULTATIONS -> "Démarrer une consultation";
            case ORDONNANCES -> "Ouvrir les ordonnances";
            case CERTIFICATS -> "Ouvrir les certificats";
        });
    }

    private void executerAction() {
        PatientRow patient = patientSelectionne();
        if (patient == null) {
            return;
        }
        try {
            DossierMedical dossier = trouverDossier(patient);
            if (parcours == Parcours.CONSULTATIONS) {
                ouvrirNouvelleConsultation(dossier);
            } else {
                Consultation consultation = choisirConsultation(dossier);
                if (consultation != null) {
                    if (parcours == Parcours.ORDONNANCES) {
                        new OrdonnanceDialog(SwingUtilities.getWindowAncestor(this),
                                consultation.getId(), dossier.getId(), consultation.getStatut())
                                .setVisible(true);
                    } else {
                        new CertificatMedicalDialog(SwingUtilities.getWindowAncestor(this),
                                consultation.getId(), dossier.getId(), consultation.getStatut())
                                .setVisible(true);
                    }
                }
            }
        } catch (SQLException | RuntimeException erreur) {
            afficherErreur(erreur);
        }
    }

    private void afficherConsultationSelectionnee() {
        PatientRow patient = patientSelectionne();
        if (patient == null) {
            return;
        }
        try {
            DossierMedical dossier = trouverDossier(patient);
            Consultation consultation = choisirConsultation(dossier);
            if (consultation != null) {
                ouvrirConsultation(consultation.getId());
            }
        } catch (SQLException | RuntimeException erreur) {
            afficherErreur(erreur);
        }
    }

    private DossierMedical trouverDossier(PatientRow patient) throws SQLException {
        return ApplicationContext.getInstance().getDossierMedicalService()
                .trouverParPatient(patient.id())
                .orElseThrow(() -> new IllegalStateException(
                        "Aucun dossier médical n'est associé à ce patient."));
    }

    private Consultation choisirConsultation(DossierMedical dossier) throws SQLException {
        Long medecinId = session.getUtilisateur().getIdUtilisateur();
        ConsultationService service = new ConsultationServiceImpl();
        List<Consultation> consultations = service.listerConsultationsDossier(dossier.getId())
                .stream()
                .filter(consultation -> Objects.equals(consultation.getMedecinId(), medecinId))
                .toList();
        if (consultations.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Aucune consultation de ce patient n'est associée à votre compte.",
                    titre(), JOptionPane.INFORMATION_MESSAGE);
            return null;
        }

        String[] choix = consultations.stream()
                .map(consultation -> "#" + consultation.getId()
                        + " — " + consultation.getDateConsultation()
                        + " — " + consultation.getStatut())
                .toArray(String[]::new);
        Object selection = JOptionPane.showInputDialog(this,
                "Sélectionnez une consultation :", titre(), JOptionPane.QUESTION_MESSAGE,
                null, choix, choix[0]);
        if (selection == null) {
            return null;
        }
        for (int index = 0; index < choix.length; index++) {
            if (choix[index].equals(selection)) {
                return consultations.get(index);
            }
        }
        return null;
    }

    private void ouvrirNouvelleConsultation(DossierMedical dossier) throws SQLException {
        ouvrirFenetre("DentalSoft — Nouvelle consultation",
                new ConsultationPanel(dossier.getId(),
                        session.getUtilisateur().getIdUtilisateur(), null));
    }

    private void ouvrirConsultation(Long consultationId) throws SQLException {
        ouvrirFenetre("DentalSoft — Consultation #" + consultationId,
                new ConsultationPanel(consultationId));
    }

    private void ouvrirFenetre(String titre, JPanel contenu) {
        javax.swing.JFrame fenetre = new javax.swing.JFrame(titre);
        fenetre.setDefaultCloseOperation(javax.swing.JFrame.DISPOSE_ON_CLOSE);
        fenetre.setSize(1050, 760);
        fenetre.setLocationRelativeTo(this);
        fenetre.setContentPane(contenu);
        fenetre.setVisible(true);
    }

    private PatientRow patientSelectionne() {
        int ligne = tableauPatients.getSelectedRow();
        return ligne < 0 ? null
                : modelePatients.getRow(tableauPatients.convertRowIndexToModel(ligne));
    }

    private void afficherErreur(Exception erreur) {
        String detail = erreur.getMessage();
        JOptionPane.showMessageDialog(this,
                detail == null || detail.isBlank() ? "Une erreur est survenue." : detail,
                titre() + " indisponibles", JOptionPane.ERROR_MESSAGE);
    }
}
