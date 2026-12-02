package ma.dentalsoft.config;

import ma.dentalsoft.repository.api.CertificatMedicalRepository;
import ma.dentalsoft.repository.api.ConsultationModuleRepository;
import ma.dentalsoft.repository.api.DossierMedicalRepository;
import ma.dentalsoft.repository.api.MedicamentRepository;
import ma.dentalsoft.repository.api.OrdonnanceRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcCertificatMedicalRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcConsultationModuleRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcDossierMedicalRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcMedicamentRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcOrdonnanceRepository;
import ma.dentalsoft.service.CertificatMedicalService;
import ma.dentalsoft.service.DossierMedicalService;
import ma.dentalsoft.service.MedicamentService;
import ma.dentalsoft.service.OrdonnanceService;

public final class ApplicationContext {
    private static ApplicationContext instance;

    private final DossierMedicalRepository dossierRepository;
    private final DossierMedicalService dossierService;
    private final MedicamentRepository medicamentRepository;
    private final OrdonnanceRepository ordonnanceRepository;
    private final CertificatMedicalRepository certificatMedicalRepository;
    private final MedicamentService medicamentService;
    private final OrdonnanceService ordonnanceService;
    private final CertificatMedicalService certificatMedicalService;
    private final TransactionManager transactionManager;

    private ApplicationContext() {
        transactionManager = new TransactionManager();
        dossierRepository = new JdbcDossierMedicalRepository();
        dossierService = new DossierMedicalService(dossierRepository, transactionManager);
        medicamentRepository = new JdbcMedicamentRepository();
        ordonnanceRepository = new JdbcOrdonnanceRepository();
        certificatMedicalRepository = new JdbcCertificatMedicalRepository();
        ConsultationModuleRepository consultationRepository = new JdbcConsultationModuleRepository();
        medicamentService = new MedicamentService(medicamentRepository, transactionManager);
        ordonnanceService = new OrdonnanceService(ordonnanceRepository, medicamentRepository,
                consultationRepository, transactionManager);
        certificatMedicalService = new CertificatMedicalService(certificatMedicalRepository,
                consultationRepository, transactionManager);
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

    public MedicamentRepository getMedicamentRepository() {
        return medicamentRepository;
    }

    public OrdonnanceRepository getOrdonnanceRepository() {
        return ordonnanceRepository;
    }

    public CertificatMedicalRepository getCertificatMedicalRepository() {
        return certificatMedicalRepository;
    }

    public MedicamentService getMedicamentService() {
        return medicamentService;
    }

    public OrdonnanceService getOrdonnanceService() {
        return ordonnanceService;
    }

    public CertificatMedicalService getCertificatMedicalService() {
        return certificatMedicalService;
    }

    public TransactionManager getTransactionManager() {
        return transactionManager;
    }
}
