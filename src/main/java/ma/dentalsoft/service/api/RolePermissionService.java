package ma.dentalsoft.service.api;

import java.util.Set;
import ma.dentalsoft.domain.Permission;

public interface RolePermissionService {
    Set<Permission> permissionsParRole(String codeRole);
    Set<Permission> validerAttribution(String codeRole, Set<Permission> demandee);
}
