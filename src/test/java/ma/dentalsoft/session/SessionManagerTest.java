package ma.dentalsoft.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Set;
import ma.dentalsoft.domain.Admin;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.shared.AccesRefuseException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class SessionManagerTest {

    private static final Instant DEPART = Instant.parse("2026-12-01T10:00:00Z");

    @AfterEach
    void fermerSessionPartagee() {
        SessionManager.getInstance().fermer();
    }

    @Test
    void expireApresLaDureeDInactivite() {
        var horloge = new HorlogeMutable(DEPART);
        var session = new SessionManager(Duration.ofMinutes(15), horloge);
        session.ouvrir(utilisateurMedecin());

        horloge.avancer(Duration.ofMinutes(14));
        assertTrue(session.estValide());
        session.toucher();

        horloge.avancer(Duration.ofMinutes(14));
        assertTrue(session.estValide());
        horloge.avancer(Duration.ofMinutes(1));
        assertFalse(session.estValide());
        assertNull(session.getUtilisateur());
        assertNull(session.getDerniereActivite());
    }

    @Test
    void deconnexionInvalideLaSessionEtEffaceSonActivite() {
        var session = new SessionManager(Duration.ofMinutes(15), Clock.systemUTC());
        session.ouvrir(utilisateurMedecin());

        session.fermer();

        assertFalse(session.estValide());
        assertFalse(session.isConnecte());
        assertNull(session.getDerniereActivite());
    }

    @Test
    void exigerRefuseSansSessionEtSansPermission() {
        var session = new SessionManager(Duration.ofMinutes(15), Clock.systemUTC());

        assertThrows(AccesRefuseException.class,
                () -> session.exiger(Permission.GERER_CONSULTATIONS));

        session.ouvrir(utilisateurAdmin());
        assertThrows(AccesRefuseException.class,
                () -> session.exiger(Permission.GERER_CONSULTATIONS));
    }

    @Test
    @SuppressWarnings("deprecation")
    void facadeDelegueAlaSessionUnique() {
        var session = SessionManager.getInstance();
        var utilisateur = utilisateurMedecin();
        session.ouvrir(utilisateur);

        ma.dentalsoft.security.SessionManager.login(
                utilisateur.getLogin(), utilisateur.getRole().getCode());

        assertEquals(utilisateur.getLogin(),
                ma.dentalsoft.security.SessionManager.getCurrentUserLogin());
        assertTrue(ma.dentalsoft.security.SessionManager.hasAccess(Role.MEDECIN));
        assertTrue(ma.dentalsoft.security.SessionManager.hasAccess(Role.SECRETAIRE));
        assertFalse(ma.dentalsoft.security.SessionManager.hasAccess(Role.ADMIN));

        ma.dentalsoft.security.SessionManager.logout();

        assertFalse(session.estValide());
        assertNull(ma.dentalsoft.security.SessionManager.getCurrentUserLogin());
        assertFalse(ma.dentalsoft.security.SessionManager.hasAccess(Role.MEDECIN));
        assertThrows(AccesRefuseException.class,
                () -> session.exiger(Permission.GERER_CONSULTATIONS));
        assertNotNull(utilisateur);
    }

    @Test
    @SuppressWarnings("deprecation")
    void facadeNePeutPasCreerUneSessionAvecUnRoleDeclareParAppelant() {
        var session = SessionManager.getInstance();

        assertThrows(AccesRefuseException.class,
                () -> ma.dentalsoft.security.SessionManager.login("faux", Role.MEDECIN));
        assertFalse(session.estValide());
    }

    private static Utilisateur utilisateurMedecin() {
        var role = new Role(2L, Role.MEDECIN, "Médecin",
                Set.of(Permission.GERER_CONSULTATIONS));
        return new Medecin(2L, "Test", "Médecin", "medecin-test",
                "hash", true, role, "Orthodontie");
    }

    private static Utilisateur utilisateurAdmin() {
        var role = new Role(1L, Role.ADMIN, "Administrateur", Set.of());
        return new Admin(1L, "Test", "Admin", "admin-test", "hash", true, role);
    }

    private static final class HorlogeMutable extends Clock {
        private Instant instant;
        private final ZoneId zone;

        private HorlogeMutable(Instant instant) {
            this(instant, ZoneId.of("UTC"));
        }

        private HorlogeMutable(Instant instant, ZoneId zone) {
            this.instant = instant;
            this.zone = zone;
        }

        private void avancer(Duration duree) {
            instant = instant.plus(duree);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new HorlogeMutable(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
