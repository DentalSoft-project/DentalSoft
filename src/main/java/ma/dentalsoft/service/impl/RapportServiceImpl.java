package ma.dentalsoft.service.impl;

import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcRapportRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcRapportRepository.RapportData;
import ma.dentalsoft.session.SessionManager;

import java.util.Objects;

/** Service métier pour l'écran Rapports & Statistiques. */
public class RapportServiceImpl {

    private final JdbcRapportRepository repository;

    public RapportServiceImpl() {
        this(new JdbcRapportRepository());
    }

    public RapportServiceImpl(JdbcRapportRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public RapportData chargerRapport(int nbMois) {
        SessionManager session = SessionManager.getInstance();
        if (!session.peut(Permission.UTILISATEURS_CONSULTER)
                && !session.peut(Permission.DASHBOARD_CONSULTER)) {
            session.exiger(Permission.DASHBOARD_CONSULTER);
        }
        return repository.chargerRapport(Math.max(1, nbMois));
    }
}
