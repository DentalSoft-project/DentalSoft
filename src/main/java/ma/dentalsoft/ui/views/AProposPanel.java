package ma.dentalsoft.ui.views;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.CabinetMedical;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.service.api.CabinetService;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.i18n.I18nManager;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

/**
 * Page « À propos du Cabinet » présentant le cabinet dentaire, ses spécialités,
 * ses horaires, ses coordonnées réelles (chargées depuis cabinet_medical) et ses engagements qualité.
 */
public class AProposPanel extends JPanel {

    private final JLabel lblTitle = new JLabel();
    private final JLabel lblSubtitle = new JLabel();
    private final JLabel lblMissionTitle = new JLabel();
    private final JTextArea txtMission = creerParagraphe();
    private final JLabel lblSpecialtiesTitle = new JLabel();
    private final JTextArea txtSpecialties = creerParagraphe();
    private final JLabel lblHoursTitle = new JLabel();
    private final JTextArea txtHours = creerParagraphe();
    private final JLabel lblContactTitle = new JLabel();
    private final JTextArea txtContact = creerParagraphe();
    private final JLabel lblFooter = new JLabel();

    private final SessionManager session;
    private CabinetMedical cabinetPrincipal;
    private final Runnable i18nListener = this::actualiserTextes;

    public AProposPanel() {
        this(SessionManager.getInstance());
    }

    public AProposPanel(SessionManager session) {
        this.session = session;
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel content = new ScrollableAProposBody();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(22, 26, 24, 26));

        lblTitle.setFont(new Font(UiTypography.pageTitle().getFamily(), Font.BOLD, 24));
        lblTitle.setForeground(UiColors.PRIMARY);
        lblSubtitle.setFont(UiTypography.body());
        lblSubtitle.setForeground(UiColors.SECONDARY);

        content.add(lblTitle);
        content.add(Box.createVerticalStrut(4));
        content.add(lblSubtitle);
        content.add(Box.createVerticalStrut(18));

        content.add(creerSection(lblMissionTitle, txtMission, 150));
        content.add(Box.createVerticalStrut(14));

