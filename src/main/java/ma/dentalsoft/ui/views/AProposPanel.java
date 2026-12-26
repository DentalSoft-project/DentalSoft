package ma.dentalsoft.ui.views;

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
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;

/** Page « À propos » expliquant le rôle et le fonctionnement de DentalSoft (§6). */
public class AProposPanel extends JPanel {

    private final JLabel lblTitle = new JLabel();
    private final JLabel lblSubtitle = new JLabel();
    private final JLabel lblMissionTitle = new JLabel();
    private final JTextArea txtMission = creerParagraphe();
    private final JLabel lblWorkflowTitle = new JLabel();
    private final JTextArea txtWorkflow = creerParagraphe();
    private final JLabel lblTechTitle = new JLabel();
    private final JTextArea txtTech = creerParagraphe();
    private final JLabel lblVersion = new JLabel();

    private final Runnable i18nListener = this::actualiserTextes;

    public AProposPanel() {
        setLayout(new BorderLayout());
        setOpaque(false);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        lblTitle.setFont(new Font(UiTypography.pageTitle().getFamily(), Font.BOLD, 24));
        lblTitle.setForeground(UiColors.PRIMARY);
        lblSubtitle.setFont(UiTypography.body());
        lblSubtitle.setForeground(UiColors.SECONDARY);

        content.add(lblTitle);
        content.add(Box.createVerticalStrut(4));
        content.add(lblSubtitle);
        content.add(Box.createVerticalStrut(18));

        content.add(creerSection(lblMissionTitle, txtMission));
        content.add(Box.createVerticalStrut(14));
        content.add(creerSection(lblWorkflowTitle, txtWorkflow));
        content.add(Box.createVerticalStrut(14));
        content.add(creerSection(lblTechTitle, txtTech));
        content.add(Box.createVerticalStrut(18));

        lblVersion.setFont(UiTypography.bold(12));
        lblVersion.setForeground(UiColors.ACCENT);
        content.add(lblVersion);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        add(scroll, BorderLayout.CENTER);

        actualiserTextes();
        I18nManager.addListener(i18nListener);
    }

    private JPanel creerSection(JLabel titre, JTextArea body) {
        CardPanel card = new CardPanel(new BorderLayout(0, 8), 20, 18);
        titre.setFont(new Font(UiTypography.sectionTitle().getFamily(), Font.BOLD, 16));
        titre.setForeground(UiColors.PRIMARY);
        card.add(titre, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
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
        lblTitle.setText(I18nManager.get("about.title"));
        lblSubtitle.setText(I18nManager.get("about.subtitle"));
        lblMissionTitle.setText(I18nManager.get("about.mission_title"));
        txtMission.setText(I18nManager.get("about.mission_body"));
        lblWorkflowTitle.setText(I18nManager.get("about.workflow_title"));
        txtWorkflow.setText(I18nManager.get("about.workflow_body"));
        lblTechTitle.setText(I18nManager.get("about.tech_title"));
        txtTech.setText(I18nManager.get("about.tech_body"));
        lblVersion.setText(I18nManager.get("about.version"));
        I18nManager.applyOrientation(this);
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        I18nManager.removeListener(i18nListener);
    }
}
