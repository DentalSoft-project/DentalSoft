package ma.dentalsoft.service.impl;

import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.repository.api.UtilisateurRepo;
import ma.dentalsoft.service.api.AuthService;
import ma.dentalsoft.shared.AuthentificationException;
import ma.dentalsoft.shared.PasswordHasher;

public class AuthServiceImpl implements AuthService {

    private static final String MESSAGE_AUTHENTIFICATION_INVALIDE =
            "Identifiant ou mot de passe incorrect.";

    private final UtilisateurRepo repo;
    private final RolePermissionServiceImpl rolePermissionService = new RolePermissionServiceImpl();

    public AuthServiceImpl(UtilisateurRepo repo) {
        this.repo = repo;
    }

    @Override
    public Utilisateur login(String login, String motDePasse) {
        if (login == null || login.isBlank() || motDePasse == null || motDePasse.isEmpty()) {
            throw new AuthentificationException("Veuillez saisir votre identifiant et votre mot de passe.");
        }

        var utilisateur = repo.findByLogin(login.trim());

        if (utilisateur == null || !PasswordHasher.verify(
                motDePasse, utilisateur.getMotDePasseHash()) || !utilisateur.isActif()) {
            throw new AuthentificationException(MESSAGE_AUTHENTIFICATION_INVALIDE);
        }

        rolePermissionService.validerAttribution(
                utilisateur.getRole().getCode(), utilisateur.getRole().getPermissions());
        repo.updateDerniereConnexion(utilisateur.getIdUtilisateur());
        return utilisateur;
    }
}
