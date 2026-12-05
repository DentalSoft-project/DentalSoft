package ma.dentalsoft.service.impl;

import java.security.SecureRandom;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.Base64;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Admin;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Sexe;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.repository.api.RoleRepo;
import ma.dentalsoft.repository.api.UtilisateurRepo;
import ma.dentalsoft.repository.impl.jdbc_mysql.RoleRepoImpl;
import ma.dentalsoft.repository.impl.jdbc_mysql.UtilisateurRepoImpl;
import ma.dentalsoft.service.InMemoryActeCatalogueRepository;
import ma.dentalsoft.service.InMemoryConsultationModuleRepository;
import ma.dentalsoft.service.dto.UtilisateurDonnees;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.AccesRefuseException;
import ma.dentalsoft.shared.PasswordHasher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Parcours d'intégration M1 sur la base MySQL configurée pour les tests. */
class Scenario1M1IntegrationTest {
    private final SessionManager session = SessionManager.getInstance();
    private Connection connection;
    private RoleRepo roles;
    private UtilisateurRepo utilisateurs;
    private UtilisateurServiceImpl utilisateurService;
    private RoleManagementServiceImpl roleService;
    private AuthServiceImpl authService;
    private ConsultationServiceImpl consultationService;
    private Role adminRole;
    private Role medecinRole;
    private Role secretaireRole;
    private String prefixe;
    private String motDePasseAdmin;
    private String motDePasseMedecin;
    private String motDePasseSecretaire;
    private Utilisateur admin;
    private Utilisateur medecin;
    private Utilisateur secretaire;
    private final Map<String, Set<Permission>> permissionsInitiales =
            new java.util.HashMap<>();

    @BeforeEach
    void setUp() throws Exception {
        session.fermer();
        connection = JdbcConnectionFactory.getConnection();
        roles = new RoleRepoImpl(connection);
        adminRole = roles.findByCode(Role.ADMIN);
        medecinRole = roles.findByCode(Role.MEDECIN);
        secretaireRole = roles.findByCode(Role.SECRETAIRE);
        assertNotNull(adminRole, "Le rôle ADMIN doit être initialisé");
        assertNotNull(medecinRole, "Le rôle MEDECIN doit être initialisé");
        assertNotNull(secretaireRole, "Le rôle SECRETAIRE doit être initialisé");
        preparerPermissionsTest();
        adminRole = roles.findByCode(Role.ADMIN);
        medecinRole = roles.findByCode(Role.MEDECIN);
        secretaireRole = roles.findByCode(Role.SECRETAIRE);

        utilisateurs = new UtilisateurRepoImpl(connection, roles);
        utilisateurService = new UtilisateurServiceImpl(utilisateurs, roles, session);
        roleService = new RoleManagementServiceImpl(roles, utilisateurs, session);
        authService = new AuthServiceImpl(utilisateurs);
        consultationService = new ConsultationServiceImpl(
                new InMemoryConsultationModuleRepository(),
                new InMemoryActeCatalogueRepository());
        prefixe = "m1sc-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        motDePasseAdmin = secretAleatoire();
        motDePasseMedecin = secretAleatoire();
        motDePasseSecretaire = secretAleatoire();

        admin = utilisateurs.create(utilisateurAdmin(), null);
        session.ouvrir(authService.login(admin.getLogin(), motDePasseAdmin));
        medecin = utilisateurService.creer(donnees(
                Role.MEDECIN, motDePasseMedecin, prefixe + "-med"));
        secretaire = utilisateurService.creer(donnees(
                Role.SECRETAIRE, motDePasseSecretaire, prefixe + "-sec"));
    }

    @AfterEach
    void tearDown() throws Exception {
        session.fermer();
        try {
            if (utilisateurs != null) {
                if (secretaire != null) {
                    utilisateurs.delete(secretaire.getIdUtilisateur());
                }
                if (medecin != null) {
                    utilisateurs.delete(medecin.getIdUtilisateur());
                }
                if (admin != null) {
                    utilisateurs.delete(admin.getIdUtilisateur());
                }
            }
            if (roles != null) {
                for (Role role : roles.findAll()) {
                    Set<Permission> anciennes = permissionsInitiales.get(role.getCode());
                    if (anciennes != null) {
                        roles.updatePermissions(role.getIdRole(), anciennes, null);
                    }
                }
            }
        } finally {
            if (connection != null) {
                connection.close();
            }
        }
    }

