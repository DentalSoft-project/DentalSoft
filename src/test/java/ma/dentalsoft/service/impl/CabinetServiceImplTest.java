package ma.dentalsoft.service.impl;

import ma.dentalsoft.domain.Admin;
import ma.dentalsoft.domain.CabinetMedical;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.CabinetRepository;
import ma.dentalsoft.session.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CabinetServiceImplTest {

    @AfterEach
    void tearDown() {
        SessionManager.getInstance().fermer();
    }

    @Test
    void adminPeutCreerPlusieursCabinetsEtAssocierPlusieursSecretaires() throws Exception {
        InMemoryCabinetRepo repo = new InMemoryCabinetRepo();
        CabinetServiceImpl service = new CabinetServiceImpl(repo) {
            @Override
            protected Connection ouvrirConnexion() { return null; }
        };

        var admin = new Admin(1L, "Admin", "Test", "admin", "h", true,
                new Role(1L, Role.ADMIN, "Administrateur", Set.of()));
        SessionManager.getInstance().ouvrir(admin);

        CabinetMedical c1 = service.creerCabinet(new CabinetMedical(null, "Cabinet Casa", "casa@ds.ma", "Casa", "0522000001", null, null, null));
        CabinetMedical c2 = service.creerCabinet(new CabinetMedical(null, "Cabinet Rabat", "rabat@ds.ma", "Rabat", "0537000002", null, null, null));

        assertNotNull(c1.getId());
        assertNotNull(c2.getId());
        assertEquals(2, service.listerCabinets().size());

        // Un médecin peut avoir plusieurs secrétaires
        service.associerSecretaire(2L, 3L);
        service.associerSecretaire(2L, 4L);
        assertEquals(List.of(3L, 4L), service.listerSecretairesDuMedecin(2L));

        service.dissocierSecretaire(2L, 3L);
        assertEquals(List.of(4L), service.listerSecretairesDuMedecin(2L));
    }

    @Test
    void nonAdminNePeutPasCreerDeCabinetEtNomVideEstRejete() {
        InMemoryCabinetRepo repo = new InMemoryCabinetRepo();
        CabinetServiceImpl service = new CabinetServiceImpl(repo) {
            @Override
            protected Connection ouvrirConnexion() { return null; }
        };

        // Non connecté
        assertThrows(SecurityException.class, () -> service.listerCabinets());

        // Médecin ne peut pas créer un cabinet
        var med = new Medecin(2L, "Alami", "Sara", "dr.alami", "h", true,
                new Role(2L, Role.MEDECIN, "Médecin", Set.of()), "Ortho");
        SessionManager.getInstance().ouvrir(med);
        assertThrows(SecurityException.class, () -> service.creerCabinet(
                new CabinetMedical(null, "Cabinet X", null, null, null, null, null, null)));

        // Admin avec nom vide -> ValidationException
        var admin = new Admin(1L, "Admin", "Test", "admin", "h", true,
                new Role(1L, Role.ADMIN, "Administrateur", Set.of()));
        SessionManager.getInstance().ouvrir(admin);
        assertThrows(ValidationException.class, () -> service.creerCabinet(
                new CabinetMedical(null, "   ", null, null, null, null, null, null)));
    }

    private static final class InMemoryCabinetRepo implements CabinetRepository {
        private long seq = 1L;
        private final List<CabinetMedical> cabinets = new ArrayList<>();
        private final Map<Long, List<Long>> medToSecs = new HashMap<>();

        @Override public List<CabinetMedical> listerTous(Connection cn) { return List.copyOf(cabinets); }
        @Override public Optional<CabinetMedical> trouverParId(Connection cn, Long id) {
            return cabinets.stream().filter(c -> id.equals(c.getId())).findFirst();
        }
        @Override public CabinetMedical inserer(Connection cn, CabinetMedical cabinet) {
            cabinet.setId(seq++);
            cabinets.add(cabinet);
            return cabinet;
        }
        @Override public void modifier(Connection cn, CabinetMedical cabinet) {}
        @Override public void affecterUtilisateurAuCabinet(Connection cn, Long utilisateurId, Long cabinetId) {}
        @Override public List<Long> listerSecretairesDuMedecin(Connection cn, Long medecinId) {
            return List.copyOf(medToSecs.getOrDefault(medecinId, List.of()));
        }
        @Override public List<Long> listerMedecinsDeLaSecretaire(Connection cn, Long secretaireId) { return List.of(); }
        @Override public void associerSecretaire(Connection cn, Long medecinId, Long secretaireId, Long creePar) {
            medToSecs.computeIfAbsent(medecinId, k -> new ArrayList<>());
            if (!medToSecs.get(medecinId).contains(secretaireId)) medToSecs.get(medecinId).add(secretaireId);
        }
        @Override public void dissocierSecretaire(Connection cn, Long medecinId, Long secretaireId) {
            medToSecs.getOrDefault(medecinId, List.of()).remove(secretaireId);
        }
    }
}
