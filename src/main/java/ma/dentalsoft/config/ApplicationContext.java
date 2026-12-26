package ma.dentalsoft.config;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Logger;
import ma.dentalsoft.repository.api.DossierMedicalRepository;
import ma.dentalsoft.repository.api.SessionAuditRepository;
import ma.dentalsoft.repository.api.RoleRepo;
import ma.dentalsoft.repository.api.UtilisateurRepo;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcDossierMedicalRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcSessionAuditRepository;
import ma.dentalsoft.service.api.RoleManagementService;
import ma.dentalsoft.service.api.SessionAuditService;
import ma.dentalsoft.service.api.UtilisateurService;
import ma.dentalsoft.service.DossierMedicalService;
import ma.dentalsoft.service.impl.RoleManagementServiceImpl;
import ma.dentalsoft.service.impl.SessionAuditServiceImpl;
import ma.dentalsoft.service.impl.UtilisateurServiceImpl;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.repository.api.CertificatMedicalRepository;
import ma.dentalsoft.repository.api.ConsultationModuleRepository;
import ma.dentalsoft.repository.api.MedicamentRepository;
import ma.dentalsoft.repository.api.OrdonnanceMedicamentRepository;
import ma.dentalsoft.repository.api.OrdonnanceRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcCertificatMedicalRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcConsultationModuleRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcMedicamentRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcOrdonnanceMedicamentRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcOrdonnanceRepository;
import ma.dentalsoft.service.CertificatMedicalService;
import ma.dentalsoft.service.MedicamentService;
import ma.dentalsoft.service.OrdonnanceService;
import ma.dentalsoft.repository.api.RendezVousRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcRendezVousRepository;
import ma.dentalsoft.service.api.RendezVousService;
import ma.dentalsoft.service.impl.RendezVousServiceImpl;
import ma.dentalsoft.repository.api.ActeCatalogueRepository;
import ma.dentalsoft.repository.api.CabinetRepository;
import ma.dentalsoft.repository.api.FactureRepository;
import ma.dentalsoft.repository.api.FileAttenteRepository;
import ma.dentalsoft.repository.api.NotificationRepository;
import ma.dentalsoft.repository.api.PaiementRepository;
import ma.dentalsoft.repository.api.SituationFinanciereRepository;
import ma.dentalsoft.repository.api.StatistiqueRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcActeCatalogueRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcCabinetRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcFactureRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcFileAttenteRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcNotificationRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcPaiementRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcSituationFinanciereRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcStatistiqueRepository;
import ma.dentalsoft.service.api.CabinetService;
import ma.dentalsoft.service.api.ConsultationService;
import ma.dentalsoft.service.api.FactureService;
import ma.dentalsoft.service.api.FileAttenteService;
import ma.dentalsoft.service.api.NotificationService;
import ma.dentalsoft.service.api.PaiementService;
import ma.dentalsoft.service.api.SituationFinanciereService;
import ma.dentalsoft.service.api.StatistiqueService;
import ma.dentalsoft.service.impl.CabinetServiceImpl;
import ma.dentalsoft.service.impl.ConsultationServiceImpl;
import ma.dentalsoft.service.impl.FactureServiceImpl;
import ma.dentalsoft.service.impl.FileAttenteServiceImpl;
import ma.dentalsoft.service.impl.NotificationServiceImpl;
import ma.dentalsoft.service.impl.PaiementServiceImpl;
import ma.dentalsoft.service.impl.SituationFinanciereServiceImpl;
import ma.dentalsoft.service.impl.StatistiqueServiceImpl;

/**
 * Factory + Singleton : crée les composants (repositories, services) à partir des noms de classes
 * écrits dans application.properties, puis les fournit via getBean().
 * Contrairement à la version de départ, toute erreur de configuration arrête le démarrage avec
 * un message clair au lieu de laisser des beans à null.
 */
public final class ApplicationContext {

    private static final Logger LOGGER = Logger.getLogger(ApplicationContext.class.getName());

