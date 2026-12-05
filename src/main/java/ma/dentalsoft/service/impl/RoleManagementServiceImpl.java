package ma.dentalsoft.service.impl;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Permission.Ressource;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.repository.api.RoleRepo;
import ma.dentalsoft.repository.api.UtilisateurRepo;
import ma.dentalsoft.service.api.RoleManagementService;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.AccesRefuseException;
import ma.dentalsoft.shared.RepositoryException;

/** Service de gestion des rôles et de leur grille de permissions. */
public final class RoleManagementServiceImpl implements RoleManagementService {

    private static final Set<Ressource> RESSOURCES_CLINIQUES = Set.of(
            Ressource.DOSSIER_CLINIQUE,
            Ressource.CONSULTATIONS,
            Ressource.ORDONNANCES,
            Ressource.CERTIFICATS);

    private final RoleRepo roleRepo;
    private final UtilisateurRepo utilisateurRepo;
    private final SessionManager session;

    public RoleManagementServiceImpl(
            RoleRepo roleRepo, UtilisateurRepo utilisateurRepo, SessionManager session) {
        this.roleRepo = Objects.requireNonNull(roleRepo, "roleRepo");
        this.utilisateurRepo = Objects.requireNonNull(utilisateurRepo, "utilisateurRepo");
        this.session = Objects.requireNonNull(session, "session");
    }

    @Override
    public List<Role> listerRoles() {
        session.exiger(Permission.ROLES_CONSULTER);
        exigerAdmin();
        return roleRepo.findAll();
    }

    @Override
    public Role creerRole(String code, String libelle, Set<Permission> permissions) {
        session.exiger(Permission.ROLES_CREER);
        exigerAdmin();
        var codeValide = validerCode(code);
        var libelleValide = validerLibelle(libelle);
        var permissionsValidees = validerGrille(codeValide, permissions);
        if (roleRepo.findByCode(codeValide) != null) {
            throw new RepositoryException("Un rôle avec ce code existe déjà.");
        }
        return roleRepo.create(codeValide, libelleValide, permissionsValidees,
                session.getUtilisateur().getIdUtilisateur());
    }

    @Override
    public void modifierGrille(Long idRole, Set<Permission> permissions) {
        session.exiger(Permission.ROLES_MODIFIER);
        exigerAdmin();
        if (idRole == null) {
            throw new IllegalArgumentException("Le rôle est obligatoire.");
        }
        var role = roleRepo.findById(idRole);
        if (role == null) {
            throw new RepositoryException("Le rôle demandé est introuvable.");
        }
        var permissionsValidees = validerGrille(role.getCode(), permissions);
        if (!roleRepo.updatePermissions(idRole, permissionsValidees,
                session.getUtilisateur().getIdUtilisateur())) {
            throw new RepositoryException("La modification de la grille du rôle a échoué.");
        }
    }

    @Override
    public void supprimerRole(Long idRole) {
        session.exiger(Permission.ROLES_SUPPRIMER);
        exigerAdmin();
        if (idRole == null) {
            throw new IllegalArgumentException("Le rôle est obligatoire.");
        }
        if (utilisateurRepo.isRoleUsed(idRole)) {
            throw new RepositoryException("Un rôle attribué à des utilisateurs ne peut pas être supprimé.");
        }
        if (!roleRepo.delete(idRole, session.getUtilisateur().getIdUtilisateur())) {
            if (utilisateurRepo.isRoleUsed(idRole)) {
                throw new RepositoryException(
                        "Un rôle attribué à des utilisateurs ne peut pas être supprimé.");
            }
            throw new RepositoryException("Le rôle demandé est introuvable.");
        }
    }

    private Set<Permission> validerGrille(String codeRole, Set<Permission> permissions) {
        if (permissions == null || permissions.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("La grille de permissions est obligatoire.");
        }
        if (Role.ADMIN.equalsIgnoreCase(codeRole)
                && permissions.stream().anyMatch(this::estClinique)) {
            throw new AccesRefuseException("Un droit clinique ne peut pas être attribué à l'Admin.");
        }
        return permissions.stream().collect(Collectors.toUnmodifiableSet());
    }

    private boolean estClinique(Permission permission) {
        return RESSOURCES_CLINIQUES.contains(permission.getRessource());
    }

    private void exigerAdmin() {
        if (!session.aLeRole(Role.ADMIN)) {
            throw new AccesRefuseException("Accès réservé à un administrateur.");
        }
    }

    private String validerCode(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Le code du rôle est obligatoire.");
        }
        var resultat = code.trim().toUpperCase(java.util.Locale.ROOT);
        if (resultat.length() > 30) {
            throw new IllegalArgumentException("Le code du rôle ne peut pas dépasser 30 caractères.");
        }
        return resultat;
    }

    private String validerLibelle(String libelle) {
        if (libelle == null || libelle.isBlank()) {
            throw new IllegalArgumentException("Le libellé du rôle est obligatoire.");
        }
        var resultat = libelle.trim();
        if (resultat.length() > 100) {
            throw new IllegalArgumentException("Le libellé du rôle ne peut pas dépasser 100 caractères.");
        }
        return resultat;
    }
}
