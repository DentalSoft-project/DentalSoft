package ma.dentalsoft.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Permission.Action;
import ma.dentalsoft.domain.Permission.Ressource;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.shared.AccesRefuseException;
import org.junit.jupiter.api.Test;

class RolePermissionServiceImplTest {

    private final RolePermissionServiceImpl service = new RolePermissionServiceImpl();

    @Test
    void matriceCompleteParRoleAccordeLesSixActionsAuxRessourcesAutorisees() {
        assertEquals(permissions(Ressource.UTILISATEURS, Ressource.ROLES,
                        Ressource.REFERENTIELS, Ressource.SAUVEGARDES, Ressource.LOGS),
                service.permissionsParRole(Role.ADMIN));
        assertEquals(permissions(Ressource.PATIENTS, Ressource.RDV, Ressource.AGENDA,
                        Ressource.FACTURES, Ressource.PAIEMENTS, Ressource.CAISSE,
                        Ressource.DASHBOARD),
                service.permissionsParRole(Role.SECRETAIRE));
        assertEquals(permissions(Ressource.PATIENTS, Ressource.RDV, Ressource.AGENDA,
                        Ressource.FACTURES, Ressource.PAIEMENTS, Ressource.CAISSE,
                        Ressource.DASHBOARD, Ressource.DOSSIER_CLINIQUE,
                        Ressource.CONSULTATIONS, Ressource.ORDONNANCES,
                        Ressource.CERTIFICATS, Ressource.CHARGES,
                        Ressource.REFERENTIELS),
                service.permissionsParRole(Role.MEDECIN));
    }

    @Test
    void secretaireNePeutPasCreerUneObservationClinique() {
        assertFalse(service.permissionsParRole(Role.SECRETAIRE)
                .contains(Permission.DOSSIER_CLINIQUE_CREER));
        assertThrows(AccesRefuseException.class, () -> service.validerAttribution(
                Role.SECRETAIRE, Set.of(Permission.DOSSIER_CLINIQUE_CREER)));
    }

    @Test
    void medecinPossedeTousLesDroitsDeLaSecretaire() {
        assertTrue(service.permissionsParRole(Role.MEDECIN)
                .containsAll(service.permissionsParRole(Role.SECRETAIRE)));
    }

    @Test
    void attributionDeDroitCliniqueAAdminEstRefuseeParLeService() {
        assertThrows(AccesRefuseException.class, () -> service.validerAttribution(
                Role.ADMIN, Set.of(Permission.CONSULTATIONS_CONSULTER)));
        assertThrows(AccesRefuseException.class, () -> service.validerAttribution(
                Role.ADMIN, Set.of(Permission.DOSSIER_CLINIQUE_CREER)));
    }

    @Test
    @SuppressWarnings("deprecation")
    void anciensCodesDePermissionRestentLisiblesPendantLaTransition() {
        assertEquals(Permission.PATIENTS_CONSULTER,
                Permission.fromCode("GERER_PATIENTS"));
        assertEquals(Permission.CONSULTATIONS_CONSULTER,
                Permission.fromCode("GERER_CONSULTATIONS"));
    }

    private static Set<Permission> permissions(Ressource... ressources) {
        var result = EnumSet.noneOf(Permission.class);
        for (var permission : Permission.values()) {
            if (Set.of(ressources).contains(permission.getRessource())
                    && EnumSet.allOf(Action.class).contains(permission.getAction())) {
                result.add(permission);
            }
        }
        var attendues = ressources.length * Action.values().length;
        assertEquals(attendues, result.size(), "Chaque ressource doit avoir les six actions.");
        return result.stream().collect(Collectors.toUnmodifiableSet());
    }
}
