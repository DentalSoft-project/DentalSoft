package ma.dentalsoft.config;

import ma.dentalsoft.repository.api.DossierMedicalRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcDossierMedicalRepository;
import ma.dentalsoft.service.DossierMedicalRetentionPolicy;
import ma.dentalsoft.service.DossierMedicalRetentionService;
import ma.dentalsoft.service.DossierMedicalService;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ApplicationContext {
    private static ApplicationContext instance;

    private final DossierMedicalRepository dossierRepository;
    private final DossierMedicalRetentionPolicy retentionPolicy;
    private final DossierMedicalService dossierService;
    private final DossierMedicalRetentionService retentionService;
    private final TransactionManager transactionManager;

    private ApplicationContext() {
        Properties props = chargerProprietes();
        int annees = Integer.parseInt(props.getProperty("dossier.retention.annees", "5").trim());

        transactionManager = new TransactionManager();
        dossierRepository = new JdbcDossierMedicalRepository();
        retentionPolicy = new DossierMedicalRetentionPolicy(annees);
        dossierService = new DossierMedicalService(dossierRepository, transactionManager);
        retentionService = new DossierMedicalRetentionService(retentionPolicy, dossierRepository, transactionManager);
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

    public DossierMedicalRetentionPolicy getDossierMedicalRetentionPolicy() {
        return retentionPolicy;
    }

    public DossierMedicalService getDossierMedicalService() {
        return dossierService;
    }

    public DossierMedicalRetentionService getDossierMedicalRetentionService() {
        return retentionService;
    }

    public TransactionManager getTransactionManager() {
        return transactionManager;
    }

    private Properties chargerProprietes() {
        try (InputStream in = ApplicationContext.class.getResourceAsStream("/application.properties")) {
            if (in == null) {
                throw new IllegalStateException("application.properties introuvable");
            }
            Properties props = new Properties();
            props.load(in);
            return props;
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de application.properties impossible", e);
        }
    }
}
