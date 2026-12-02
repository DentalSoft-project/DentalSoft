package ma.dentalsoft.service.api;

import java.util.List;
import java.util.Set;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;

public interface RoleManagementService {
    List<Role> listerRoles();
    Role creerRole(String code, String libelle, Set<Permission> permissions);
    void modifierGrille(Long idRole, Set<Permission> permissions);
    void supprimerRole(Long idRole);
}
