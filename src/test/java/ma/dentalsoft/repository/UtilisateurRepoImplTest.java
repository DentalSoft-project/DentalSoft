package ma.dentalsoft.repository;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Admin;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Secretaire;
import ma.dentalsoft.domain.Sexe;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.repository.api.RoleRepo;
import ma.dentalsoft.repository.api.UtilisateurRepo;
import ma.dentalsoft.repository.impl.jdbc_mysql.RoleRepoImpl;
import ma.dentalsoft.repository.impl.jdbc_mysql.UtilisateurRepoImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests d'intégration nécessitant une base MySQL DentalSoft initialisée avec le seed. */
class UtilisateurRepoImplTest {
    private static final String PREFIX_LOGIN = "m1repo-";
    private static final String PREFIX_CIN = "M1T";

    private Connection connection;
    private UtilisateurRepo repository;
    private Role adminRole;
    private Role medecinRole;
    private Role secretaireRole;

    @BeforeEach
    void setUp() throws Exception {
        connection = JdbcConnectionFactory.getConnection();
        RoleRepo roleRepo = new RoleRepoImpl(connection);
        adminRole = roleRepo.findByCode(Role.ADMIN);
        medecinRole = roleRepo.findByCode(Role.MEDECIN);
        secretaireRole = roleRepo.findByCode(Role.SECRETAIRE);
        assertNotNull(adminRole, "Le rôle ADMIN doit être initialisé");
        assertNotNull(medecinRole, "Le rôle MEDECIN doit être initialisé");
        assertNotNull(secretaireRole, "Le rôle SECRETAIRE doit être initialisé");
        repository = new UtilisateurRepoImpl(connection, roleRepo);
        nettoyer();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (connection != null) {
            nettoyer();
            connection.close();
        }
    }

    @Test
    void creeChaqueTypeUtilisateurAvecProfilEtAudit() {
        Utilisateur admin = repository.create(utilisateur(
                new Admin(null, "Repo", "Admin", PREFIX_LOGIN + "admin", "hash", true, adminRole),
                "M1TADM01"), 1L);
        Utilisateur medecin = repository.create(utilisateur(
                new Medecin(null, "Repo", "Medecin", PREFIX_LOGIN + "medecin", "hash",
                        true, medecinRole, "Orthodontie"), "M1TMED01"), 1L);
        Utilisateur secretaire = repository.create(utilisateur(
                new Secretaire(null, "Repo", "Secretaire", PREFIX_LOGIN + "secretaire", "hash",
                        true,                         secretaireRole, "M1CNSS0001", 5.0), "M1TSEC01"), 1L);

        assertNotNull(admin.getIdUtilisateur());
        assertEquals(1L, admin.getCreePar());
        assertNotNull(admin.getDateCreation());
        assertEquals("repo@example.ma", admin.getEmail());
        assertEquals("M1TADM01", admin.getCin());
        assertEquals("+212600000000", admin.getTelephone());
        assertEquals(Sexe.M, admin.getSexe());
        assertEquals(LocalDate.of(1990, 5, 12), admin.getDateNaissance());
        assertEquals("Adresse de test", admin.getAdresse());
        assertEquals("M1TMED01", medecin.getCin());
        assertEquals("Orthodontie", ((Medecin) medecin).getSpecialite());
        assertEquals("M1CNSS0001", ((Secretaire) secretaire).getNumCnss());
        assertEquals(5.0, ((Secretaire) secretaire).getCommission());
        assertEquals(1L, secretaire.getCreePar());
        assertTrue(repository.existsLogin(PREFIX_LOGIN + "admin"));
        assertTrue(repository.existsCin("M1TADM01"));
        assertTrue(repository.isRoleUsed(adminRole.getIdRole()));
    }

    @Test
    void refuseLoginEtCinEnDouble() {
        repository.create(utilisateur(new Admin(null, "Premier", "Compte",
                PREFIX_LOGIN + "duplicate", "hash", true, adminRole), "M1TDUP01"), null);
        assertThrows(RuntimeException.class, () -> repository.create(
                utilisateur(new Admin(null, "Second", "Compte", PREFIX_LOGIN + "duplicate",
                        "hash", true, adminRole), "M1TAUT01"), null));
        assertThrows(RuntimeException.class, () -> repository.create(
                utilisateur(new Admin(null, "Second", "Compte", PREFIX_LOGIN + "autre",
                        "hash", true, adminRole), "M1TDUP01"), null));
    }

    @Test
    void annuleCreationSiLeProfilVioleUneContrainte() throws Exception {
        assertThrows(RuntimeException.class, () -> repository.create(utilisateur(
                new Secretaire(null, "Rollback", "Compte", PREFIX_LOGIN + "rollback", "hash",
                        true, secretaireRole, "M1CNSS0002", 101.0), "M1TROL01"), null));

        assertEquals(0, compter("SELECT COUNT(*) FROM utilisateurs WHERE login = ?",
                PREFIX_LOGIN + "rollback"));
    }

