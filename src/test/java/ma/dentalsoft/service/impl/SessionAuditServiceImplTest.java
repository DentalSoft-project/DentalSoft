package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Admin;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Secretaire;
import ma.dentalsoft.domain.Sexe;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.repository.api.RoleRepo;
import ma.dentalsoft.repository.api.SessionAuditRepository;
import ma.dentalsoft.repository.api.UtilisateurRepo;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcSessionAuditRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.RoleRepoImpl;
import ma.dentalsoft.repository.impl.jdbc_mysql.UtilisateurRepoImpl;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.AccesRefuseException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests d'intégration MySQL des journaux append-only et des sessions persistées. */
class SessionAuditServiceImplTest {

    private Connection connection;
    private SessionAuditRepository repository;
    private SessionAuditServiceImpl service;
    private UtilisateurRepo utilisateurs;
    private SessionManager session;
    private Role adminRole;
    private Role secretaireRole;
    private Admin admin;
    private Secretaire secretaire;
    private final ArrayList<Long> sessionsCreees = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        connection = JdbcConnectionFactory.getConnection();
        RoleRepo roleRepo = new RoleRepoImpl(connection);
        adminRole = roleRepo.findByCode(Role.ADMIN);
        secretaireRole = roleRepo.findByCode(Role.SECRETAIRE);
        assertNotNull(adminRole, "Le rôle ADMIN doit être initialisé");
        assertNotNull(secretaireRole, "Le rôle SECRETAIRE doit être initialisé");
        session = SessionManager.getInstance();
        session.fermer();
        utilisateurs = new UtilisateurRepoImpl(connection, roleRepo);
        String suffixe = UUID.randomUUID().toString().replace("-", "");
        admin = (Admin) utilisateurs.create(utilisateur(
                new Admin(null, "Audit", "Admin", "audit_admin_" + suffixe,
                        "hash-non-reel", true, adminRole), "AU" + suffixe.substring(0, 6)), null);
        secretaire = (Secretaire) utilisateurs.create(utilisateur(
                new Secretaire(null, "Audit", "Secretaire", "audit_secretaire_" + suffixe,
                        "hash-non-reel", true, secretaireRole,
                        "AUDIT" + suffixe.substring(0, 10), 4.0),
                "SE" + suffixe.substring(0, 6)), null);
        repository = new JdbcSessionAuditRepository(connection);
        service = new SessionAuditServiceImpl(repository, session);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (session != null) {
            session.fermer();
        }
        if (connection != null) {
            if (repository != null && admin != null) {
                for (Long idSession : sessionsCreees) {
                    repository.fermerSessionParAdmin(idSession, admin.getIdUtilisateur());
                }
            }
            if (utilisateurs != null) {
                if (secretaire != null) {
                    utilisateurs.delete(secretaire.getIdUtilisateur(),
                            admin == null ? null : admin.getIdUtilisateur());
                }
                if (admin != null) {
                    utilisateurs.delete(admin.getIdUtilisateur());
                }
            }
            connection.close();
        }
    }

    @Test
    void enregistreConnexionDeconnexionEtHistoriqueTrie() {
        session.ouvrir(admin);
        long idSession = ouvrirSession(admin.getIdUtilisateur());

        var sessionsActives = service.sessionsActives();
        var active = sessionsActives.stream()
                .filter(s -> s.idSession() == idSession)
                .findFirst()
                .orElseThrow();
        assertTrue(active.nom().contains("Audit"));
        assertEquals(adminRole.getLibelle(), active.role());
        assertNotNull(active.debut());
        assertNotNull(active.derniereActivite());
        assertTrue(active.dureeSecondes() >= 0);

        service.deconnecter(idSession, admin.getIdUtilisateur(), false);
        var historique = service.historiqueConnexions(admin.getIdUtilisateur());
        assertTrue(historique.size() >= 2);
        assertEquals("DECONNEXION", historique.get(0).action());
        assertEquals("CONNEXION", historique.get(1).action());
        assertFalse(historique.get(0).detail().toLowerCase().contains("mot de passe"));
        assertTrue(service.journalAudit().stream()
                .anyMatch(event -> event.action().equals("CONNEXION")
                        && admin.getIdUtilisateur().equals(event.utilisateurId())));
    }

    @Test
    void seulUnAdminPeutFermerUneSessionEtLeFaitEstAudite() {
        long idSession = ouvrirSession(secretaire.getIdUtilisateur());
        session.ouvrir(secretaire);

        assertThrows(AccesRefuseException.class, () -> service.fermerSessionParAdmin(idSession));
        assertThrows(AccesRefuseException.class, () -> service.journalAudit());

        session.ouvrir(admin);
        service.fermerSessionParAdmin(idSession);
        assertFalse(service.sessionsActives().stream()
                .anyMatch(active -> active.idSession() == idSession));
        assertTrue(service.historiqueConnexions(admin.getIdUtilisateur()).stream()
                .anyMatch(event -> event.action().equals("SESSION_FERMEE_ADMIN")));
    }

    private long ouvrirSession(Long utilisateurId) {
        long idSession = service.ouvrirSession(utilisateurId);
        sessionsCreees.add(idSession);
        return idSession;
    }

    private static <T extends Utilisateur> T utilisateur(T utilisateur, String cin) {
        utilisateur.setCin(cin);
        utilisateur.setEmail("audit@example.ma");
        utilisateur.setTelephone("+212600000099");
        utilisateur.setSexe(Sexe.M);
        utilisateur.setDateNaissance(LocalDate.of(1990, 1, 1));
        utilisateur.setAdresse("Fixture d'intégration");
        return utilisateur;
    }
}