    /** Ordre de création : un composant ne peut dépendre que de ceux qui le précèdent. */
    private static final List<String> COMPOSANTS = List.of(
            "dao.roleRepo", "dao.utilisateurRepo", "service.authService",
            "dao.patientRepo", "dao.dossierMedicalRepo", "service.patientService",
            "dao.assuranceRepo", "service.assuranceService");

    private static ApplicationContext instance;
    private static boolean shutdownHookInstalled;

    private final Map<Class<?>, Object> beans = new HashMap<>();
    private Connection connection;

    private ApplicationContext() {
        try {
            var props = chargerProprietes();
            connection = JdbcConnectionFactory.createConnection(props);
            beans.put(Connection.class, connection);
            var dossierRepository = new JdbcDossierMedicalRepository();
            var transactionManager = new TransactionManager();
            var dossierService = new DossierMedicalService(dossierRepository, transactionManager);
            beans.put(DossierMedicalRepository.class, dossierRepository);
            beans.put(JdbcDossierMedicalRepository.class, dossierRepository);
            beans.put(TransactionManager.class, transactionManager);
            beans.put(DossierMedicalService.class, dossierService);

            var medicamentRepository = new JdbcMedicamentRepository();
            var ordonnanceMedicamentRepository = new JdbcOrdonnanceMedicamentRepository();
            var ordonnanceRepository = new JdbcOrdonnanceRepository();
            var certificatMedicalRepository = new JdbcCertificatMedicalRepository();
            var consultationRepository = new JdbcConsultationModuleRepository();
            var medicamentService = new MedicamentService(ordonnanceMedicamentRepository, transactionManager);
            var ordonnanceService = new OrdonnanceService(ordonnanceRepository, ordonnanceMedicamentRepository,
                    consultationRepository, transactionManager);
            var certificatMedicalService = new CertificatMedicalService(certificatMedicalRepository,
                    consultationRepository, transactionManager);
            beans.put(MedicamentRepository.class, medicamentRepository);
            beans.put(JdbcMedicamentRepository.class, medicamentRepository);
            beans.put(OrdonnanceMedicamentRepository.class, ordonnanceMedicamentRepository);
            beans.put(JdbcOrdonnanceMedicamentRepository.class, ordonnanceMedicamentRepository);
            beans.put(OrdonnanceRepository.class, ordonnanceRepository);
            beans.put(JdbcOrdonnanceRepository.class, ordonnanceRepository);
            beans.put(CertificatMedicalRepository.class, certificatMedicalRepository);
            beans.put(JdbcCertificatMedicalRepository.class, certificatMedicalRepository);
            beans.put(ConsultationModuleRepository.class, consultationRepository);
            beans.put(JdbcConsultationModuleRepository.class, consultationRepository);
            beans.put(MedicamentService.class, medicamentService);
            beans.put(OrdonnanceService.class, ordonnanceService);
            beans.put(CertificatMedicalService.class, certificatMedicalService);

            var sessionAuditRepository = new JdbcSessionAuditRepository(connection);
            beans.put(SessionAuditRepository.class, sessionAuditRepository);
            beans.put(JdbcSessionAuditRepository.class, sessionAuditRepository);
            var sessionAuditService = new SessionAuditServiceImpl(
                    sessionAuditRepository, SessionManager.getInstance());
            beans.put(SessionAuditService.class, sessionAuditService);
            beans.put(SessionAuditServiceImpl.class, sessionAuditService);

            for (var cle : COMPOSANTS) {
                var nomClasse = props.getProperty(cle);
                if (nomClasse == null || nomClasse.isBlank()) {
                    throw new IllegalStateException("Propriété obligatoire absente : " + cle);
                }
                creer(nomClasse.trim());
            }
            var roleManagementService = new RoleManagementServiceImpl(
                    (RoleRepo) beans.get(RoleRepo.class),
                    (UtilisateurRepo) beans.get(UtilisateurRepo.class),
                    SessionManager.getInstance());
            beans.put(RoleManagementService.class, roleManagementService);
            beans.put(RoleManagementServiceImpl.class, roleManagementService);
            var utilisateurService = new UtilisateurServiceImpl(
                    (UtilisateurRepo) beans.get(UtilisateurRepo.class),
                    (RoleRepo) beans.get(RoleRepo.class),
                    SessionManager.getInstance());
            beans.put(UtilisateurService.class, utilisateurService);
            beans.put(UtilisateurServiceImpl.class, utilisateurService);

            var rendezVousRepository = new JdbcRendezVousRepository();
            var rendezVousService = new RendezVousServiceImpl(rendezVousRepository);
            beans.put(RendezVousRepository.class, rendezVousRepository);
            beans.put(JdbcRendezVousRepository.class, rendezVousRepository);
            beans.put(RendezVousService.class, rendezVousService);
            beans.put(RendezVousServiceImpl.class, rendezVousService);

            var acteCatalogueRepository = new JdbcActeCatalogueRepository();
            var consultationService = new ConsultationServiceImpl(consultationRepository, acteCatalogueRepository);
            beans.put(ActeCatalogueRepository.class, acteCatalogueRepository);
            beans.put(JdbcActeCatalogueRepository.class, acteCatalogueRepository);
            beans.put(ConsultationService.class, consultationService);
            beans.put(ConsultationServiceImpl.class, consultationService);

            var factureRepository = new JdbcFactureRepository();
            var paiementRepository = new JdbcPaiementRepository();
            var statistiqueRepository = new JdbcStatistiqueRepository();
            var sfRepository = new JdbcSituationFinanciereRepository();
            var notificationRepository = new JdbcNotificationRepository();

            var factureService = new FactureServiceImpl(consultationService, factureRepository);
            var paiementService = new PaiementServiceImpl(factureRepository, paiementRepository);
            var statistiqueService = new StatistiqueServiceImpl(statistiqueRepository);
            var sfService = new SituationFinanciereServiceImpl(sfRepository);
            var notificationService = new NotificationServiceImpl(notificationRepository);

            beans.put(FactureRepository.class, factureRepository);
            beans.put(PaiementRepository.class, paiementRepository);
            beans.put(StatistiqueRepository.class, statistiqueRepository);
            beans.put(SituationFinanciereRepository.class, sfRepository);
            beans.put(NotificationRepository.class, notificationRepository);

            beans.put(FactureService.class, factureService);
            beans.put(FactureServiceImpl.class, factureService);
            beans.put(PaiementService.class, paiementService);
            beans.put(PaiementServiceImpl.class, paiementService);
            beans.put(StatistiqueService.class, statistiqueService);
            beans.put(StatistiqueServiceImpl.class, statistiqueService);
            beans.put(SituationFinanciereService.class, sfService);
            beans.put(SituationFinanciereServiceImpl.class, sfService);
            beans.put(NotificationService.class, notificationService);
            beans.put(NotificationServiceImpl.class, notificationService);

            var cabinetRepository = new JdbcCabinetRepository();
            var cabinetService = new CabinetServiceImpl(cabinetRepository);
            beans.put(CabinetRepository.class, cabinetRepository);
            beans.put(JdbcCabinetRepository.class, cabinetRepository);
            beans.put(CabinetService.class, cabinetService);
            beans.put(CabinetServiceImpl.class, cabinetService);

            var fileAttenteRepository = new JdbcFileAttenteRepository();
            var fileAttenteService = new FileAttenteServiceImpl(
                    fileAttenteRepository, cabinetRepository, notificationRepository);
            beans.put(FileAttenteRepository.class, fileAttenteRepository);
            beans.put(JdbcFileAttenteRepository.class, fileAttenteRepository);
            beans.put(FileAttenteService.class, fileAttenteService);
            beans.put(FileAttenteServiceImpl.class, fileAttenteService);
        } catch (IllegalStateException e) {
            fermerConnexion();
            throw e;
        } catch (SQLException e) {
            fermerConnexion();
            throw new IllegalStateException("Connexion à la base de données impossible.", e);
        } catch (ReflectiveOperationException | IOException e) {
            fermerConnexion();
            throw new IllegalStateException("Erreur de configuration de l'application.", e);
        }
    }

