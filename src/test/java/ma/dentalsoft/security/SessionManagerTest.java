package ma.dentalsoft.security;

import junit.framework.TestCase;

public class SessionManagerTest extends TestCase {

    public void testLoginMedecinConserveSonIdentifiant() {
        SessionManager.login("medecin.test", "MEDECIN", 42L);

        assertTrue(SessionManager.hasAccess("MEDECIN"));
        assertEquals(Long.valueOf(42L), SessionManager.getCurrentMedecinId());
    }

    public void testLoginSansIdentifiantMedecinEtLogoutEffacentLIdentifiant() {
        SessionManager.login("medecin.test", "MEDECIN", 42L);
        SessionManager.login("secretaire.test", "SECRETAIRE");

        assertNull(SessionManager.getCurrentMedecinId());

        SessionManager.login("medecin.test", "MEDECIN", 42L);
        SessionManager.logout();

        assertNull(SessionManager.getCurrentMedecinId());
        assertFalse(SessionManager.hasAccess("MEDECIN"));
    }
}
