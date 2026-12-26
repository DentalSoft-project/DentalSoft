package ma.dentalsoft.ui.i18n;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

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
}