    @Test
    void scenario1AdminCreeLesComptesEtLesRolesRestentCloisonnesApresConnexion() {
        assertEquals(Role.ADMIN, session.getUtilisateur().getRole().getCode());
        assertDoesNotThrow(() -> utilisateurService.rechercher(null, prefixe));
        assertDoesNotThrow(() -> roleService.listerRoles());
        assertThrows(AccesRefuseException.class,
                () -> session.exiger(Permission.CONSULTATIONS_CREER));

        session.fermer();
        session.ouvrir(authService.login(medecin.getLogin(), motDePasseMedecin));
        assertEquals(Role.MEDECIN, session.getUtilisateur().getRole().getCode());
        assertTrue(session.peut(Permission.PATIENTS_CONSULTER));
        assertTrue(session.peut(Permission.CONSULTATIONS_CREER));
        assertFalse(session.peut(Permission.ROLES_CONSULTER));
        assertThrows(AccesRefuseException.class, () -> roleService.listerRoles());
        var consultation = assertDoesNotThrow(() ->
                consultationService.demarrerConsultation(1L, medecin.getIdUtilisateur(), null));
        assertDoesNotThrow(() -> consultationService.calculerTotalConsultation(consultation.getId()));

        session.fermer();
        session.ouvrir(authService.login(secretaire.getLogin(), motDePasseSecretaire));
        assertEquals(Role.SECRETAIRE, session.getUtilisateur().getRole().getCode());
        assertTrue(session.peut(Permission.PATIENTS_MODIFIER));
        assertTrue(session.peut(Permission.CAISSE_CONSULTER));
        assertFalse(session.peut(Permission.DOSSIER_CLINIQUE_MODIFIER));
        assertFalse(session.peut(Permission.CONSULTATIONS_CREER));
        assertThrows(AccesRefuseException.class,
                () -> session.exiger(Permission.DOSSIER_CLINIQUE_MODIFIER));
        assertThrows(AccesRefuseException.class,
                () -> session.exiger(Permission.CONSULTATIONS_CREER));
        assertThrows(AccesRefuseException.class,
                () -> consultationService.demarrerConsultation(
                        1L, medecin.getIdUtilisateur(), null));
        assertThrows(AccesRefuseException.class,
                () -> consultationService.calculerTotalConsultation(1L));
        assertThrows(AccesRefuseException.class, () -> utilisateurService.rechercher(null, prefixe));
        assertThrows(AccesRefuseException.class, () -> roleService.listerRoles());

        session.fermer();
        assertFalse(session.estValide());
        assertThrows(AccesRefuseException.class,
                () -> session.exiger(Permission.PATIENTS_CONSULTER));
        assertThrows(AccesRefuseException.class, () -> roleService.listerRoles());
        assertThrows(AccesRefuseException.class,
                () -> consultationService.demarrerConsultation(
                        1L, medecin.getIdUtilisateur(), null));
        assertThrows(AccesRefuseException.class,
                () -> consultationService.calculerTotalConsultation(1L));
    }

    private Utilisateur utilisateurAdmin() {
        Admin resultat = new Admin(null, "Scénario", "Admin", prefixe + "-admin",
                PasswordHasher.hash(motDePasseAdmin), true, adminRole);
        appliquerIdentite(resultat, "adm");
        return resultat;
    }

    private UtilisateurDonnees donnees(String role, String motDePasse, String loginSuffixe) {
        String cin = "SC" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String email = loginSuffixe.replace("-", ".") + "@example.test";
        boolean estMedecin = Role.MEDECIN.equals(role);
        boolean estSecretaire = Role.SECRETAIRE.equals(role);
        return new UtilisateurDonnees(
                estMedecin ? "Scénario Médecin" : "Scénario Secrétaire",
                "Test", cin, Sexe.F, LocalDate.of(1990, 1, 1), "+212600000001",
                email, loginSuffixe, motDePasse,
                estMedecin ? medecinRole.getIdRole() : secretaireRole.getIdRole(),
                "Adresse de test",
                estMedecin ? "Orthodontie" : null,
                estSecretaire ? "SC" + UUID.randomUUID().toString()
                        .replace("-", "").substring(0, 12) : null,
                estSecretaire ? 5.0 : null);
    }

    private void appliquerIdentite(Utilisateur utilisateur, String suffixe) {
        utilisateur.setCin("SC" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        utilisateur.setEmail(prefixe + "." + suffixe + "@example.test");
        utilisateur.setTelephone("+212600000002");
        utilisateur.setSexe(Sexe.M);
        utilisateur.setDateNaissance(LocalDate.of(1980, 1, 1));
        utilisateur.setAdresse("Adresse de test");
    }

    private static String secretAleatoire() {
        byte[] valeur = new byte[24];
        new SecureRandom().nextBytes(valeur);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(valeur);
    }

    private void preparerPermissionsTest() {
        RolePermissionServiceImpl matrice = new RolePermissionServiceImpl();
        for (Role role : new Role[]{adminRole, medecinRole, secretaireRole}) {
            var copie = EnumSet.noneOf(Permission.class);
            copie.addAll(role.getPermissions());
            permissionsInitiales.put(role.getCode(), Set.copyOf(copie));
            roles.updatePermissions(role.getIdRole(),
                    matrice.permissionsParRole(role.getCode()), null);
        }
    }
}
