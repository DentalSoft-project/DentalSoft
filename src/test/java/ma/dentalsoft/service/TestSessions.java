package ma.dentalsoft.service;

import java.util.EnumSet;
import ma.dentalsoft.domain.Admin;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Secretaire;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.session.SessionManager;

public final class TestSessions {
    private static final long USER_ID = 42L;

    private TestSessions() {
    }

    public static void ouvrirMedecin() {
        ouvrir(Role.MEDECIN, EnumSet.of(
                Permission.CONSULTATIONS_CONSULTER,
                Permission.CONSULTATIONS_CREER,
                Permission.CONSULTATIONS_MODIFIER,
                Permission.REFERENTIELS_CONSULTER,
                Permission.REFERENTIELS_CREER,
                Permission.REFERENTIELS_MODIFIER,
                Permission.REFERENTIELS_ARCHIVER,
                Permission.DOSSIER_CLINIQUE_CONSULTER,
                Permission.DOSSIER_CLINIQUE_CREER,
                Permission.DOSSIER_CLINIQUE_MODIFIER
        ));
    }

    public static void ouvrirSecretaire() {
        ouvrir(Role.SECRETAIRE, EnumSet.of(Permission.PATIENTS_CONSULTER));
    }

    public static void fermer() {
        SessionManager.getInstance().fermer();
    }

    private static void ouvrir(String roleCode, EnumSet<Permission> permissions) {
        Role role = new Role(1L, roleCode, roleCode, permissions);
        Utilisateur utilisateur = switch (roleCode) {
            case Role.MEDECIN -> new Medecin(
                    USER_ID, "Test", "Médecin", "medecin.test", "hash", true, role, "Généraliste");
            case Role.SECRETAIRE -> new Secretaire(
                    USER_ID, "Test", "Secrétaire", "secretaire.test", "hash", true, role, null, null);
            case Role.ADMIN -> new Admin(
                    USER_ID, "Test", "Administrateur", "admin.test", "hash", true, role);
            default -> throw new IllegalArgumentException("Rôle de test inconnu : " + roleCode);
        };
        SessionManager.getInstance().ouvrir(utilisateur);
    }
}
