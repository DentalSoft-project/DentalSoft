package ma.dentalsoft.service;

import junit.framework.TestCase;
import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.security.SessionManager;
import ma.dentalsoft.service.impl.ConsultationServiceImpl;

import java.math.BigDecimal;

public class ConsultationServiceImplTest extends TestCase {

    public void testSuspensionPuisRepriseConserveLaConsultation() throws Exception {
        SessionManager.login("medecin.test", "MEDECIN", 99L);
        InMemoryConsultationModuleRepository consultations = new InMemoryConsultationModuleRepository();
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                consultations, new InMemoryActeCatalogueRepository()
        );

        Consultation consultation = service.demarrerConsultation(10L, 99L, 1L);
        Long idInitial = consultation.getId();

        Consultation suspendue = service.suspendreConsultation(idInitial);
        assertEquals("SUSPENDUE", suspendue.getStatut());

        Consultation reprise = service.reprendreConsultation(idInitial, 2L);
        assertEquals(idInitial, reprise.getId());
        assertEquals(Long.valueOf(2L), reprise.getRdvId());
        assertEquals("EN_COURS", reprise.getStatut());
    }

    public void testConsultationSuspendueNePeutPasEtreSuspendueDeuxFois() throws Exception {
        SessionManager.login("medecin.test", "MEDECIN", 99L);
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), new InMemoryActeCatalogueRepository()
        );
        Consultation consultation = service.demarrerConsultation(11L, 99L, 3L);

        service.suspendreConsultation(consultation.getId());
        try {
            service.suspendreConsultation(consultation.getId());
            fail("Une consultation suspendue ne doit pas être suspendue une seconde fois");
        } catch (IllegalStateException expected) {
            assertTrue(true);
        }
    }

    public void testTerminerConsultationEtBloquerLesModifications() throws Exception {
        SessionManager.login("medecin.test", "MEDECIN", 99L);
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), new InMemoryActeCatalogueRepository()
        );
        Consultation consultation = service.demarrerConsultation(12L, 99L, 4L);

        Consultation terminee = service.terminerConsultation(consultation.getId());
        assertEquals("TERMINEE", terminee.getStatut());

        Acte acte = new InMemoryActeCatalogueRepository().listerActifs().get(0);
        try {
            service.ajouterIntervention(consultation.getId(), acte.getId(), null, 1);
            fail("Une consultation terminée ne doit plus accepter d'intervention");
        } catch (IllegalStateException expected) {
            assertTrue(true);
        }
    }

    public void testInterventionEstInstantaneeDansLaBaseDuCatalogueEtCalculeeParQuantite() throws Exception {
        SessionManager.login("medecin.test", "MEDECIN", 99L);
        InMemoryConsultationModuleRepository consultations = new InMemoryConsultationModuleRepository();
        InMemoryActeCatalogueRepository actes = new InMemoryActeCatalogueRepository();
        ConsultationServiceImpl service = new ConsultationServiceImpl(consultations, actes);
        Consultation consultation = service.demarrerConsultation(13L, 99L, null);
        Acte acte = actes.listerActifs().get(0);

        service.ajouterIntervention(consultation.getId(), acte.getId(), "11", 2);

        assertEquals(new BigDecimal("900.00"), service.calculerTotalConsultation(consultation.getId()));
        assertEquals("Détartrage", service.listerInterventions(consultation.getId()).get(0).getLibelleActeSnapshot());
    }

    public void testAnnulationVerrouilleLesModifications() throws Exception {
        SessionManager.login("medecin.test", "MEDECIN", 99L);
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), new InMemoryActeCatalogueRepository()
        );
        Consultation consultation = service.demarrerConsultation(14L, 99L, null);

        assertEquals("ANNULEE", service.annulerConsultation(consultation.getId()).getStatut());
        try {
            service.terminerConsultation(consultation.getId());
            fail("Une consultation annulée ne peut pas être terminée");
        } catch (IllegalStateException expected) {
            assertTrue(true);
        }
    }

    public void testObservationEtHistoriqueSontRechargesDepuisLeService() throws Exception {
        SessionManager.login("medecin.test", "MEDECIN", 99L);
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), new InMemoryActeCatalogueRepository()
        );
        Consultation consultation = service.demarrerConsultation(15L, 99L, null);

        Consultation modifiee = service.enregistrerObservation(consultation.getId(), "Contrôle dentaire");

        assertEquals("Contrôle dentaire", modifiee.getObservation());
        assertEquals(1, service.listerConsultationsDossier(15L).size());
        assertEquals(consultation.getId(), service.trouverConsultation(consultation.getId()).getId());
    }

    public void testUnRendezVousNePeutPasDemarrerDeuxConsultations() throws Exception {
        SessionManager.login("medecin.test", "MEDECIN", 99L);
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), new InMemoryActeCatalogueRepository()
        );
        service.demarrerConsultation(16L, 99L, 5L);

        try {
            service.demarrerConsultation(17L, 99L, 5L);
            fail("Un rendez-vous ne peut avoir qu'une consultation");
        } catch (IllegalStateException expected) {
            assertTrue(true);
        }
    }

    public void testMedecinNePeutNiVoirNiListerLesConsultationsDunConfrere() throws Exception {
        SessionManager.login("medecin.test", "MEDECIN", 98L);
        InMemoryConsultationModuleRepository consultations = new InMemoryConsultationModuleRepository();
        Consultation autreMedecin = consultations.inserer(new Consultation(18L, 99L, null));
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                consultations, new InMemoryActeCatalogueRepository()
        );

        assertTrue(service.listerConsultationsDossier(18L).isEmpty());
        try {
            service.trouverConsultation(autreMedecin.getId());
            fail("Un médecin ne doit pas consulter le dossier d'un confrère.");
        } catch (SecurityException expected) {
            assertTrue(true);
        }
    }
}