package ma.dentalsoft.ui.i18n;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import static org.junit.jupiter.api.Assertions.*;

class I18nManagerTest {

    @AfterEach
    void resetFr() {
        I18nManager.setLangue(I18nManager.Langue.FR);
    }

    @Test
    void basculeEntreFrEnArEtActiveRtlPourLArabe() {
        I18nManager.setLangue(I18nManager.Langue.FR);
        assertFalse(I18nManager.isRtl());
        assertEquals("Agenda", I18nManager.get("nav.agenda"));

        I18nManager.setLangue(I18nManager.Langue.EN);
        assertFalse(I18nManager.isRtl());
        assertEquals("Schedule", I18nManager.get("nav.agenda"));

        I18nManager.setLangue(I18nManager.Langue.AR);
        assertTrue(I18nManager.isRtl());
        assertEquals("الأجندة", I18nManager.get("nav.agenda"));
    }

    @Test
    void toggleEnglishTraduitTouteUneArborescenceSwingEtRestaureEnFrancais() {
        JPanel panel = new JPanel();
        JLabel lbl = new JLabel("Tableau de bord");
        JButton btn = new JButton("Clôturer la consultation");
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Facturation", new JPanel());
        tabs.addTab("Paiements", new JPanel());
        panel.add(lbl);
        panel.add(btn);
        panel.add(tabs);

        // Bascule vers EN via toggleEnglish()
        assertEquals(I18nManager.Langue.EN, I18nManager.toggleEnglish());
        I18nManager.translateTree(panel);
        assertEquals("Dashboard", lbl.getText());
        assertEquals("Close Consultation", btn.getText());
        assertEquals("Billing", tabs.getTitleAt(0));
        assertEquals("Payments", tabs.getTitleAt(1));
        assertEquals("Hello Dr. Sara Alami !", I18nManager.translateText("Bonjour Dr. Sara Alami !"));

        // Retour vers FR -> textes originaux restaurés
        assertEquals(I18nManager.Langue.FR, I18nManager.toggleEnglish());
        I18nManager.translateTree(panel);
        assertEquals("Tableau de bord", lbl.getText());
        assertEquals("Clôturer la consultation", btn.getText());
        assertEquals("Facturation", tabs.getTitleAt(0));
        assertEquals("Paiements", tabs.getTitleAt(1));
    }
}
