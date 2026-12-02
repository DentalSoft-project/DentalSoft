package ma.dentalsoft.repository.api;

import java.util.List;
import java.util.Set;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;

public interface RoleRepo {
    Role findById(Long idRole);
    Role findByCode(String code);
    List<Role> findAll();
    Role create(String code, String libelle, Set<Permission> permissions, Long auteurId);
    boolean updatePermissions(Long idRole, Set<Permission> permissions, Long auteurId);
    boolean delete(Long idRole, Long auteurId);
}
