package ma.dentalsoft.service;

import junit.framework.TestCase;

import java.time.LocalDateTime;

public class DossierMedicalRetentionPolicyTest extends TestCase {
    public void testConservationDeCinqAnsParDefaut() {
        DossierMedicalRetentionPolicy policy = new DossierMedicalRetentionPolicy(5);
        LocalDateTime maintenant = LocalDateTime.of(2026, 11, 19, 12, 0);
        assertEquals(LocalDateTime.of(2021, 11, 19, 12, 0), policy.dateLimite(maintenant));
    }

    public void testDureeDeConservationMinimale() {
        try {
            new DossierMedicalRetentionPolicy(0);
            fail("Une durée de conservation nulle devrait être refusée");
        } catch (IllegalArgumentException expected) {
            assertTrue(true);
        }
    }
}
