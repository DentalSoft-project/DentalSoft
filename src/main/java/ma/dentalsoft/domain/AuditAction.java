package ma.dentalsoft.domain;

public enum AuditAction {
    CONNEXION("CONNEXION", "SESSIONS", "Connexion réussie."),
    DECONNEXION("DECONNEXION", "SESSIONS", "Déconnexion."),
    SESSION_EXPIREE("SESSION_EXPIREE", "SESSIONS", "Session expirée après inactivité."),
    SESSION_FERMEE_ADMIN("SESSION_FERMEE_ADMIN", "SESSIONS", "Session fermée par un administrateur."),
    UTILISATEUR_CREE("UTILISATEUR_CREE", "UTILISATEURS", "Compte utilisateur créé."),
    UTILISATEUR_MODIFIE("UTILISATEUR_MODIFIE", "UTILISATEURS", "Compte utilisateur modifié."),
    UTILISATEUR_DESACTIVE("UTILISATEUR_DESACTIVE", "UTILISATEURS", "Compte utilisateur désactivé."),
    UTILISATEUR_ACTIVE("UTILISATEUR_ACTIVE", "UTILISATEURS", "Compte utilisateur activé."),
    MOT_DE_PASSE_REINITIALISE(
            "MOT_DE_PASSE_REINITIALISE", "UTILISATEURS", "Mot de passe réinitialisé."),
    ROLE_MODIFIE("ROLE_MODIFIE", "UTILISATEURS", "Rôle utilisateur modifié."),
    UTILISATEUR_SUPPRIME("UTILISATEUR_SUPPRIME", "UTILISATEURS", "Compte utilisateur supprimé."),
    ROLE_CREE("ROLE_CREE", "ROLES", "Rôle créé."),
    GRILLE_ROLE_MODIFIEE("GRILLE_ROLE_MODIFIEE", "ROLES", "Grille de permissions modifiée."),
    ROLE_SUPPRIME("ROLE_SUPPRIME", "ROLES", "Rôle supprimé.");

    private final String code;
    private final String ressource;
    private final String detail;

    AuditAction(String code, String ressource, String detail) {
        this.code = code;
        this.ressource = ressource;
        this.detail = detail;
    }

    public String getCode() {
        return code;
    }

    public String getRessource() {
        return ressource;
    }

    public String getDetail() {
        return detail;
    }
}
