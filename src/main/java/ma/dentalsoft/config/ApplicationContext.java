package ma.dentalsoft.config;

import ma.dentalsoft.repository.api.DossierMedicalRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcDossierMedicalRepository;
import ma.dentalsoft.service.DossierMedicalService;

public final class ApplicationContext {
    private static ApplicationContext instance;

    private final DossierMedicalRepository dossierRepository;
    private final DossierMedicalService dossierService;
    private final TransactionManager transactionManager;

    private ApplicationContext() {
        transactionManager = new TransactionManager();
        dossierRepository = new JdbcDossierMedicalRepository();
        dossierService = new DossierMedicalService(dossierRepository, transactionManager);
    }

    public static synchronized ApplicationContext getInstance() {
        if (instance == null) {
            instance = new ApplicationContext();
        }
        return instance;
    }

    public DossierMedicalRepository getDossierMedicalRepository() {
        return dossierRepository;
    }

    public DossierMedicalService getDossierMedicalService() {
        return dossierService;
    }

    public TransactionManager getTransactionManager() {
        return transactionManager;
    }
}
