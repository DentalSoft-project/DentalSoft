package ma.dentalsoft.service;

import ma.dentalsoft.config.TransactionManager;
import ma.dentalsoft.repository.api.DossierMedicalRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcDossierMedicalRepository;
import ma.dentalsoft.security.SessionManager;

import java.sql.SQLException;
import java.time.LocalDateTime;

public class DossierMedicalRetentionService {
    private final DossierMedicalRetentionPolicy policy;
    private final DossierMedicalRepository repository;
    private final TransactionManager transactions;

    public DossierMedicalRetentionService(DossierMedicalRetentionPolicy policy) {
        this(policy, new JdbcDossierMedicalRepository(), new TransactionManager());
    }

    public DossierMedicalRetentionService(
            DossierMedicalRetentionPolicy policy,
            DossierMedicalRepository repository,
            TransactionManager transactions
    ) {
        this.policy = policy;
        this.repository = repository;
        this.transactions = transactions;
    }

    public int purgerDossiersEligibles(boolean purgePhysiqueConfirmee) throws SQLException {
        if (!purgePhysiqueConfirmee) {
            throw new IllegalStateException("La purge physique doit être explicitement confirmée.");
        }
        if (!SessionManager.hasAccess("MEDECIN") && !SessionManager.hasAccess("ADMIN")) {
            throw new SecurityException("Seul un médecin ou un administrateur peut purger des dossiers.");
        }

        LocalDateTime limite = policy.dateLimite(LocalDateTime.now());
        return transactions.execute(connection ->
                repository.purgerInactifs(connection, limite, policy.getAnnees())
        );
    }
}
