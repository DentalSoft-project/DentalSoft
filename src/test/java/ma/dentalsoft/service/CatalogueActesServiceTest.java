package ma.dentalsoft.service;

import junit.framework.TestCase;
import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.shared.AccesRefuseException;

import java.math.BigDecimal;

public class CatalogueActesServiceTest extends TestCase {

    @Override
    protected void setUp() {
        TestSessions.fermer();
        TestSessions.ouvrirMedecin();
    }

    @Override
    protected void tearDown() {
        TestSessions.fermer();
    }

    public void testAjouterModifierEtArchiverUnActe() throws Exception {
        CatalogueActesService service = new CatalogueActesService(new InMemoryActeCatalogueRepository());

        Acte ajoute = service.ajouter("Orthodontie", "Orthodontie", "Contrôle", new BigDecimal("200.00"));
        Acte modifie = service.modifier(
                ajoute.getId(), "Suivi orthodontique", "Orthodontie", "Contrôle mensuel",
                new BigDecimal("250.00")
        );

        assertEquals(ajoute.getId(), modifie.getId());
        assertEquals("Suivi orthodontique", modifie.getLibelle());
        assertEquals(new BigDecimal("250.00"), modifie.getPrix());

        Acte archive = service.changerDisponibilite(modifie.getId(), false);
        assertFalse(archive.isActif());
        assertFalse(service.listerActifs().stream().anyMatch(acte -> acte.getId().equals(archive.getId())));

        Acte reactive = service.changerDisponibilite(archive.getId(), true);
        assertTrue(reactive.isActif());
    }

    public void testLeCatalogueRefuseLesLibellesDupliquesEtLesPrixNegatifs() throws Exception {
        CatalogueActesService service = new CatalogueActesService(new InMemoryActeCatalogueRepository());

        try {
            service.ajouter("Détartrage", "Prévention", "", new BigDecimal("100.00"));
            fail("Un libellé déjà présent ne doit pas être ajouté une seconde fois");
        } catch (IllegalArgumentException expected) {
            assertTrue(true);
        }

        try {
            service.ajouter("Nouveau soin", "Soins", "", new BigDecimal("-1.00"));
            fail("Un tarif négatif ne doit pas être accepté");
        } catch (IllegalArgumentException expected) {
            assertTrue(true);
        }
    }

    public void testLaModificationDuCatalogueEstReserveeAuMedecinOuAdministrateur() throws Exception {
        TestSessions.fermer();
        TestSessions.ouvrirSecretaire();
        CatalogueActesService service = new CatalogueActesService(new InMemoryActeCatalogueRepository());

        try {
            service.ajouter("Nouveau soin", "Soins", "", BigDecimal.ZERO);
            fail("Une secrétaire ne doit pas pouvoir modifier le catalogue");
        } catch (AccesRefuseException expected) {
            assertTrue(true);
        }
    }
}
