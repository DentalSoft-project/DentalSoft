package ma.dentalsoft.security;

import junit.framework.TestCase;
import ma.dentalsoft.service.TestSessions;

public class SessionManagerTest extends TestCase {

    public void testLoginMedecinConserveSonIdentifiant() {
        TestSessions.fermer();
        TestSessions.ouvrirMedecin();
        SessionManager.login("medecin.test", "MEDECIN", 42L);

        assertTrue(SessionManager.hasAccess("MEDECIN"));
        assertEquals(Long.valueOf(42L), SessionManager.getCurrentMedecinId());
        TestSessions.fermer();
    }

    public void testLoginSansIdentifiantMedecinEtLogoutEffacentLIdentifiant() {
        TestSessions.fermer();
        TestSessions.ouvrirSecretaire();
        SessionManager.login("secretaire.test", "SECRETAIRE");

        assertNull(SessionManager.getCurrentMedecinId());

        SessionManager.logout();

        assertNull(SessionManager.getCurrentMedecinId());
        assertFalse(SessionManager.hasAccess("MEDECIN"));
    }
}