    public static synchronized ApplicationContext getInstance() {
        if (instance == null) {
            instance = new ApplicationContext();
            installerShutdownHook();
        }
        return instance;
    }

    public static synchronized ApplicationContext reconnecter() {
        var nouveau = new ApplicationContext();
        var precedent = instance;
        instance = nouveau;
        installerShutdownHook();
        if (precedent != null) {
            precedent.fermerConnexion();
        }
        return nouveau;
    }

    private static void installerShutdownHook() {
        if (!shutdownHookInstalled) {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                synchronized (ApplicationContext.class) {
                    if (instance != null) {
                        instance.fermerConnexion();
                    }
                }
            }));
            shutdownHookInstalled = true;
        }
    }

    public <T> T getBean(Class<T> type) {
        var bean = beans.get(type);
        if (bean == null) {
            throw new IllegalStateException("Aucun composant enregistré pour " + type.getSimpleName());
        }
        return type.cast(bean);
    }

    public DossierMedicalRepository getDossierMedicalRepository() {
        return getBean(DossierMedicalRepository.class);
    }

    public DossierMedicalService getDossierMedicalService() {
        return getBean(DossierMedicalService.class);
    }

    public OrdonnanceMedicamentRepository getOrdonnanceMedicamentRepository() {
        return getBean(OrdonnanceMedicamentRepository.class);
    }

    public OrdonnanceRepository getOrdonnanceRepository() {
        return getBean(OrdonnanceRepository.class);
    }

    public CertificatMedicalRepository getCertificatMedicalRepository() {
        return getBean(CertificatMedicalRepository.class);
    }

    public MedicamentService getMedicamentService() {
        return getBean(MedicamentService.class);
    }

    public OrdonnanceService getOrdonnanceService() {
        return getBean(OrdonnanceService.class);
    }

    public CertificatMedicalService getCertificatMedicalService() {
        return getBean(CertificatMedicalService.class);
    }

    public TransactionManager getTransactionManager() {
        return getBean(TransactionManager.class);
    }

    public RendezVousService getRendezVousService() {
        return getBean(RendezVousService.class);
    }

    private Properties chargerProprietes() throws IOException {
        var loader = Thread.currentThread().getContextClassLoader();
        try (var in = loader.getResourceAsStream("application.properties")) {
            if (in == null) {
                throw new IllegalStateException("Fichier application.properties introuvable.");
            }
            var props = new Properties();
            props.load(in);
            return props;
        }
    }

    /** Instancie la classe avec le premier constructeur dont tous les paramètres sont déjà des beans. */
    private void creer(String nomClasse) throws ReflectiveOperationException {
        var classe = Class.forName(nomClasse);
        for (Constructor<?> constructeur : classe.getConstructors()) {
            var types = constructeur.getParameterTypes();
            var arguments = new Object[types.length];
            var resolu = true;
            for (var i = 0; i < types.length; i++) {
                arguments[i] = beans.get(types[i]);
                if (arguments[i] == null) {
                    resolu = false;
                    break;
                }
            }
            if (resolu) {
                var bean = constructeur.newInstance(arguments);
                beans.put(classe, bean);
                for (var contrat : classe.getInterfaces()) {
                    beans.put(contrat, bean); // on peut demander le bean par son interface
                }
                return;
            }
        }
        throw new IllegalStateException("Aucun constructeur utilisable pour " + nomClasse
                + " (dépendances manquantes ou mauvais ordre dans ApplicationContext).");
    }

    private void fermerConnexion() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            LOGGER.warning("Fermeture de la connexion à la base impossible.");
        }
    }
}
