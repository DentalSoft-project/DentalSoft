package ma.dentalsoft.repository.api;

import java.util.List;
import ma.dentalsoft.domain.Utilisateur;

public interface UtilisateurRepo {
    Utilisateur findByLogin(String login);
    Utilisateur findById(Long idUtilisateur);
    List<Utilisateur> findAll();
    void updateDerniereConnexion(Long idUtilisateur);
    Utilisateur create(Utilisateur utilisateur, Long creePar);
    boolean update(Utilisateur utilisateur, Long modifiePar);
    boolean setActive(Long idUtilisateur, boolean actif, Long modifiePar);
    boolean delete(Long idUtilisateur);
    default boolean delete(Long idUtilisateur, Long supprimePar) {
        return delete(idUtilisateur);
    }
    List<Utilisateur> search(String codeRole, String texte);
    boolean existsLogin(String login);
    boolean existsCin(String cin);
    long countActiveAdmins();
    boolean isReferenced(Long idUtilisateur);
    boolean isRoleUsed(Long idRole);
}
