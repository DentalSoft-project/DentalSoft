package ma.dentalsoft.service.impl;

import ma.dentalsoft.domain.Admin;
import ma.dentalsoft.domain.AuditAction;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.repository.api.RoleRepo;
import ma.dentalsoft.repository.api.UtilisateurRepo;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.AccesRefuseException;
import ma.dentalsoft.shared.RepositoryException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleManagementServiceImplTest {

    private final SessionManager session = SessionManager.getInstance();
    private final RoleRepoSimule roleRepo = new RoleRepoSimule();
    private boolean roleUtilise;
    private RoleManagementServiceImpl service;

    @BeforeEach
    void setUp() {
        session.fermer();
        roleUtilise = false;
        var utilisateurRepo = (UtilisateurRepo) Proxy.newProxyInstance(
                UtilisateurRepo.class.getClassLoader(),
                new Class<?>[]{UtilisateurRepo.class},
                (proxy, method, args) -> {
                    if ("isRoleUsed".equals(method.getName())) {
                        return roleUtilise;
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        service = new RoleManagementServiceImpl(roleRepo, utilisateurRepo, session);
        ouvrirAdmin();
    }

    @AfterEach
    void tearDown() {
        session.fermer();
    }

    @Test
    void supprimeUnRoleUtiliseEstRefuse() {
        roleUtilise = true;

        assertThrows(RepositoryException.class, () -> service.supprimerRole(3L));
        assertFalse(roleRepo.audit.contains(AuditAction.ROLE_SUPPRIME));
    }

    @Test
    void aucunDroitCliniqueNePeutEtreAttribueAAdmin() {
        assertThrows(AccesRefuseException.class, () -> service.modifierGrille(
                1L, Set.of(Permission.UTILISATEURS_CONSULTER,
                        Permission.CONSULTATIONS_CREER)));
        assertThrows(AccesRefuseException.class, () -> service.creerRole(
                Role.ADMIN, "Administrateur", Set.of(Permission.DOSSIER_CLINIQUE_CONSULTER)));
        assertFalse(roleRepo.audit.contains(AuditAction.GRILLE_ROLE_MODIFIEE));
    }

    @Test
    void accesRefusePourChaqueOperationSansPermissionDeRole() {
        session.ouvrir(utilisateurRole(Role.SECRETAIRE));

        assertThrows(AccesRefuseException.class, service::listerRoles);
        assertThrows(AccesRefuseException.class,
                () -> service.creerRole("ROLE_TEST", "Test", Set.of()));
        assertThrows(AccesRefuseException.class,
                () -> service.modifierGrille(3L, Set.of()));
        assertThrows(AccesRefuseException.class, () -> service.supprimerRole(3L));
    }

    @Test
    void lesPermissionsNeSuffisentPasSansLeRoleAdmin() {
        var permissionsAdmin = new RolePermissionServiceImpl()
                .permissionsParRole(Role.ADMIN);
        session.ouvrir(new Admin(23L, "Test", "Personnel", "personnel", "hash", true,
                new Role(4L, "PERSONNEL", "Personnel", permissionsAdmin)));

        assertThrows(AccesRefuseException.class, service::listerRoles);
        assertThrows(AccesRefuseException.class,
                () -> service.creerRole("ROLE_TEST", "Test", Set.of()));
        assertThrows(AccesRefuseException.class,
                () -> service.modifierGrille(3L, Set.of()));
        assertThrows(AccesRefuseException.class, () -> service.supprimerRole(3L));
    }

    @Test
    void chaqueChangementEstAuditeEtLesPermissionsActivesRestentCopiees() {
        Role cree = service.creerRole("  accueil ", " Équipe accueil ",
                Set.of(Permission.PATIENTS_CONSULTER));
        assertEquals("ACCUEIL", cree.getCode());
        assertTrue(roleRepo.audit.contains(AuditAction.ROLE_CREE));

        Set<Permission> permissionsConnectees = session.getPermissions();
        service.modifierGrille(3L, Set.of(Permission.RDV_CONSULTER));
        assertEquals(permissionsConnectees, session.getPermissions());
        assertTrue(roleRepo.audit.contains(AuditAction.GRILLE_ROLE_MODIFIEE));

        session.ouvrir(new Admin(22L, "Test", "Personnel", "personnel", "hash", true,
                roleRepo.findById(3L)));
        assertEquals(Set.of(Permission.RDV_CONSULTER), session.getPermissions());

        ouvrirAdmin();
        service.supprimerRole(cree.getIdRole());
        assertTrue(roleRepo.audit.contains(AuditAction.ROLE_SUPPRIME));
    }

    @Test
    void listerRenvoiePermissionsChargeesPourChaqueRole() {
        List<Role> roles = service.listerRoles();

        assertEquals(2, roles.size());
        assertTrue(roles.stream().anyMatch(role -> role.getPermissions()
                .contains(Permission.ROLES_CREER)));
    }

    private void ouvrirAdmin() {
        var permissions = new RolePermissionServiceImpl().permissionsParRole(Role.ADMIN);
        session.ouvrir(new Admin(20L, "Test", "Admin", "admin-test", "hash", true,
                new Role(1L, Role.ADMIN, "Administrateur", permissions)));
    }

    private Utilisateur utilisateurRole(String code) {
        var permissions = new RolePermissionServiceImpl().permissionsParRole(code);
        return new Admin(21L, "Test", code, code.toLowerCase(), "hash", true,
                new Role(2L, code, code, permissions));
    }

    private static final class RoleRepoSimule implements RoleRepo {
        private final Map<Long, Role> roles = new HashMap<>();
        private final List<AuditAction> audit = new ArrayList<>();
        private long prochainId = 3;

        private RoleRepoSimule() {
            roles.put(1L, new Role(1L, Role.ADMIN, "Administrateur",
                    new RolePermissionServiceImpl().permissionsParRole(Role.ADMIN)));
            roles.put(3L, new Role(3L, "PERSONNEL", "Personnel",
                    Set.of(Permission.PATIENTS_CONSULTER)));
        }

        @Override
        public Role findById(Long idRole) {
            return roles.get(idRole);
        }

        @Override
        public Role findByCode(String code) {
            return roles.values().stream()
                    .filter(role -> role.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }

        @Override
        public List<Role> findAll() {
            return List.copyOf(roles.values());
        }

        @Override
        public Role create(String code, String libelle, Set<Permission> permissions, Long auteurId) {
            var role = new Role(prochainId++, code, libelle, permissions);
            roles.put(role.getIdRole(), role);
            audit.add(AuditAction.ROLE_CREE);
            return role;
        }

        @Override
        public boolean updatePermissions(
                Long idRole, Set<Permission> permissions, Long auteurId) {
            var role = roles.get(idRole);
            if (role == null) {
                return false;
            }
            roles.put(idRole, new Role(idRole, role.getCode(), role.getLibelle(), permissions));
            audit.add(AuditAction.GRILLE_ROLE_MODIFIEE);
            return true;
        }

        @Override
        public boolean delete(Long idRole, Long auteurId) {
            if (roles.remove(idRole) == null) {
                return false;
            }
            audit.add(AuditAction.ROLE_SUPPRIME);
            return true;
        }
    }
}
