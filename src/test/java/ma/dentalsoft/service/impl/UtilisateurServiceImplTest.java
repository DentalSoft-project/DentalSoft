package ma.dentalsoft.service.impl;

import java.util.ArrayList;
import java.util.List;
import ma.dentalsoft.domain.Admin;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Secretaire;
import ma.dentalsoft.domain.Sexe;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.repository.api.RoleRepo;
import ma.dentalsoft.repository.api.UtilisateurRepo;
import ma.dentalsoft.service.dto.UtilisateurDonnees;
import ma.dentalsoft.service.dto.ProfilDonnees;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.AccesRefuseException;
import ma.dentalsoft.shared.AuthentificationException;
import ma.dentalsoft.shared.PasswordHasher;
import ma.dentalsoft.shared.RepositoryException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UtilisateurServiceImplTest {
    private final SessionManager session = SessionManager.getInstance();
    private final RoleRepoSimule roles = new RoleRepoSimule();
    private final UtilisateurRepoSimule utilisateurs = new UtilisateurRepoSimule();
    private UtilisateurServiceImpl service;

    @BeforeEach
    void setUp() {
        session.fermer();
        service = new UtilisateurServiceImpl(utilisateurs, roles, session);
        ouvrirAdmin();
    }

    @AfterEach
    void tearDown() {
        session.fermer();
    }

    @Test
    void creeLesTroisSousTypesAvecUnHashBcrypt() {
        var admin = service.creer(donnees(1L, "admin2", "CIN100", "motdepasse"));
        var medecin = service.creer(donnees(2L, "medecin", "CIN101", "motdepasse"));
        var secretaire = service.creer(donnees(3L, "secretaire", "CIN102", "motdepasse"));

        assertInstanceOf(Admin.class, admin);
        assertInstanceOf(Medecin.class, medecin);
        assertInstanceOf(Secretaire.class, secretaire);
        assertTrue(PasswordHasher.verify("motdepasse", admin.getMotDePasseHash()));
        assertNotEquals("motdepasse", medecin.getMotDePasseHash());
        assertEquals("CIN102", secretaire.getCin());
    }

    @Test
    void refuseLesDoublonsLoginEtCin() {
        utilisateurs.create(new Admin(20L, "Nom", "Prénom", "existant", "hash",
                true, roles.findById(1L)), 1L);
        var loginDuplique = donnees(1L, "existant", "CIN100", "motdepasse");
        var cinDuplique = donnees(1L, "nouveau", "CIN100", "motdepasse");
        assertThrows(RepositoryException.class, () -> service.creer(loginDuplique));
        utilisateurs.create(new Admin(21L, "Nom", "Prénom", "autre", "hash",
                true, roles.findById(1L)), 1L);
        utilisateurs.utilisateurs.get(1).setCin("CIN100");
        assertThrows(RepositoryException.class, () -> service.creer(cinDuplique));
    }

    @Test
    void modifieActiveDesactiveEtReinitialiseLeMotDePasse() {
        var cree = service.creer(donnees(2L, "compte", "CIN200", "motdepasse"));
        var ancienHash = cree.getMotDePasseHash();
        assertTrue(service.reinitialiserMotDePasse(cree.getIdUtilisateur(), "nouveau-secret"));
        assertNotEquals(ancienHash, utilisateurs.findById(cree.getIdUtilisateur()).getMotDePasseHash());
        assertTrue(PasswordHasher.verify("nouveau-secret",
                utilisateurs.findById(cree.getIdUtilisateur()).getMotDePasseHash()));
        assertTrue(service.changerActif(cree.getIdUtilisateur(), false));
        assertFalse(utilisateurs.findById(cree.getIdUtilisateur()).isActif());
    }

    @Test
    void operationRefuseeSansLaPermissionRequise() {
        var role = roles.findById(3L);
        session.ouvrir(new Admin(2L, "Nom", "Secrétaire", "secretariat",
                "hash", true, role));
        assertThrows(AccesRefuseException.class, () -> service.rechercher(null, ""));
        assertThrows(AccesRefuseException.class,
                () -> service.creer(donnees(1L, "nouveau", "CIN300", "motdepasse")));
    }

    @Test
    void modifieSonProfilSansChangerLoginRoleOuPermissions() {
        var admin = new Admin(1L, "Admin", "DentalSoft", "admin",
                PasswordHasher.hash("ancien-secret"), true, roles.findById(1L));
        admin.setEmail("avant@example.test");
        admin.setTelephone("0600000000");
        admin.setAdresse("Ancienne adresse");
        utilisateurs.utilisateurs.add(admin);
        session.ouvrir(admin);
        var permissionsInitiales = session.getPermissions();

        var resultat = service.modifierMonProfil(new ProfilDonnees(
                "Nouveau nom", "Nouveau prénom", "nouveau@example.test",
                "0611111111", "Nouvelle adresse"));

        assertEquals("admin", resultat.getLogin());
        assertEquals(Role.ADMIN, resultat.getRole().getCode());
        assertEquals("Nouveau nom", session.getUtilisateur().getNom());
        assertEquals("nouveau@example.test", session.getUtilisateur().getEmail());
        assertEquals(permissionsInitiales, session.getPermissions());
    }

    @Test
    void changementDeMotDePasseRefuseAncienInvalideAvecErreurGenerique() {
        var admin = new Admin(1L, "Admin", "DentalSoft", "admin",
                PasswordHasher.hash("ancien-secret"), true, roles.findById(1L));
        utilisateurs.utilisateurs.add(admin);
        session.ouvrir(admin);

        var erreur = assertThrows(AuthentificationException.class,
                () -> service.enregistrerMonProfil(
                        new ProfilDonnees("Admin", "DentalSoft", null, null, null),
                        "faux-secret", "nouveau-secret"));

        assertEquals("Impossible de modifier le mot de passe.", erreur.getMessage());
        assertTrue(PasswordHasher.verify("ancien-secret",
                utilisateurs.findById(1L).getMotDePasseHash()));
    }

    @Test
    void changementDeMotDePasseValideMetAJourLaSessionEtLaBase() {
        var admin = new Admin(1L, "Admin", "DentalSoft", "admin",
                PasswordHasher.hash("ancien-secret"), true, roles.findById(1L));
        utilisateurs.utilisateurs.add(admin);
        session.ouvrir(admin);

        service.enregistrerMonProfil(new ProfilDonnees(
                        "Admin", "DentalSoft", null, null, null),
                "ancien-secret", "nouveau-secret");

        assertTrue(PasswordHasher.verify("nouveau-secret",
                utilisateurs.findById(1L).getMotDePasseHash()));
        assertTrue(PasswordHasher.verify("nouveau-secret",
                session.getUtilisateur().getMotDePasseHash()));
    }

    private UtilisateurDonnees donnees(
            Long role, String login, String cin, String motDePasse) {
        String specialite = role.equals(2L) ? "Orthodontie" : null;
        String cnss = role.equals(3L) ? "CNSS-100" : null;
        Double commission = role.equals(3L) ? 5.0 : null;
        return new UtilisateurDonnees("Nom", "Prénom", cin, Sexe.F, null,
                "0612345678", login + "@example.test", login, motDePasse,
                role, "Adresse", specialite, cnss, commission);
    }

    private void ouvrirAdmin() {
        session.ouvrir(new Admin(1L, "Admin", "DentalSoft", "admin", "hash", true,
                roles.findById(1L)));
    }

    private static final class RoleRepoSimule implements RoleRepo {
        private final List<Role> roles = List.of(
                new Role(1L, Role.ADMIN, "Administrateur",
                        new RolePermissionServiceImpl().permissionsParRole(Role.ADMIN)),
                new Role(2L, Role.MEDECIN, "Médecin",
                        new RolePermissionServiceImpl().permissionsParRole(Role.MEDECIN)),
                new Role(3L, Role.SECRETAIRE, "Secrétaire",
                        new RolePermissionServiceImpl().permissionsParRole(Role.SECRETAIRE)));

        @Override public Role findById(Long id) {
            return roles.stream().filter(role -> role.getIdRole().equals(id)).findFirst().orElse(null);
        }
        @Override public Role findByCode(String code) {
            return roles.stream().filter(role -> role.getCode().equals(code)).findFirst().orElse(null);
        }
        @Override public List<Role> findAll() { return roles; }
        @Override public Role create(String code, String libelle, java.util.Set<Permission> permissions,
                                     Long auteurId) {
            throw new UnsupportedOperationException();
        }
        @Override public boolean updatePermissions(
                Long idRole, java.util.Set<Permission> permissions, Long auteurId) {
            throw new UnsupportedOperationException();
        }
        @Override public boolean delete(Long idRole, Long auteurId) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class UtilisateurRepoSimule implements UtilisateurRepo {
        private final List<Utilisateur> utilisateurs = new ArrayList<>();
        private long prochainId = 10;

        @Override public Utilisateur findByLogin(String login) {
            return utilisateurs.stream().filter(u -> u.getLogin().equals(login)).findFirst().orElse(null);
        }
        @Override public Utilisateur findById(Long id) {
            return utilisateurs.stream().filter(u -> u.getIdUtilisateur().equals(id))
                    .findFirst().orElse(null);
        }
        @Override public List<Utilisateur> findAll() { return List.copyOf(utilisateurs); }
        @Override public void updateDerniereConnexion(Long id) { }
        @Override public Utilisateur create(Utilisateur utilisateur, Long creePar) {
            Utilisateur saved = copier(utilisateur, prochainId++, utilisateur.getMotDePasseHash(),
                    utilisateur.isActif());
            utilisateurs.add(saved);
            return saved;
        }
        @Override public boolean update(Utilisateur utilisateur, Long modifiePar) {
            int index = index(utilisateur.getIdUtilisateur());
            if (index < 0) return false;
            utilisateurs.set(index, utilisateur);
            return true;
        }
        @Override public boolean setActive(Long id, boolean actif, Long modifiePar) {
            int index = index(id);
            if (index < 0) return false;
            Utilisateur ancien = utilisateurs.get(index);
            utilisateurs.set(index, copier(ancien, id, ancien.getMotDePasseHash(), actif));
            return true;
        }
        @Override public boolean delete(Long id) {
            return utilisateurs.removeIf(u -> u.getIdUtilisateur().equals(id));
        }
        @Override public List<Utilisateur> search(String codeRole, String texte) {
            return utilisateurs.stream().filter(u -> codeRole == null
                            || u.getRole().getCode().equals(codeRole))
                    .filter(u -> texte == null || texte.isBlank()
                            || u.getLogin().contains(texte)
                            || u.getEmail().contains(texte)
                            || u.getNom().contains(texte))
                    .toList();
        }
        @Override public boolean existsLogin(String login) { return findByLogin(login) != null; }
        @Override public boolean existsCin(String cin) {
            return utilisateurs.stream().anyMatch(u -> cin.equals(u.getCin()));
        }
        @Override public long countActiveAdmins() {
            return utilisateurs.stream().filter(Utilisateur::isActif)
                    .filter(u -> Role.ADMIN.equals(u.getRole().getCode())).count();
        }
        @Override public boolean isReferenced(Long id) { return false; }
        @Override public boolean isRoleUsed(Long idRole) {
            return utilisateurs.stream().anyMatch(u -> u.getRole().getIdRole().equals(idRole));
        }
        private int index(Long id) {
            for (int i = 0; i < utilisateurs.size(); i++) {
                if (utilisateurs.get(i).getIdUtilisateur().equals(id)) return i;
            }
            return -1;
        }
        private Utilisateur copier(Utilisateur source, Long id, String hash, boolean actif) {
            Utilisateur copie;
            if (source instanceof Medecin medecin) {
                copie = new Medecin(id, source.getNom(), source.getPrenom(), source.getLogin(),
                        hash, actif, source.getRole(), medecin.getSpecialite());
            } else if (source instanceof Secretaire secretaire) {
                copie = new Secretaire(id, source.getNom(), source.getPrenom(), source.getLogin(),
                        hash, actif, source.getRole(), secretaire.getNumCnss(),
                        secretaire.getCommission());
            } else {
                copie = new Admin(id, source.getNom(), source.getPrenom(), source.getLogin(),
                        hash, actif, source.getRole());
            }
            copie.setCin(source.getCin());
            copie.setSexe(source.getSexe());
            copie.setDateNaissance(source.getDateNaissance());
            copie.setTelephone(source.getTelephone());
            copie.setEmail(source.getEmail());
            copie.setAdresse(source.getAdresse());
            return copie;
        }
    }
}
