package ma.dentalsoft.security;

import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.shared.AccesRefuseException;

/**
 * Compatibilité historique : toute opération est déléguée à la session applicative unique.
 * L'ancienne méthode login ne peut pas créer une session à partir d'un rôle non authentifié.
 */
@Deprecated
public class SessionManager {

    public static void login(String login, String role) {
        verifierSessionAuthentifiee(login, role);
    }

    public static void login(String login, String role, Long medecinId) {
        var utilisateur = verifierSessionAuthentifiee(login, role);
        if (!Role.MEDECIN.equals(role) || medecinId == null
                || !medecinId.equals(utilisateur.getIdUtilisateur())) {
            throw new AccesRefuseException("Une session médecin correspondante est requise.");
        }
    }

    public static void logout() {
        ma.dentalsoft.session.SessionManager.getInstance().fermer();
    }

    public static boolean hasAccess(String requiredRole) {
        var session = ma.dentalsoft.session.SessionManager.getInstance();
        if (requiredRole == null || !session.estValide()) {
            return false;
        }
        return switch (requiredRole) {
            case Role.ADMIN, Role.MEDECIN, Role.SECRETAIRE -> session.aLeRole(requiredRole)
                    || (Role.SECRETAIRE.equals(requiredRole) && session.aLeRole(Role.MEDECIN));
            default -> false;
        };
    }

    public static boolean hasPermission(Permission permission) {
        return ma.dentalsoft.session.SessionManager.getInstance().peut(permission);
    }

    public static String getCurrentUserLogin() {
        var utilisateur = ma.dentalsoft.session.SessionManager.getInstance().getUtilisateur();
        return utilisateur == null ? null : utilisateur.getLogin();
    }

    public static Long getCurrentMedecinId() {
        var utilisateur = ma.dentalsoft.session.SessionManager.getInstance().getUtilisateur();
        return utilisateur != null && utilisateur.getRole().getCode().equals(Role.MEDECIN)
                ? utilisateur.getIdUtilisateur()
                : null;
    }

    private static ma.dentalsoft.domain.Utilisateur verifierSessionAuthentifiee(String login, String role) {
        var session = ma.dentalsoft.session.SessionManager.getInstance();
        var utilisateur = session.getUtilisateur();
        if (utilisateur == null
                || !utilisateur.getLogin().equals(login)
                || !utilisateur.getRole().getCode().equals(role)) {
            throw new AccesRefuseException("Une session authentifiée correspondante est requise.");
        }
        session.toucher();
        return utilisateur;
    }
}
