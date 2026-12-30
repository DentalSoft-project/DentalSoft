package ma.dentalsoft.service.impl;

import ma.dentalsoft.domain.Role;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcParametresRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcParametresRepository.ParametresCabinetDTO;
import ma.dentalsoft.session.SessionManager;

import java.sql.SQLException;
import java.util.Objects;

/** Service métier des paramètres du cabinet et paramètres système. */
public class ParametresServiceImpl {

    private final JdbcParametresRepository repository;

    public ParametresServiceImpl() {
        this(new JdbcParametresRepository());
    }

    public ParametresServiceImpl(JdbcParametresRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public ParametresCabinetDTO charger() throws SQLException {
        if (!SessionManager.getInstance().estValide()) {
            throw new SecurityException("Session utilisateur requise.");
        }
        return repository.charger();
    }

    public void enregistrer(ParametresCabinetDTO dto) throws SQLException {
        SessionManager session = SessionManager.getInstance();
        if (!session.estValide() || !session.aLeRole(Role.ADMIN)) {
            throw new SecurityException("Modification des paramètres réservée à l'administrateur.");
        }
        repository.enregistrer(Objects.requireNonNull(dto, "dto"));
    }
}