        JPanel twoCols = new JPanel(new GridLayout(1, 2, 14, 0));
        twoCols.setOpaque(false);
        twoCols.add(creerSection(lblSpecialtiesTitle, txtSpecialties, 210));
        twoCols.add(creerSection(lblHoursTitle, txtHours, 210));
        twoCols.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));
        content.add(twoCols);
        content.add(Box.createVerticalStrut(14));

        content.add(creerSection(lblContactTitle, txtContact, 165));
        content.add(Box.createVerticalStrut(14));
        content.add(creerCarteSupportDeveloppeur());
        content.add(Box.createVerticalStrut(16));

        lblFooter.setFont(UiTypography.bold(12));
        lblFooter.setForeground(UiColors.ACCENT);
        content.add(lblFooter);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        actualiserTextes();
        chargerInfosCabinet();
        I18nManager.addListener(i18nListener);
    }

    /** Panneau Scrollable épousant la largeur du viewport pour éviter tout scroll horizontal. */
    private static final class ScrollableAProposBody extends JPanel implements javax.swing.Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /** Recharge les informations du cabinet de l'utilisateur connecté. */
    public void rafraichir() {
        chargerInfosCabinet();
    }

    private void chargerInfosCabinet() {
        Utilisateur u = session != null ? session.getUtilisateur() : null;
        Long cabinetId = u != null ? u.getCabinetId() : null;
        new SwingWorker<CabinetMedical, Void>() {
            @Override
            protected CabinetMedical doInBackground() {
                try {
                    CabinetService service = ApplicationContext.getInstance().getBean(CabinetService.class);
                    if (service == null) return null;
                    List<CabinetMedical> cabinets = service.listerCabinets();
                    if (cabinets == null || cabinets.isEmpty()) return null;
                    if (cabinetId != null) {
                        for (CabinetMedical c : cabinets) {
                            if (cabinetId.equals(c.getId())) {
                                return c;
                            }
                        }
                    }
                    return cabinets.get(0);
                } catch (Exception ex) {
                    java.util.logging.Logger.getLogger(AProposPanel.class.getName())
                            .log(java.util.logging.Level.WARNING, "Impossible de charger les infos du cabinet", ex);
                    return null;
                }
            }

            @Override
            protected void done() {
                try {
                    cabinetPrincipal = get();
                    actualiserTextes();
                } catch (Exception ex) {
                    java.util.logging.Logger.getLogger(AProposPanel.class.getName())
                            .log(java.util.logging.Level.WARNING, "Échec de mise à jour À propos", ex);
                }
            }
        }.execute();
    }

    private JPanel creerCarteSupportDeveloppeur() {
        CardPanel card = new CardPanel(new BorderLayout(12, 8), 20, 16);
        JLabel titre = new JLabel("Support technique & Contacter le développeur");
        titre.setFont(new Font(UiTypography.sectionTitle().getFamily(), Font.BOLD, 16));
        titre.setForeground(UiColors.PRIMARY);

        JTextArea info = creerParagraphe();
        info.setText("Application DentalSoft — Développée par Rania Lamsakhar, Kawtar Chemaou & Souhayl Belayachi.\n"
                + "Assistance technique, signalement d'anomalie ou demande d'évolution : support@dentalsoft.ma");

        javax.swing.JButton btnContact = new ma.dentalsoft.ui.components.PillButton(
                "✉ Contacter le développeur", ma.dentalsoft.ui.components.PillButton.Style.TEAL_PRIMARY);
        btnContact.addActionListener(e -> ouvrirFormulaireContactDev());

        JPanel right = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        right.add(btnContact);

        card.add(titre, BorderLayout.NORTH);
        card.add(info, BorderLayout.CENTER);
        card.add(right, BorderLayout.EAST);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 125));
        return card;
    }

    private void ouvrirFormulaireContactDev() {
        javax.swing.JTextField txtObjet = new javax.swing.JTextField(26);
        javax.swing.JComboBox<String> cmbType = new javax.swing.JComboBox<>(
                new String[]{"Signaler un bug", "Suggestion d'amélioration", "Question technique"});
        JTextArea txtMsg = new JTextArea(5, 26);
        txtMsg.setLineWrap(true);
        txtMsg.setWrapStyleWord(true);

        JPanel form = new JPanel(new BorderLayout(0, 8));
        JPanel top = new JPanel(new GridLayout(4, 1, 0, 4));
        top.add(new JLabel("Type de demande :"));
        top.add(cmbType);
        top.add(new JLabel("Objet :"));
        top.add(txtObjet);
        form.add(top, BorderLayout.NORTH);
        form.add(new JScrollPane(txtMsg), BorderLayout.CENTER);

        ma.dentalsoft.ui.i18n.UiPopups.appliquerBoutonsLangue();
        int res = javax.swing.JOptionPane.showConfirmDialog(
                this, form, "Contacter l'équipe DentalSoft",
                javax.swing.JOptionPane.OK_CANCEL_OPTION, javax.swing.JOptionPane.PLAIN_MESSAGE);
        if (res != javax.swing.JOptionPane.OK_OPTION) {
            return;
        }
        String objet = txtObjet.getText().trim();
        String msg = txtMsg.getText().trim();
        if (objet.isEmpty() || msg.isEmpty()) {
            ma.dentalsoft.ui.i18n.UiPopups.warning(this,
                    "Veuillez renseigner l'objet et votre message.", "Contact développeur");
            return;
        }
        try {
            java.nio.file.Path logPath = java.nio.file.Path.of(
                    System.getProperty("user.home"), ".dentalsoft", "support_messages.log");
            java.nio.file.Files.createDirectories(logPath.getParent());
            String entree = "[" + java.time.LocalDateTime.now() + "] (" + cmbType.getSelectedItem()
                    + ") " + objet + " — " + msg + System.lineSeparator();
            java.nio.file.Files.writeString(logPath, entree,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            ma.dentalsoft.ui.i18n.UiPopups.info(this,
                    "Votre message a bien été transmis à l'équipe support (support@dentalsoft.ma).",
                    "Message envoyé");
        } catch (Exception ex) {
            ma.dentalsoft.ui.i18n.UiPopups.error(this,
                    "Impossible d'enregistrer votre message : " + ex.getMessage(), "Contact développeur");
        }
    }

    private JPanel creerSection(JLabel titre, JTextArea body, int maxHeight) {
        CardPanel card = new CardPanel(new BorderLayout(0, 8), 20, 16);
        titre.setFont(new Font(UiTypography.sectionTitle().getFamily(), Font.BOLD, 16));
        titre.setForeground(UiColors.PRIMARY);
        card.add(titre, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, maxHeight));
        return card;
    }

    private static JTextArea creerParagraphe() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(UiTypography.body());
        area.setBorder(null);
        return area;
    }

    private void actualiserTextes() {
        String nomCabinet = (cabinetPrincipal != null && cabinetPrincipal.getNom() != null && !cabinetPrincipal.getNom().isBlank())
                ? cabinetPrincipal.getNom().trim()
                : "";

        lblTitle.setText(nomCabinet.isEmpty()
                ? I18nManager.get("about.title")
                : I18nManager.get("about.title") + " — " + nomCabinet);
        lblSubtitle.setText(I18nManager.get("about.subtitle"));
        lblMissionTitle.setText(I18nManager.get("about.mission_title"));
        String descDb = (cabinetPrincipal != null && cabinetPrincipal.getDescription() != null && !cabinetPrincipal.getDescription().isBlank())
                ? cabinetPrincipal.getDescription().trim() + "\n\n"
                : "";
        txtMission.setText(descDb + I18nManager.get("about.mission_body"));

        lblSpecialtiesTitle.setText(I18nManager.get("about.specialties_title"));
        txtSpecialties.setText(I18nManager.get("about.specialties_body"));

        lblHoursTitle.setText(I18nManager.get("about.hours_title"));
        txtHours.setText(I18nManager.get("about.hours_body"));

        lblContactTitle.setText(I18nManager.get("about.contact_title"));
        StringBuilder contact = new StringBuilder();
        if (cabinetPrincipal != null) {
            if (cabinetPrincipal.getAdresse() != null && !cabinetPrincipal.getAdresse().isBlank()) {
                contact.append("Adresse : ").append(cabinetPrincipal.getAdresse().trim()).append("\n");
            }
            if (cabinetPrincipal.getTelephone1() != null && !cabinetPrincipal.getTelephone1().isBlank()) {
                contact.append("Téléphone : ").append(cabinetPrincipal.getTelephone1().trim());
                if (cabinetPrincipal.getTelephone2() != null && !cabinetPrincipal.getTelephone2().isBlank()) {
                    contact.append(" / ").append(cabinetPrincipal.getTelephone2().trim());
                }
                contact.append("\n");
            }
            if (cabinetPrincipal.getEmail() != null && !cabinetPrincipal.getEmail().isBlank()) {
                contact.append("Email : ").append(cabinetPrincipal.getEmail().trim()).append("\n");
            }
            if (cabinetPrincipal.getSiteWeb() != null && !cabinetPrincipal.getSiteWeb().isBlank()) {
                contact.append("Site web : ").append(cabinetPrincipal.getSiteWeb().trim()).append("\n");
            }
            if (!contact.isEmpty()) contact.append("\n");
        }
        contact.append(I18nManager.get("about.quality_body"));
        txtContact.setText(contact.toString());

        lblFooter.setText(I18nManager.get("about.version"));
        I18nManager.applyOrientation(this);
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        I18nManager.removeListener(i18nListener);
    }
}
