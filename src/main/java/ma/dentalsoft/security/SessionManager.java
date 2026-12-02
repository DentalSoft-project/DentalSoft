package ma.dentalsoft.security;

public class SessionManager {
    private static String currentUserLogin;
    private static String currentUserRole; // "ADMIN", "MEDECIN", "SECRETAIRE"
    private static Long currentMedecinId;

    // Appelé lors de la connexion réussie (T02 de Kawtar)
    public static void login(String login, String role) {
        login(login, role, null);
    }

    public static void login(String login, String role, Long medecinId) {
        currentUserLogin = login;
        currentUserRole = role;
        currentMedecinId = "MEDECIN".equals(role) ? medecinId : null;
    }

    public static void logout() {
        currentUserLogin = null;
        currentUserRole = null;
        currentMedecinId = null;
    }

    // Méthode utilisée par les services pour vérifier les droits (RG-12)
    public static boolean hasAccess(String requiredRole) {
        if (currentUserRole == null) return false;
        // Le médecin hérite des droits de la secrétaire (RG-02)
        if (requiredRole.equals("SECRETAIRE") && currentUserRole.equals("MEDECIN")) {
            return true;
        }
        return currentUserRole.equals(requiredRole);
    }

    public static String getCurrentUserLogin() {
        return currentUserLogin;
    }

    public static Long getCurrentMedecinId() {
        return currentMedecinId;
    }
}