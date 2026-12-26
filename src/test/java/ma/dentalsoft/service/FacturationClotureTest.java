package ma.dentalsoft.service;

import ma.dentalsoft.domain.Facture;
import ma.dentalsoft.domain.LigneFacture;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.dto.ConsultationMontantsDTO;
import ma.dentalsoft.dto.FacturationClotureDTO;
import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.FactureRepository;
import ma.dentalsoft.service.impl.ConsultationServiceImpl;
import ma.dentalsoft.service.impl.FactureServiceImpl;
import ma.dentalsoft.session.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class FacturationClotureTest {

    @AfterEach
    void tearDown() {
        SessionManager.getInstance().fermer();
    }

    @Test
    void clotureGenereFactureMetAJourSfNotifieSecretairesEtBloqueDoubleFacturation() throws Exception {
        var role = new Role(2L, Role.MEDECIN, "Médecin", Set.of(Permission.GERER_CAISSE));
        SessionManager.getInstance().ouvrir(new Medecin(
                2L, "Alami", "Sara", "dr.alami", "h", true, role, "Ortho"));

        List<Facture> factures = new ArrayList<>();
        AtomicReference<BigDecimal> deltaSf = new AtomicReference<>(BigDecimal.ZERO);
        AtomicBoolean notifAppelee = new AtomicBoolean(false);

        FactureRepository repo = new FactureRepository() {
            @Override public Optional<ConsultationMontantsDTO> verrouillerConsultation(Connection cn, long id) { return Optional.empty(); }
            @Override public Optional<Facture> trouverParConsultation(Connection cn, long cid) {
                return factures.stream().filter(f -> f.getConsultationId() == cid).findFirst();
            }
            @Override public Optional<Facture> trouverParId(Connection cn, long id) { return Optional.empty(); }
            @Override public Optional<Facture> verrouillerFacture(Connection cn, long id) { return Optional.empty(); }
            @Override public List<Facture> listerToutes(Connection cn) { return factures; }
            @Override public long obtenirSituationFinanciere(Connection cn, long dossierId, long auteurId) { return 77L; }
            @Override public Facture inserer(Connection cn, Facture f) {
                f.setId((long) (factures.size() + 1));
                factures.add(f);
                return f;
            }
            @Override public void insererLignes(Connection cn, List<LigneFacture> lignes) {}
            @Override public List<LigneFacture> listerLignes(Connection cn, long fid) { return List.of(); }
            @Override public BigDecimal calculerTotalPaye(Connection cn, long fid) { return BigDecimal.ZERO; }
            @Override public void valider(Connection cn, long fid, long mod) {}
            @Override public void annuler(Connection cn, long fid, String m, long mod) {}
            @Override public void ajusterSituationFinanciere(Connection cn, long sfId, BigDecimal delta, long mod) {
                deltaSf.set(deltaSf.get().add(delta));
            }
        };

        Connection fakeCn = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(), new Class<?>[]{Connection.class}, (p, m, a) -> null);

        FactureServiceImpl service = new FactureServiceImpl(new ConsultationServiceImpl(), repo) {
            @Override protected Connection ouvrirConnexion() { return fakeCn; }
            @Override protected void notifierSecretairesFacture(
                    Connection cn, FacturationClotureDTO dto, String numero, BigDecimal total, Long auteurId) {
                notifAppelee.set(true);
            }
        };

        var dto = new FacturationClotureDTO(
                55L, 12L, null, 2L, "Aya El Mansouri", "Dr. Sara Alami",
                List.of(new FacturationClotureDTO.LigneCloture("Détartrage", 1, new BigDecimal("350.00"), new BigDecimal("350.00"))),
                new BigDecimal("350.00"), LocalDateTime.now());

        FactureDTO generee = service.facturerConsultationCloturee(dto);
        assertEquals("VALIDEE", generee.statut());
        assertEquals(new BigDecimal("350.00"), generee.total());
        assertEquals(new BigDecimal("350.00"), deltaSf.get());
        assertTrue(notifAppelee.get());

        // Tentative de double facturation -> ValidationException obligatoire (§4)
        assertThrows(ValidationException.class, () -> service.facturerConsultationCloturee(dto));
    }
}
