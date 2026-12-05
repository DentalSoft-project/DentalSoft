package ma.dentalsoft.ui.controllers;

import java.util.concurrent.ExecutionException;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.logging.Logger;
import javax.swing.SwingWorker;
import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.service.api.AuthService;
import ma.dentalsoft.service.api.SessionAuditService;
import ma.dentalsoft.session.SessionManager;

/** Contrôleur Swing : fait le lien entre l'écran de connexion, le service et la session. */
public class LoginController {

    private static final Logger LOGGER = Logger.getLogger(LoginController.class.getName());

    private final Supplier<AuthService> authServiceProvider;
    private final Supplier<SessionAuditService> sessionAuditServiceProvider;
    private final SessionManager session;
    private SessionAuditService sessionAuditService;
    private Long idSessionPersistee;
    private Long utilisateurId;
    private long derniereActivitePersistee;

    public LoginController(AuthService authService, SessionManager session) {
        this(() -> authService, session,
                () -> ApplicationContext.getInstance().getBean(SessionAuditService.class));
    }

    public LoginController(Supplier<AuthService> authServiceProvider, SessionManager session) {
        this(authServiceProvider, session,
                () -> ApplicationContext.getInstance().getBean(SessionAuditService.class));
    }

    public LoginController(
            Supplier<AuthService> authServiceProvider,
            SessionManager session,
            Supplier<SessionAuditService> sessionAuditServiceProvider) {
        this.authServiceProvider = Objects.requireNonNull(authServiceProvider);
        this.session = Objects.requireNonNull(session);
        this.sessionAuditServiceProvider = Objects.requireNonNull(sessionAuditServiceProvider);
    }

    /** Authentifie puis enregistre la session avant de l'ouvrir dans l'application. */
    public Utilisateur connecter(String login, String motDePasse) {
        var utilisateur = authServiceProvider.get().login(login, motDePasse);
        var audit = sessionAuditServiceProvider.get();
        var idSession = audit.ouvrirSession(utilisateur.getIdUtilisateur());
        try {
            session.ouvrir(utilisateur);
        } catch (RuntimeException e) {
            audit.deconnecter(idSession, utilisateur.getIdUtilisateur(), true);
            throw e;
        }
        sessionAuditService = audit;
        idSessionPersistee = idSession;
        utilisateurId = utilisateur.getIdUtilisateur();
        derniereActivitePersistee = System.nanoTime();
        return utilisateur;
    }

    public void deconnecter() {
        deconnecter(false);
    }

    public void deconnecter(boolean expiree) {
        deconnecter(expiree, () -> { });
    }

    public void deconnecter(boolean expiree, Runnable apresDeconnexion) {
        Objects.requireNonNull(apresDeconnexion, "apresDeconnexion");
        var audit = sessionAuditService;
        var idSession = idSessionPersistee;
        var idUtilisateur = utilisateurId;
        sessionAuditService = null;
        idSessionPersistee = null;
        utilisateurId = null;
        session.fermer();
        if (audit != null && idSession != null && idUtilisateur != null) {
            new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() {
                    audit.deconnecter(idSession, idUtilisateur, expiree);
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        LOGGER.warning("L'enregistrement de la déconnexion a été interrompu.");
                    } catch (ExecutionException e) {
                        LOGGER.warning("Impossible d'enregistrer la déconnexion.");
                    } finally {
                        apresDeconnexion.run();
                    }
                }
            }.execute();
        } else {
            apresDeconnexion.run();
        }
    }

    /** Persiste au plus une fois par minute l'activité détectée par AppFrame. */
    public void enregistrerActivite() {
        var audit = sessionAuditService;
        var idSession = idSessionPersistee;
        var idUtilisateur = utilisateurId;
        long maintenant = System.nanoTime();
        if (audit == null || idSession == null || idUtilisateur == null
                || maintenant - derniereActivitePersistee < 60_000_000_000L) {
            return;
        }
        derniereActivitePersistee = maintenant;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                audit.enregistrerActivite(idSession, idUtilisateur);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    LOGGER.warning("L'enregistrement de l'activité a été interrompu.");
                } catch (ExecutionException e) {
                    LOGGER.warning("Impossible d'enregistrer l'activité de la session.");
                }
            }
        }.execute();
    }

    public SessionManager getSession() {
        return session;
    }
}
