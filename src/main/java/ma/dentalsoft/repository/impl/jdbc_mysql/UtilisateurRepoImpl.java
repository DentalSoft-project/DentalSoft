package ma.dentalsoft.repository.impl.jdbc_mysql;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.dentalsoft.domain.Admin;
import ma.dentalsoft.domain.AuditAction;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Secretaire;
import ma.dentalsoft.domain.Sexe;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.repository.api.RoleRepo;
import ma.dentalsoft.repository.api.UtilisateurRepo;
import ma.dentalsoft.shared.RepositoryException;

/** Implémentation JDBC/MySQL du repository des utilisateurs. */
public class UtilisateurRepoImpl implements UtilisateurRepo {

    private static final String SELECT =
            "SELECT id_utilisateur, nom, prenom, login, mot_de_passe, actif, id_role, cabinet_id, "
                    + "specialite, num_cnss, commission, email, cin, telephone, sexe, "
                    + "date_naissance, adresse, date_creation, date_derniere_modification, "
                    + "cree_par, modifie_par FROM utilisateurs";

    private static final String INSERT =
            "INSERT INTO utilisateurs (nom, prenom, login, mot_de_passe, actif, id_role, "
                    + "email, cin, telephone, sexe, date_naissance, adresse, specialite, "
                    + "num_cnss, commission, cree_par, cabinet_id, date_creation) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";

    private final Connection connection;
    private final RoleRepo roleRepo;
    private final JdbcSessionAuditRepository journal;

    public UtilisateurRepoImpl(Connection connection, RoleRepo roleRepo) {
        this.connection = connection;
        this.roleRepo = roleRepo;
        this.journal = new JdbcSessionAuditRepository(connection);
    }

    @Override
    public Utilisateur findByLogin(String login) {
        if (login == null) {
            return null;
        }
        return findOne(SELECT + " WHERE login = ?", login);
    }

    @Override
    public Utilisateur findById(Long idUtilisateur) {
        if (idUtilisateur == null) {
            return null;
        }
        return findOne(SELECT + " WHERE id_utilisateur = ?", idUtilisateur);
    }

    @Override
    public List<Utilisateur> findAll() {
        var utilisateurs = new ArrayList<Utilisateur>();
        try (var st = connection.prepareStatement(SELECT + " ORDER BY id_utilisateur");
             var rs = st.executeQuery()) {
            while (rs.next()) {
                utilisateurs.add(mapper(rs));
            }
            return utilisateurs;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur pendant la lecture des utilisateurs", e);
        }
    }

    @Override
    public void updateDerniereConnexion(Long idUtilisateur) {
        try (var st = connection.prepareStatement(
                "UPDATE utilisateurs SET derniere_connexion = CURRENT_TIMESTAMP "
                        + "WHERE id_utilisateur = ?")) {
            st.setObject(1, idUtilisateur);
            if (st.executeUpdate() != 1) {
                throw new RepositoryException("Échec de la mise à jour de la dernière connexion.");
            }
        } catch (SQLException e) {
            throw new RepositoryException("Échec de la mise à jour de la dernière connexion.", e);
        }
    }

