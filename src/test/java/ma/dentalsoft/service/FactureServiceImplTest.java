package ma.dentalsoft.service;

import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.Intervention;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.security.SessionManager;
import ma.dentalsoft.service.api.ConsultationService;
import ma.dentalsoft.service.impl.ConsultationServiceImpl;
import ma.dentalsoft.service.impl.FactureServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Tests en mémoire uniquement : aucune connexion JDBC ni donnée de base modifiée. */
class FactureServiceImplTest {

    @AfterEach
    void deconnecter() {
        SessionManager.logout();
        ma.dentalsoft.session.SessionManager.getInstance().fermer();
    }

    private void connecter(String role) {
        Set<Permission> permissions = role.equals("MEDECIN")
                ? Set.of(Permission.GERER_CAISSE, Permission.CONSULTATIONS_CONSULTER,
                        Permission.CONSULTATIONS_CREER, Permission.CONSULTATIONS_MODIFIER)
                : Set.of(Permission.GERER_CAISSE);
        var utilisateur = new Utilisateur(1L, "Test", "Finance", "test", "inutilise", true,
                new Role(1L, role, role, permissions)) { };
        ma.dentalsoft.session.SessionManager.getInstance().ouvrir(utilisateur);
        SessionManager.login("test", role);
    }

    @Test
    void derive850DepuisLesInterventionsM5PourLeMedecin() throws Exception {
        connecter("MEDECIN");
        var actes = new InMemoryActeCatalogueRepository();
        Acte secondActe = actes.inserer(new Acte(null, "Acte fictif B", "Soins", null,
                new BigDecimal("400.00"), true));
        ConsultationService m5 = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), actes);
        Consultation consultation = m5.demarrerConsultation(7L, 1L, null);
        m5.ajouterIntervention(consultation.getId(), 1L, null, 1);
        m5.ajouterIntervention(consultation.getId(), secondActe.getId(), null, 1);

        var apercu = new FactureServiceImpl(m5).previsualiserFacture(consultation.getId());

        assertEquals(consultation.getId(), apercu.consultationId());
        assertEquals(new BigDecimal("850.00"), apercu.total());
        assertEquals("EN_COURS", consultation.getStatut());
    }

    @Test
    void respecteLaQuantiteEtLaPrecisionDecimalePourLeMedecin() throws Exception {
        connecter("MEDECIN");
        var actes = new InMemoryActeCatalogueRepository();
        Acte acte = actes.inserer(new Acte(null, "Acte fictif", "Soins", null,
                new BigDecimal("0.10"), true));
        ConsultationService m5 = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), actes);
        Consultation consultation = m5.demarrerConsultation(7L, 1L, null);
        m5.ajouterIntervention(consultation.getId(), acte.getId(), null, 3);

        var apercu = new FactureServiceImpl(m5).previsualiserFacture(consultation.getId());

        assertEquals(new BigDecimal("0.30"), apercu.total());
    }

    @Test
    void refuseLesAccesNonAutorisesAvantLaLectureM5() {
        ConsultationService m5 = new ConsultationServiceImpl() {
            @Override
            public BigDecimal calculerTotalConsultation(Long id) {
                fail("M5 ne doit pas être consulté sans autorisation.");
                return BigDecimal.ZERO;
            }
        };
        var service = new FactureServiceImpl(m5);
        SessionManager.logout();
        ma.dentalsoft.session.SessionManager.getInstance().fermer();
        assertThrows(SecurityException.class, () -> service.previsualiserFacture(1L));
        connecter("ADMIN");
        assertThrows(SecurityException.class, () -> service.previsualiserFacture(1L));
        ma.dentalsoft.session.SessionManager.getInstance().fermer();
        assertThrows(SecurityException.class, () -> service.previsualiserFacture(1L));
    }

    @Test
    void refuseLesIdentifiantsInvalides() {
        connecter("SECRETAIRE");
        var service = new FactureServiceImpl(new ConsultationServiceImpl());
        assertThrows(IllegalArgumentException.class, () -> service.previsualiserFacture(null));
        assertThrows(IllegalArgumentException.class, () -> service.previsualiserFacture(0L));
        assertThrows(IllegalArgumentException.class, () -> service.previsualiserFacture(-1L));
    }

    @Test
    void refuseLesMontantsInvalidesSansLesArrondirSilencieusement() {
        connecter("SECRETAIRE");
        for (BigDecimal total : new BigDecimal[]{null, new BigDecimal("-0.01"),
                new BigDecimal("0.001"), new BigDecimal("10000000000.00")}) {
            ConsultationService m5 = new ConsultationServiceImpl() {
                @Override
                public BigDecimal calculerTotalConsultation(Long id) {
                    return total;
                }
            };
            var service = new FactureServiceImpl(m5);
            assertThrows(IllegalStateException.class, () -> service.previsualiserFacture(1L));
        }
    }

    @Test
    void encapsuleLesErreursSqlDansUneExceptionApplicative() {
        connecter("SECRETAIRE");
        ConsultationService m5 = new ConsultationServiceImpl() {
            @Override
            public BigDecimal calculerTotalConsultation(Long id) throws SQLException {
                throw new SQLException("database unavailable");
            }
        };

        DatabaseException erreur = assertThrows(DatabaseException.class,
                () -> new FactureServiceImpl(m5).previsualiserFacture(1L));

        assertEquals("Échec du calcul de l'aperçu de facture.", erreur.getMessage());
        assertInstanceOf(SQLException.class, erreur.getCause());
    }

    @Test
    void refuseUneConsultationInconnue() throws Exception {
        connecter("MEDECIN");
        var service = new FactureServiceImpl(new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(), new InMemoryActeCatalogueRepository()));

        assertThrows(IllegalArgumentException.class, () -> service.previsualiserFacture(999L));
    }
}