    @Test
    void rechercheFiltreParRoleEtTexte() {
        repository.create(utilisateur(new Admin(null, "Filtrable", "Admin",
                PREFIX_LOGIN + "filtre_admin", "hash", true, adminRole), "M1TFIL01"), null);
        repository.create(utilisateur(new Secretaire(null, "Autre", "Personne",
                PREFIX_LOGIN + "filtre_secretaire", "hash", true, secretaireRole,
                "M1CNSS0003", 5.0), "M1TAUT01"), null);

        List<Utilisateur> resultats = repository.search(Role.ADMIN, "Filtrable");
        assertEquals(1, resultats.size());
        assertEquals(PREFIX_LOGIN + "filtre_admin", resultats.get(0).getLogin());
        assertTrue(repository.search(Role.SECRETAIRE, "Filtrable").isEmpty());
    }

    @Test
    void compteLesAdministrateursActifs() {
        long avant = repository.countActiveAdmins();
        Utilisateur admin = repository.create(utilisateur(new Admin(null, "Compteur", "Admin",
                PREFIX_LOGIN + "compteur", "hash", true, adminRole), "M1TCNT01"), null);

        assertEquals(avant + 1, repository.countActiveAdmins());
        assertTrue(repository.setActive(admin.getIdUtilisateur(), false, null));
        assertEquals(avant, repository.countActiveAdmins());
        assertFalse(repository.findById(admin.getIdUtilisateur()).isActif());
    }

    @Test
    void journaliseLesModificationsSensiblesSansEcrireDeSecret() throws Exception {
        Utilisateur acteur = repository.create(utilisateur(new Admin(null, "Audit", "Acteur",
                PREFIX_LOGIN + "audit-acteur", "hash-acteur", true, adminRole), "M1TACT01"), null);
        Secretaire cible = (Secretaire) repository.create(utilisateur(
                new Secretaire(null, "Audit", "Cible", PREFIX_LOGIN + "audit-cible",
                        "hash-initial", true, secretaireRole, "M1CNSS0004", 5.0),
                "M1TCIB01"), acteur.getIdUtilisateur());

        assertTrue(repository.update(utilisateur(new Secretaire(
                cible.getIdUtilisateur(), cible.getNom(), cible.getPrenom(), cible.getLogin(),
                "secret-hash-change", true, secretaireRole, "M1CNSS0004", 5.0),
                "M1TCIB01"), acteur.getIdUtilisateur()));
        assertTrue(repository.update(utilisateur(new Admin(
                cible.getIdUtilisateur(), cible.getNom(), cible.getPrenom(), cible.getLogin(),
                "second-secret-hash", true, adminRole), "M1TCIB01"),
                acteur.getIdUtilisateur()));
        assertTrue(repository.setActive(cible.getIdUtilisateur(), false, acteur.getIdUtilisateur()));
        assertTrue(repository.delete(cible.getIdUtilisateur(), acteur.getIdUtilisateur()));

        try (var statement = connection.prepareStatement("""
                SELECT action, detail FROM journal_audit
                WHERE utilisateur_id = ? AND action IN
                    ('UTILISATEUR_CREE', 'UTILISATEUR_MODIFIE',
                     'MOT_DE_PASSE_REINITIALISE', 'ROLE_MODIFIE',
                     'UTILISATEUR_DESACTIVE', 'UTILISATEUR_SUPPRIME')
                ORDER BY id_audit
                """)) {
            statement.setLong(1, acteur.getIdUtilisateur());
            try (var rows = statement.executeQuery()) {
                var actions = new java.util.ArrayList<String>();
                while (rows.next()) {
                    actions.add(rows.getString("action"));
                    assertFalse(rows.getString("detail").contains("secret-hash"));
                    assertFalse(rows.getString("detail").contains("second-secret-hash"));
                }
                assertTrue(actions.contains("UTILISATEUR_CREE"));
                assertTrue(actions.contains("UTILISATEUR_MODIFIE"));
                assertTrue(actions.contains("MOT_DE_PASSE_REINITIALISE"));
                assertTrue(actions.contains("ROLE_MODIFIE"));
                assertTrue(actions.contains("UTILISATEUR_DESACTIVE"));
                assertTrue(actions.contains("UTILISATEUR_SUPPRIME"));
            }
        }
    }

    private static <T extends Utilisateur> T utilisateur(T utilisateur, String cin) {
        utilisateur.setCin(cin);
        utilisateur.setEmail("repo@example.ma");
        utilisateur.setTelephone("+212600000000");
        utilisateur.setSexe(Sexe.M);
        utilisateur.setDateNaissance(LocalDate.of(1990, 5, 12));
        utilisateur.setAdresse("Adresse de test");
        return utilisateur;
    }

    private int compter(String sql, String parametre) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, parametre);
            try (var result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private void nettoyer() throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(
                "DELETE FROM utilisateurs WHERE login LIKE ? OR cin LIKE ?")) {
            statement.setString(1, PREFIX_LOGIN + "%");
            statement.setString(2, PREFIX_CIN + "%");
            statement.executeUpdate();
        }
    }
}
