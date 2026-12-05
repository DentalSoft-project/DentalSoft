package ma.dentalsoft.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import ma.dentalsoft.domain.Admin;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.repository.api.UtilisateurRepo;
import ma.dentalsoft.shared.AuthentificationException;
import ma.dentalsoft.shared.PasswordHasher;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class AuthServiceImplTest {

    private static final String LOGIN = "admin-test";
    private static final String MOT_DE_PASSE = "M1-auth-test";
    private static final String MESSAGE_INVALIDE = "Identifiant ou mot de passe incorrect.";
    private static String hash;

    @BeforeAll
    static void creerHash() {
        hash = PasswordHasher.hash(MOT_DE_PASSE);
    }

    @Test
    void loginReussiMetAJourLaDerniereConnexion() {
        var repo = new UtilisateurRepoSimule(utilisateur(true));
        var service = new AuthServiceImpl(repo);

        var resultat = service.login(LOGIN, MOT_DE_PASSE);

        assertEquals(LOGIN, resultat.getLogin());
        assertEquals(resultat.getIdUtilisateur(), repo.idDerniereConnexion);
        assertNotNull(repo.derniereConnexion);
    }

    @Test
    void mauvaisMotDePasseRenvoieLeMessageGeneriqueEtNeMetPasAJourLaDate() {
        var repo = new UtilisateurRepoSimule(utilisateur(true));
        var exception = assertThrows(AuthentificationException.class,
                () -> new AuthServiceImpl(repo).login(LOGIN, "incorrect"));

        assertEquals(MESSAGE_INVALIDE, exception.getMessage());
        assertEquals(0, repo.nombreMisesAJour);
    }

    @Test
    void loginInconnuRenvoieLeMemeMessageGenerique() {
        var repo = new UtilisateurRepoSimule(null);
        var exception = assertThrows(AuthentificationException.class,
                () -> new AuthServiceImpl(repo).login("inconnu", MOT_DE_PASSE));

        assertEquals(MESSAGE_INVALIDE, exception.getMessage());
        assertEquals(0, repo.nombreMisesAJour);
    }

    @Test
    void compteInactifRenvoieLeMemeMessageGenerique() {
        var repo = new UtilisateurRepoSimule(utilisateur(false));
        var exception = assertThrows(AuthentificationException.class,
                () -> new AuthServiceImpl(repo).login(LOGIN, MOT_DE_PASSE));

        assertEquals(MESSAGE_INVALIDE, exception.getMessage());
        assertEquals(0, repo.nombreMisesAJour);
    }

    @Test
    void champsVidesSontRefuses() {
        var repo = new UtilisateurRepoSimule(utilisateur(true));
        var service = new AuthServiceImpl(repo);

        assertThrows(AuthentificationException.class, () -> service.login("", MOT_DE_PASSE));
        assertThrows(AuthentificationException.class, () -> service.login(LOGIN, ""));
        assertThrows(AuthentificationException.class, () -> service.login("  ", MOT_DE_PASSE));
        assertEquals(0, repo.nombreMisesAJour);
    }

    private static Utilisateur utilisateur(boolean actif) {
        var role = new Role(1L, Role.ADMIN, "Administrateur", Set.of());
        return new Admin(42L, "Test", "Admin", LOGIN, hash, actif, role);
    }

    private static final class UtilisateurRepoSimule implements UtilisateurRepo {
        private final Utilisateur utilisateur;
        private int nombreMisesAJour;
        private Long idDerniereConnexion;
        private LocalDateTime derniereConnexion;

        private UtilisateurRepoSimule(Utilisateur utilisateur) {
            this.utilisateur = utilisateur;
        }

        @Override
        public Utilisateur findByLogin(String login) {
            return utilisateur != null && utilisateur.getLogin().equals(login)
                    ? utilisateur : null;
        }

        @Override
        public Utilisateur findById(Long idUtilisateur) {
            return utilisateur != null && utilisateur.getIdUtilisateur().equals(idUtilisateur)
                    ? utilisateur : null;
        }

        @Override
        public List<Utilisateur> findAll() {
            return utilisateur == null ? List.of() : List.of(utilisateur);
        }

        @Override
        public void updateDerniereConnexion(Long idUtilisateur) {
            nombreMisesAJour++;
            idDerniereConnexion = idUtilisateur;
            derniereConnexion = LocalDateTime.now();
        }

        @Override
        public Utilisateur create(Utilisateur utilisateur, Long creePar) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean update(Utilisateur utilisateur, Long modifiePar) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean setActive(Long idUtilisateur, boolean actif, Long modifiePar) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean delete(Long idUtilisateur) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Utilisateur> search(String codeRole, String texte) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean existsLogin(String login) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean existsCin(String cin) {
            throw new UnsupportedOperationException();
        }

        @Override
        public long countActiveAdmins() {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean isReferenced(Long idUtilisateur) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean isRoleUsed(Long idRole) {
            throw new UnsupportedOperationException();
        }
    }
}
