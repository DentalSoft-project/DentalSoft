package ma.dentalsoft.service.impl;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Permission.Action;
import ma.dentalsoft.domain.Permission.Ressource;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.shared.AccesRefuseException;
import ma.dentalsoft.service.api.RolePermissionService;

/** Politique centrale d'attribution des permissions par rôle. */
public class RolePermissionServiceImpl implements RolePermissionService {

    private static final Set<Ressource> RESSOURCES_ADMIN = Set.of(
            Ressource.UTILISATEURS, Ressource.ROLES, Ressource.REFERENTIELS,
            Ressource.SAUVEGARDES, Ressource.LOGS);
    private static final Set<Ressource> RESSOURCES_SECRETAIRE = Set.of(
            Ressource.PATIENTS, Ressource.RDV, Ressource.AGENDA,
            Ressource.FACTURES, Ressource.PAIEMENTS, Ressource.CAISSE,
            Ressource.DASHBOARD);
    private static final Set<Ressource> RESSOURCES_CLINIQUES = Set.of(
            Ressource.DOSSIER_CLINIQUE, Ressource.CONSULTATIONS,
            Ressource.ORDONNANCES, Ressource.CERTIFICATS,
            Ressource.CHARGES);
    private static final Set<Ressource> RESSOURCES_MEDECIN_SUPPLEMENTAIRES = Set.of(
            Ressource.REFERENTIELS);

    @Override
    public Set<Permission> permissionsParRole(String codeRole) {
        if (codeRole == null) {
            throw new IllegalArgumentException("Le rôle est obligatoire.");
        }
        Set<Ressource> ressources = switch (codeRole) {
            case Role.ADMIN -> RESSOURCES_ADMIN;
            case Role.SECRETAIRE -> RESSOURCES_SECRETAIRE;
            case Role.MEDECIN -> union(
                    union(RESSOURCES_SECRETAIRE, RESSOURCES_CLINIQUES),
                    RESSOURCES_MEDECIN_SUPPLEMENTAIRES);
            default -> throw new IllegalArgumentException("Rôle inconnu.");
        };

        var permissions = EnumSet.noneOf(Permission.class);
        for (var permission : Permission.values()) {
            if (ressources.contains(permission.getRessource())) {
                permissions.add(permission);
            }
        }
        return Collections.unmodifiableSet(permissions);
    }

    @Override
    public Set<Permission> validerAttribution(String codeRole, Set<Permission> demandee) {
        if (demandee == null) {
            throw new IllegalArgumentException("La liste des permissions est obligatoire.");
        }
        if (Role.ADMIN.equals(codeRole)
                && demandee.stream().anyMatch(this::estClinique)) {
            throw new AccesRefuseException("Un droit clinique ne peut pas être attribué à l'Admin.");
        }
        var autorisees = permissionsParRole(codeRole);
        if (!autorisees.containsAll(demandee)) {
            throw new AccesRefuseException("Attribution de permission interdite pour ce rôle.");
        }
        var copie = EnumSet.noneOf(Permission.class);
        copie.addAll(demandee);
        return Collections.unmodifiableSet(copie);
    }

    private boolean estClinique(Permission permission) {
        return switch (permission.getRessource()) {
            case DOSSIER_CLINIQUE, CONSULTATIONS, ORDONNANCES, CERTIFICATS -> true;
            default -> false;
        };
    }

    private static Set<Ressource> union(Set<Ressource> gauche, Set<Ressource> droite) {
        var resultat = EnumSet.copyOf(gauche);
        resultat.addAll(droite);
        return Collections.unmodifiableSet(resultat);
    }
}
