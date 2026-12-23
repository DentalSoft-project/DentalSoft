package ma.dentalsoft.service;

import junit.framework.TestCase;
import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.service.impl.ConsultationServiceImpl;

import java.math.BigDecimal;

public class ConsultationServiceImplTest extends TestCase {

    @Override
    protected void setUp() {
        TestSessions.fermer();
        TestSessions.ouvrirMedecin();
    }

    @Override
    protected void tearDown() {
        TestSessions.fermer();
    }

    public void testSuspensionPuisRepriseConserveLaConsultation() throws Exception {
        InMemoryConsultationModuleRepository consultations = new InMemoryConsultationModuleRepository();
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                consultations, new InMemoryActeCatalogueRepository()
        );

        Consultation consultation = service.demarrerConsultation(10L, 42L, 1L);
        Long idInitial = consultation.getId();

        Consultation suspendue = service.suspendreConsultation(idInitial);
        assertEquals("SUSPENDUE", suspendue.getStatut());

        Consultation reprise = service.reprendreConsultation(idInitial, 2L);
        assertEquals(idInitial, reprise.getId());
        assertEquals(Long.valueOf(2L), reprise.getRdvId());
        assertEquals("EN_COURS", reprise.getStatut());
    }

    public void testConsultationSuspendueNePeutPasEtreSuspendueDeuxFois() throws Exception {
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), new InMemoryActeCatalogueRepository()
        );
        Consultation consultation = service.demarrerConsultation(11L, 42L, 3L);

        service.suspendreConsultation(consultation.getId());
        try {
            service.suspendreConsultation(consultation.getId());
            fail("Une consultation suspendue ne doit pas être suspendue une seconde fois");
        } catch (IllegalStateException expected) {
            assertTrue(true);
        }
    }

    public void testTerminerConsultationEtBloquerLesModifications() throws Exception {
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), new InMemoryActeCatalogueRepository()
        );
        Consultation consultation = service.demarrerConsultation(12L, 42L, 4L);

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
        InMemoryConsultationModuleRepository consultations = new InMemoryConsultationModuleRepository();
        InMemoryActeCatalogueRepository actes = new InMemoryActeCatalogueRepository();
        ConsultationServiceImpl service = new ConsultationServiceImpl(consultations, actes);
        Consultation consultation = service.demarrerConsultation(13L, 42L, null);
        Acte acte = actes.listerActifs().get(0);

        service.ajouterIntervention(consultation.getId(), acte.getId(), "11", 2);

        assertEquals(new BigDecimal("900.00"), service.calculerTotalConsultation(consultation.getId()));
        assertEquals("Détartrage", service.listerInterventions(consultation.getId()).get(0).getLibelleActeSnapshot());
    }

    public void testAnnulationVerrouilleLesModifications() throws Exception {
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), new InMemoryActeCatalogueRepository()
        );
        Consultation consultation = service.demarrerConsultation(14L, 42L, null);

        assertEquals("ANNULEE", service.annulerConsultation(consultation.getId()).getStatut());
        try {
            service.terminerConsultation(consultation.getId());
            fail("Une consultation annulée ne peut pas être terminée");
        } catch (IllegalStateException expected) {
            assertTrue(true);
        }
    }

    public void testObservationEtHistoriqueSontRechargesDepuisLeService() throws Exception {
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), new InMemoryActeCatalogueRepository()
        );
        Consultation consultation = service.demarrerConsultation(15L, 42L, null);

        Consultation modifiee = service.enregistrerObservation(consultation.getId(), "Contrôle dentaire");

        assertEquals("Contrôle dentaire", modifiee.getObservation());
        assertEquals(1, service.listerConsultationsDossier(15L).size());
        assertEquals(consultation.getId(), service.trouverConsultation(consultation.getId()).getId());
    }

    public void testUnRendezVousNePeutPasDemarrerDeuxConsultations() throws Exception {
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), new InMemoryActeCatalogueRepository()
        );
        service.demarrerConsultation(16L, 42L, 5L);

        try {
            service.demarrerConsultation(17L, 42L, 5L);
            fail("Un rendez-vous ne peut avoir qu'une consultation");
        } catch (IllegalStateException expected) {
            assertTrue(true);
        }
    }

    public void testMedecinNePeutNiVoirNiListerLesConsultationsDunConfrere() throws Exception {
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

    public void testRefuseDemarrageConsultationSurRdvNonConfirme() throws Exception {
        InMemoryConsultationModuleRepository consultations = new InMemoryConsultationModuleRepository();
        consultations.definirStatutRdv(90L, "PLANIFIE");
        consultations.definirStatutRdv(91L, "CONFIRME");
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                consultations, new InMemoryActeCatalogueRepository()
        );

        try {
            service.demarrerConsultation(20L, 42L, 90L);
            fail("Un rendez-vous non confirmé ne doit pas autoriser le démarrage d'une consultation.");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("n'est pas confirmé"));
        }

        Consultation autorisee = service.demarrerConsultation(20L, 42L, 91L);
        assertNotNull(autorisee.getId());
    }

    public void testModifierEtSupprimerInterventionTantQueConsultationEnCours() throws Exception {
        InMemoryActeCatalogueRepository actes = new InMemoryActeCatalogueRepository();
        ma.dentalsoft.domain.Acte acte = actes.inserer(new ma.dentalsoft.domain.Acte(
                null, "Détartrage", "Prévention", "Complet", new java.math.BigDecimal("300.00"), true));
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), actes);
        Consultation c = service.demarrerConsultation(21L, 42L, null);
        ma.dentalsoft.domain.Intervention inter = service.ajouterIntervention(c.getId(), acte.getId(), "16", 1);

        ma.dentalsoft.domain.Intervention modifiee = service.modifierIntervention(c.getId(), inter.getId(), "26", 2);
        assertEquals("26", modifiee.getDent());
        assertEquals(2, modifiee.getQuantite());
        assertEquals(0, new java.math.BigDecimal("600.00").compareTo(service.calculerTotalConsultation(c.getId())));

        service.supprimerIntervention(c.getId(), inter.getId());
        assertTrue(service.listerInterventions(c.getId()).isEmpty());
        assertEquals(0, java.math.BigDecimal.ZERO.compareTo(service.calculerTotalConsultation(c.getId())));
    }

    public void testRefuseModificationEtSuppressionInterventionApresCloture() throws Exception {
        InMemoryActeCatalogueRepository actes = new InMemoryActeCatalogueRepository();
        ma.dentalsoft.domain.Acte acte = actes.inserer(new ma.dentalsoft.domain.Acte(
                null, "Extraction", "Chirurgie", "Simple", new java.math.BigDecimal("400.00"), true));
        ConsultationServiceImpl service = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), actes);
        Consultation c = service.demarrerConsultation(22L, 42L, null);
        ma.dentalsoft.domain.Intervention inter = service.ajouterIntervention(c.getId(), acte.getId(), "36", 1);
        service.terminerConsultation(c.getId());

        try {
            service.modifierIntervention(c.getId(), inter.getId(), "37", 2);
            fail("Modification interdite sur consultation terminée.");
        } catch (IllegalStateException expected) {
            assertTrue(true);
        }
        try {
            service.supprimerIntervention(c.getId(), inter.getId());
            fail("Suppression interdite sur consultation terminée.");
        } catch (IllegalStateException expected) {
            assertTrue(true);
        }
    }
}