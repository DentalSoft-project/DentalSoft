package ma.dentalsoft.service;

import junit.framework.TestCase;
import ma.dentalsoft.dto.CertificatMedicalSaisieDTO;
import ma.dentalsoft.dto.MedicamentSaisieDTO;
import ma.dentalsoft.dto.OrdonnanceDemandeDTO;
import ma.dentalsoft.dto.PrescriptionSaisieDTO;
import ma.dentalsoft.security.SessionManager;

import java.time.LocalDate;
import java.util.List;

public class DocumentMedicalServiceTest extends TestCase {
    @Override
    protected void tearDown() {
        SessionManager.logout();
    }

    public void testDureeCertificatCompteLesDeuxBornes() {
        LocalDate debut = LocalDate.of(2026, 12, 1);
        assertEquals(1, CertificatMedicalService.calculerDuree(debut, debut));
        assertEquals(3, CertificatMedicalService.calculerDuree(debut, debut.plusDays(2)));
    }

    public void testCertificatRefuseUneDateDeFinAnterieure() {
        LocalDate debut = LocalDate.of(2026, 12, 2);
        try {
            CertificatMedicalService.calculerDuree(debut, debut.minusDays(1));
            fail("Une date de fin antérieure au début doit être rejetée.");
        } catch (IllegalArgumentException expected) {
            assertTrue(true);
        }
    }

    public void testOrdonnanceExigeAuMoinsUnMedicamentAvantToutAccesBase() throws Exception {
        SessionManager.login("medecin.test", "MEDECIN", 1L);
        OrdonnanceService service = new OrdonnanceService();

        try {
            service.creer(new OrdonnanceDemandeDTO(1L, null, List.of()));
            fail("Une ordonnance vide doit être rejetée.");
        } catch (IllegalArgumentException expected) {
            assertTrue(true);
        }
    }

    public void testOrdonnanceRefuseUneQuantiteNonPositive() throws Exception {
        SessionManager.login("medecin.test", "MEDECIN", 1L);
        OrdonnanceService service = new OrdonnanceService();
        PrescriptionSaisieDTO prescription =
                new PrescriptionSaisieDTO(1L, "1 fois par jour", 0, 3, "");

        try {
            service.creer(new OrdonnanceDemandeDTO(1L, null, List.of(prescription)));
            fail("La quantité de la prescription doit être positive.");
        } catch (IllegalArgumentException expected) {
            assertTrue(true);
        }
    }

    public void testOrdonnanceEstReserveeAuMedecin() throws Exception {
        SessionManager.login("secretaire.test", "SECRETAIRE");
        try {
            new OrdonnanceService().creer(null);
            fail("Une secrétaire ne peut pas créer d'ordonnance.");
        } catch (SecurityException expected) {
            assertTrue(true);
        }
    }

    public void testCatalogueMedicamentValideLesChampsAvantLaPersistance() throws Exception {
        SessionManager.login("medecin.test", "MEDECIN", 1L);
        MedicamentService service = new MedicamentService();

        try {
            service.ajouter(new MedicamentSaisieDTO("  ", "Comprimé", "500 mg", ""));
            fail("Le nom du médicament est obligatoire.");
        } catch (IllegalArgumentException expected) {
            assertTrue(true);
        }
    }

    public void testCertificatExigeUnMotif() throws Exception {
        SessionManager.login("medecin.test", "MEDECIN", 1L);
        CertificatMedicalService service = new CertificatMedicalService();
        LocalDate date = LocalDate.of(2026, 12, 2);

        try {
            service.creer(new CertificatMedicalSaisieDTO(1L, date, date, " ", null));
            fail("Le motif est obligatoire.");
        } catch (IllegalArgumentException expected) {
            assertTrue(true);
        }
    }
}
