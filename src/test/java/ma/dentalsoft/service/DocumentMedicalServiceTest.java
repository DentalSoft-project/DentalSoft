package ma.dentalsoft.service;

import junit.framework.TestCase;
import ma.dentalsoft.dto.CertificatMedicalSaisieDTO;
import ma.dentalsoft.dto.MedicamentSaisieDTO;
import ma.dentalsoft.dto.OrdonnanceDemandeDTO;
import ma.dentalsoft.dto.PrescriptionSaisieDTO;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Secretaire;
import ma.dentalsoft.session.SessionManager;

import java.time.LocalDate;
import java.util.List;
import java.util.EnumSet;
import java.util.Set;

public class DocumentMedicalServiceTest extends TestCase {
    @Override
    protected void tearDown() {
        SessionManager.getInstance().fermer();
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
        ouvrirSessionMedecin();
        OrdonnanceService service = new OrdonnanceService();

        try {
            service.creer(new OrdonnanceDemandeDTO(1L, null, List.of()));
            fail("Une ordonnance vide doit être rejetée.");
        } catch (IllegalArgumentException expected) {
            assertTrue(true);
        }
    }

    public void testOrdonnanceRefuseUneQuantiteNonPositive() throws Exception {
        ouvrirSessionMedecin();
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
        var role = new Role(2L, Role.SECRETAIRE, "Secrétaire", EnumSet.allOf(Permission.class));
        SessionManager.getInstance().ouvrir(new Secretaire(
                2L, "Test", "Secrétaire", "secretaire.test", "hash", true, role, null, null));
        try {
            new OrdonnanceService().creer(null);
            fail("Une secrétaire ne peut pas créer d'ordonnance.");
        } catch (SecurityException expected) {
            assertTrue(true);
        }
    }

    public void testCatalogueMedicamentValideLesChampsAvantLaPersistance() throws Exception {
        ouvrirSessionMedecin();
        MedicamentService service = new MedicamentService();

        try {
            service.ajouter(new MedicamentSaisieDTO("  ", "Comprimé", "500 mg", ""));
            fail("Le nom du médicament est obligatoire.");
        } catch (IllegalArgumentException expected) {
            assertTrue(true);
        }
    }

    public void testCertificatExigeUnMotif() throws Exception {
        ouvrirSessionMedecin();
        CertificatMedicalService service = new CertificatMedicalService();
        LocalDate date = LocalDate.of(2026, 12, 2);

        try {
            service.creer(new CertificatMedicalSaisieDTO(1L, date, date, " ", null));
            fail("Le motif est obligatoire.");
        } catch (IllegalArgumentException expected) {
            assertTrue(true);
        }
    }

    public void testOrdonnanceExigeUnePermissionExplicite() throws Exception {
        var role = new Role(1L, Role.MEDECIN, "Médecin", Set.of());
        SessionManager.getInstance().ouvrir(new Medecin(
                1L, "Test", "Médecin", "medecin.sans.droit", "hash", true, role, "Dentisterie"));

        try {
            new OrdonnanceService().creer(null);
            fail("Un médecin sans le droit de création ne peut pas créer d'ordonnance.");
        } catch (ma.dentalsoft.shared.AccesRefuseException expected) {
            assertTrue(true);
        }
    }

    private void ouvrirSessionMedecin() {
        var role = new Role(1L, Role.MEDECIN, "Médecin", EnumSet.of(
                Permission.ORDONNANCES_CONSULTER, Permission.ORDONNANCES_CREER,
                Permission.ORDONNANCES_MODIFIER, Permission.ORDONNANCES_ARCHIVER,
                Permission.CERTIFICATS_CONSULTER, Permission.CERTIFICATS_CREER,
                Permission.CERTIFICATS_MODIFIER, Permission.CERTIFICATS_ARCHIVER
        ));
        SessionManager.getInstance().ouvrir(new Medecin(
                1L, "Test", "Médecin", "medecin.test", "hash", true, role, "Dentisterie"));
    }
}
