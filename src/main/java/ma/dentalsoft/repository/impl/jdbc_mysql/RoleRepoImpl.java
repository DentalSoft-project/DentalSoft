package ma.dentalsoft.repository.impl.jdbc_mysql;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import ma.dentalsoft.domain.AuditAction;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.repository.api.RoleRepo;
import ma.dentalsoft.shared.RepositoryException;

/** Implémentation JDBC/MySQL du repository des rôles (avec leurs permissions). */
public class RoleRepoImpl implements RoleRepo {

    private static final String SELECT_ROLE = "SELECT id_role, code, libelle FROM roles";
    private final Connection connection;
    private final JdbcSessionAuditRepository journal;

    public RoleRepoImpl(Connection connection) {
        this.connection = connection;
        this.journal = new JdbcSessionAuditRepository(connection);
    }

    @Override
    public Role findById(Long idRole) {
        if (idRole == null) {
            return null;
        }
        return findOne(SELECT_ROLE + " WHERE id_role = ?", idRole);
    }

    @Override
    public Role findByCode(String code) {
        if (code == null) {
            return null;
        }
        return findOne(SELECT_ROLE + " WHERE code = ?", code);
    }

    @Override
    public List<Role> findAll() {
        var roles = new ArrayList<Role>();
        try (var st = connection.prepareStatement(SELECT_ROLE + " ORDER BY id_role");
             var rs = st.executeQuery()) {
            while (rs.next()) {
                roles.add(mapper(rs));
            }
            return roles;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur pendant la lecture des rôles", e);
        }
    }

    @Override
    public Role create(String code, String libelle, Set<Permission> permissions, Long auteurId) {
        return dansTransaction(() -> {
            long idRole;
            try (var statement = connection.prepareStatement(
                    "INSERT INTO roles (code, libelle) VALUES (?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, code);
                statement.setString(2, libelle);
                statement.executeUpdate();
                try (var keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new RepositoryException("La création du rôle a échoué.");
                    }
                    idRole = keys.getLong(1);
                }
            }
            remplacerPermissions(idRole, permissions);
            journal.enregistrerAudit(auteurId, AuditAction.ROLE_CREE);
            return new Role(idRole, code, libelle, permissions);
        });
    }

    @Override
    public boolean updatePermissions(
            Long idRole, Set<Permission> permissions, Long auteurId) {
        return dansTransaction(() -> {
            if (findById(idRole) == null) {
                return false;
            }
            remplacerPermissions(idRole, permissions);
            journal.enregistrerAudit(auteurId, AuditAction.GRILLE_ROLE_MODIFIEE);
            return true;
        });
    }

    @Override
    public boolean delete(Long idRole, Long auteurId) {
        return dansTransaction(() -> {
            try (var statement = connection.prepareStatement("""
                    DELETE FROM roles
                    WHERE id_role = ?
                      AND NOT EXISTS (
                          SELECT 1 FROM utilisateurs WHERE utilisateurs.id_role = roles.id_role
                      )
                    """)) {
                statement.setObject(1, idRole);
                if (statement.executeUpdate() != 1) {
                    return false;
                }
            }
            journal.enregistrerAudit(auteurId, AuditAction.ROLE_SUPPRIME);
            return true;
        });
    }

    private void remplacerPermissions(Long idRole, Set<Permission> permissions)
            throws SQLException {
        try (var delete = connection.prepareStatement(
                "DELETE FROM role_permissions WHERE id_role = ?")) {
            delete.setLong(1, idRole);
            delete.executeUpdate();
        }
        try (var insert = connection.prepareStatement(
                "INSERT INTO role_permissions (id_role, permission) VALUES (?, ?)")) {
            for (var permission : permissions) {
                insert.setLong(1, idRole);
                insert.setString(2, permission.name());
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private Role findOne(String sql, Object parametre) {
        try (var st = connection.prepareStatement(sql)) {
            st.setObject(1, parametre);
            try (var rs = st.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur pendant la recherche du rôle " + parametre, e);
        }
    }

    private Role mapper(ResultSet rs) throws SQLException {
        var id = rs.getLong("id_role");
        return new Role(id, rs.getString("code"), rs.getString("libelle"), chargerPermissions(id));
    }

    private Set<Permission> chargerPermissions(long idRole) throws SQLException {
        var permissions = EnumSet.noneOf(Permission.class);
        try (var st = connection.prepareStatement(
                "SELECT permission FROM role_permissions WHERE id_role = ?")) {
            st.setLong(1, idRole);
            try (var rs = st.executeQuery()) {
                while (rs.next()) {
                    var permission = Permission.fromCode(rs.getString("permission"));
                    if (permission != null) {
                        permissions.add(permission);
                    }
                }
            }
        }
        return permissions;
    }

    private <T> T dansTransaction(Operation<T> operation) {
        try {
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                T resultat = operation.executer();
                connection.commit();
                return resultat;
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                if (e instanceof RuntimeException runtime) {
                    throw runtime;
                }
                throw new RepositoryException("Échec de la modification du rôle.", e);
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Impossible de gérer la transaction de rôle.", e);
        }
    }

    @FunctionalInterface
    private interface Operation<T> {
        T executer() throws SQLException;
    }
}