    @Override
    public Utilisateur create(Utilisateur utilisateur, Long creePar) {
        validerType(utilisateur, false);
        return dansTransaction(() -> {
            long id;
            try (var st = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
                binderCommun(st, utilisateur);
                st.setLong(6, utilisateur.getRole().getIdRole());
                st.setString(13, utilisateur instanceof Medecin medecin
                        ? medecin.getSpecialite() : null);
                st.setString(14, utilisateur instanceof Secretaire secretaire
                        ? secretaire.getNumCnss() : null);
                if (utilisateur instanceof Secretaire secretaire
                        && secretaire.getCommission() != null) {
                    st.setDouble(15, secretaire.getCommission());
                } else {
                    st.setNull(15, java.sql.Types.DECIMAL);
                }
                st.setObject(16, creePar);
                if (utilisateur.getCabinetId() != null) {
                    st.setLong(17, utilisateur.getCabinetId());
                } else {
                    st.setNull(17, java.sql.Types.BIGINT);
                }
                st.executeUpdate();
                try (var keys = st.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new RepositoryException("La création de l'utilisateur a échoué.");
                    }
                    id = keys.getLong(1);
                }
            }
            var cree = findById(id);
            if (cree == null) {
                throw new RepositoryException("La création de l'utilisateur a échoué.");
            }
            journal.enregistrerAudit(creePar, AuditAction.UTILISATEUR_CREE);
            return cree;
        });
    }

    @Override
    public boolean update(Utilisateur utilisateur, Long modifiePar) {
        validerType(utilisateur, true);
        var sql = "UPDATE utilisateurs SET nom = ?, prenom = ?, login = ?, mot_de_passe = ?, "
                + "id_role = ?, email = ?, cin = ?, telephone = ?, sexe = ?, date_naissance = ?, "
                + "adresse = ?, specialite = ?, num_cnss = ?, commission = ?, modifie_par = ?, "
                + "date_derniere_modification = CURRENT_TIMESTAMP WHERE id_utilisateur = ?";
        return dansTransaction(() -> {
            var ancien = lireEtatAudit(usuarioId(utilisateur));
            if (ancien == null) {
                return false;
            }
            try (var st = connection.prepareStatement(sql)) {
                st.setString(1, utilisateur.getNom());
                st.setString(2, utilisateur.getPrenom());
                st.setString(3, utilisateur.getLogin());
                st.setString(4, utilisateur.getMotDePasseHash());
                st.setLong(5, utilisateur.getRole().getIdRole());
                st.setString(6, utilisateur.getEmail());
                st.setString(7, utilisateur.getCin());
                st.setString(8, utilisateur.getTelephone());
                st.setString(9, utilisateur.getSexe() == null ? null : utilisateur.getSexe().name());
                st.setObject(10, utilisateur.getDateNaissance());
                st.setString(11, utilisateur.getAdresse());
                st.setString(12, utilisateur instanceof Medecin medecin
                        ? medecin.getSpecialite() : null);
                st.setString(13, utilisateur instanceof Secretaire secretaire
                        ? secretaire.getNumCnss() : null);
                if (utilisateur instanceof Secretaire secretaire
                        && secretaire.getCommission() != null) {
                    st.setDouble(14, secretaire.getCommission());
                } else {
                    st.setNull(14, java.sql.Types.DECIMAL);
                }
                st.setObject(15, modifiePar);
                st.setLong(16, usuarioId(utilisateur));
                if (st.executeUpdate() != 1) {
                    return false;
                }
            }
            journal.enregistrerAudit(modifiePar, AuditAction.UTILISATEUR_MODIFIE);
            if (!ancien.hash().equals(utilisateur.getMotDePasseHash())) {
                journal.enregistrerAudit(modifiePar, AuditAction.MOT_DE_PASSE_REINITIALISE);
            }
            if (ancien.idRole() != utilisateur.getRole().getIdRole()) {
                journal.enregistrerAudit(modifiePar, AuditAction.ROLE_MODIFIE);
            }
            return true;
        });
    }

    @Override
    public boolean setActive(Long idUtilisateur, boolean actif, Long modifiePar) {
        return dansTransaction(() -> {
            var actifAvant = lireActif(idUtilisateur);
            if (actifAvant == null) {
                return false;
            }
            try (var st = connection.prepareStatement(
                    "UPDATE utilisateurs SET actif = ?, modifie_par = ?, "
                            + "date_derniere_modification = CURRENT_TIMESTAMP "
                            + "WHERE id_utilisateur = ?")) {
                st.setBoolean(1, actif);
                st.setObject(2, modifiePar);
                st.setObject(3, idUtilisateur);
                if (st.executeUpdate() != 1) {
                    return false;
                }
            }
            if (actifAvant != actif) {
                journal.enregistrerAudit(modifiePar, actif
                        ? AuditAction.UTILISATEUR_ACTIVE : AuditAction.UTILISATEUR_DESACTIVE);
            }
            return true;
        });
    }

    @Override
    public boolean delete(Long idUtilisateur) {
        return delete(idUtilisateur, null);
    }

    @Override
    public boolean delete(Long idUtilisateur, Long supprimePar) {
        if (isReferenced(idUtilisateur)) {
            throw new RepositoryException("Un utilisateur lié à des consultations ne peut pas être supprimé.");
        }
        return dansTransaction(() -> {
            try (var st = connection.prepareStatement(
                    "DELETE FROM utilisateurs WHERE id_utilisateur = ?")) {
                st.setObject(1, idUtilisateur);
                if (st.executeUpdate() != 1) {
                    return false;
                }
            }
            journal.enregistrerAudit(supprimePar, AuditAction.UTILISATEUR_SUPPRIME);
            return true;
        });
    }

    @Override
    public List<Utilisateur> search(String codeRole, String texte) {
        var sql = "SELECT u.id_utilisateur, u.nom, u.prenom, u.login, u.mot_de_passe, u.actif, "
                + "u.id_role, u.cabinet_id, u.specialite, u.num_cnss, u.commission, u.email, u.cin, "
                + "u.telephone, u.sexe, u.date_naissance, u.adresse, u.date_creation, "
                + "u.date_derniere_modification, u.cree_par, u.modifie_par "
                + "FROM utilisateurs u JOIN roles r ON r.id_role = u.id_role WHERE 1 = 1";
        var parametres = new ArrayList<Object>();
        if (codeRole != null && !codeRole.isBlank()) {
            sql += " AND r.code = ?";
            parametres.add(codeRole);
        }
        if (texte != null && !texte.isBlank()) {
            sql += " AND (u.nom LIKE ? OR u.prenom LIKE ? OR u.login LIKE ? OR u.email LIKE ?)";
            var terme = "%" + texte.trim() + "%";
            parametres.add(terme);
            parametres.add(terme);
            parametres.add(terme);
            parametres.add(terme);
        }
        sql += " ORDER BY u.nom, u.prenom, u.id_utilisateur";
        var utilisateurs = new ArrayList<Utilisateur>();
        try (var st = connection.prepareStatement(sql)) {
            for (int i = 0; i < parametres.size(); i++) {
                st.setObject(i + 1, parametres.get(i));
            }
            try (var rs = st.executeQuery()) {
                while (rs.next()) {
                    utilisateurs.add(mapper(rs));
                }
            }
            return utilisateurs;
        } catch (SQLException e) {
            throw new RepositoryException("Échec de la recherche des utilisateurs.", e);
        }
    }

    @Override
    public boolean existsLogin(String login) {
        return exists("SELECT 1 FROM utilisateurs WHERE login = ?", login);
    }

    @Override
    public boolean existsCin(String cin) {
        return exists("SELECT 1 FROM utilisateurs WHERE cin = ?", cin);
    }

    @Override
    public long countActiveAdmins() {
        try (var st = connection.prepareStatement(
                "SELECT COUNT(*) FROM utilisateurs u JOIN roles r ON r.id_role = u.id_role "
                        + "WHERE r.code = ? AND u.actif = TRUE")) {
            st.setString(1, Role.ADMIN);
            try (var rs = st.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Échec du comptage des administrateurs actifs.", e);
        }
    }

    @Override
    public boolean isReferenced(Long idUtilisateur) {
        return exists("SELECT 1 FROM consultation WHERE medecin_id = ?", idUtilisateur);
    }

    @Override
    public boolean isRoleUsed(Long idRole) {
        return exists("SELECT 1 FROM utilisateurs WHERE id_role = ?", idRole);
    }

    private boolean exists(String sql, Object parametre) {
        if (parametre == null) {
            return false;
        }
        try (var st = connection.prepareStatement(sql)) {
            st.setObject(1, parametre);
            try (var rs = st.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Échec de la vérification des utilisateurs.", e);
        }
    }

    private AuditState lireEtatAudit(long idUtilisateur) throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT id_role, mot_de_passe FROM utilisateurs WHERE id_utilisateur = ?")) {
            statement.setLong(1, idUtilisateur);
            try (var rows = statement.executeQuery()) {
                return rows.next()
                        ? new AuditState(rows.getLong("id_role"), rows.getString("mot_de_passe"))
                        : null;
            }
        }
    }

    private Boolean lireActif(Long idUtilisateur) throws SQLException {
        try (var statement = connection.prepareStatement(
                "SELECT actif FROM utilisateurs WHERE id_utilisateur = ?")) {
            statement.setObject(1, idUtilisateur);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? rows.getBoolean("actif") : null;
            }
        }
    }

    private record AuditState(long idRole, String hash) {
    }

    private void binderCommun(java.sql.PreparedStatement st, Utilisateur utilisateur)
            throws SQLException {
        st.setString(1, utilisateur.getNom());
        st.setString(2, utilisateur.getPrenom());
        st.setString(3, utilisateur.getLogin());
        st.setString(4, utilisateur.getMotDePasseHash());
        st.setBoolean(5, utilisateur.isActif());
        st.setString(7, utilisateur.getEmail());
        st.setString(8, utilisateur.getCin());
        st.setString(9, utilisateur.getTelephone());
        st.setString(10, utilisateur.getSexe() == null ? null : utilisateur.getSexe().name());
        st.setObject(11, utilisateur.getDateNaissance());
        st.setString(12, utilisateur.getAdresse());
    }

    private void validerType(Utilisateur utilisateur, boolean identifiantObligatoire) {
        if (utilisateur == null || utilisateur.getRole() == null
                || utilisateur.getRole().getIdRole() == null
                || (identifiantObligatoire && usuarioId(utilisateur) == 0)) {
            throw new RepositoryException("Les données de l'utilisateur sont incomplètes.");
        }
        var role = roleRepo.findById(utilisateur.getRole().getIdRole());
        if (role == null || !role.getCode().equals(utilisateur.getRole().getCode())) {
            throw new RepositoryException("Le rôle de l'utilisateur est invalide.");
        }
        var typeValide = switch (role.getCode()) {
            case Role.ADMIN -> utilisateur instanceof Admin;
            case Role.MEDECIN -> utilisateur instanceof Medecin;
            case Role.SECRETAIRE -> utilisateur instanceof Secretaire;
            default -> false;
        };
        if (!typeValide || utilisateur.getNom() == null || utilisateur.getNom().isBlank()
                || utilisateur.getPrenom() == null || utilisateur.getPrenom().isBlank()
                || utilisateur.getLogin() == null || utilisateur.getLogin().isBlank()
                || utilisateur.getMotDePasseHash() == null || utilisateur.getCin() == null
                || utilisateur.getCin().isBlank()) {
            throw new RepositoryException("Les données de l'utilisateur sont invalides.");
        }
        if (utilisateur instanceof Medecin medecin
                && (medecin.getSpecialite() == null || medecin.getSpecialite().isBlank())) {
            throw new RepositoryException("La spécialité du médecin est obligatoire.");
        }
        if (utilisateur instanceof Secretaire secretaire
                && (secretaire.getNumCnss() == null || secretaire.getNumCnss().isBlank()
                || secretaire.getCommission() == null)) {
            throw new RepositoryException("Le CNSS et la commission de la secrétaire sont obligatoires.");
        }
    }

    private long usuarioId(Utilisateur utilisateur) {
        return utilisateur.getIdUtilisateur() == null ? 0 : utilisateur.getIdUtilisateur();
    }

    private <T> T dansTransaction(Operation<T> operation) {
        boolean autoCommit;
        try {
            autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                var resultat = operation.executer();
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
                throw new RepositoryException("Échec de la création de l'utilisateur.", e);
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw new RepositoryException("Impossible de gérer la transaction utilisateur.", e);
        }
    }

    @FunctionalInterface
    private interface Operation<T> {
        T executer() throws SQLException;
    }

    private Utilisateur findOne(String sql, Object parametre) {
        try (var st = connection.prepareStatement(sql)) {
            st.setObject(1, parametre);
            try (var rs = st.executeQuery()) {
                return rs.next() ? mapper(rs) : null;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur pendant la recherche de l'utilisateur", e);
        }
    }

    /** Construit la bonne sous-classe (Admin, Medecin, Secretaire) selon le code du rôle. */
    private Utilisateur mapper(ResultSet rs) throws SQLException {
        var id = rs.getLong("id_utilisateur");
        var nom = rs.getString("nom");
        var prenom = rs.getString("prenom");
        var login = rs.getString("login");
        var hash = rs.getString("mot_de_passe");
        var actif = rs.getBoolean("actif");
        var role = roleRepo.findById(rs.getLong("id_role"));
        if (role == null) {
            throw new RepositoryException("Rôle introuvable pour l'utilisateur " + login);
        }

        return switch (role.getCode()) {
            case Role.ADMIN -> completerProfil(new Admin(id, nom, prenom, login, hash, actif, role), rs);
            case Role.MEDECIN -> completerProfil(new Medecin(id, nom, prenom, login, hash, actif, role,
                    rs.getString("specialite")), rs);
            case Role.SECRETAIRE -> {
                var commission = rs.getBigDecimal("commission");
                yield completerProfil(new Secretaire(id, nom, prenom, login, hash, actif, role,
                        rs.getString("num_cnss"),
                        commission == null ? null : commission.doubleValue()), rs);
            }
            default -> throw new RepositoryException("Rôle non géré : " + role.getCode());
        };
    }

    private <T extends Utilisateur> T completerProfil(T utilisateur, ResultSet rs)
            throws SQLException {
        utilisateur.setCabinetId(nullableLong(rs, "cabinet_id"));
        utilisateur.setEmail(rs.getString("email"));
        utilisateur.setCin(rs.getString("cin"));
        utilisateur.setTelephone(rs.getString("telephone"));
        var sexe = rs.getString("sexe");
        utilisateur.setSexe(sexe == null ? null : Sexe.valueOf(sexe));
        var naissance = rs.getDate("date_naissance");
        utilisateur.setDateNaissance(naissance == null ? null : naissance.toLocalDate());
        utilisateur.setAdresse(rs.getString("adresse"));
        utilisateur.setDateCreation(localDateTime(rs, "date_creation"));
        utilisateur.setDateDerniereModification(localDateTime(rs, "date_derniere_modification"));
        utilisateur.setCreePar(nullableLong(rs, "cree_par"));
        utilisateur.setModifiePar(nullableLong(rs, "modifie_par"));
        return utilisateur;
    }

    private LocalDateTime localDateTime(ResultSet rs, String colonne) throws SQLException {
        Timestamp valeur = rs.getTimestamp(colonne);
        return valeur == null ? null : valeur.toLocalDateTime();
    }

    private Long nullableLong(ResultSet rs, String colonne) throws SQLException {
        long valeur = rs.getLong(colonne);
        return rs.wasNull() ? null : valeur;
    }
}
