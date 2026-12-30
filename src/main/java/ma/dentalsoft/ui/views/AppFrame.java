package ma.dentalsoft.ui.views;

import java.awt.AWTEvent;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.AWTEventListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.util.function.Supplier;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.Timer;
import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.controllers.AgendaController;
import ma.dentalsoft.ui.controllers.CaisseController;
import ma.dentalsoft.ui.controllers.FactureController;
import ma.dentalsoft.ui.controllers.IndisponibiliteController;
import ma.dentalsoft.ui.controllers.LoginController;
import ma.dentalsoft.ui.controllers.NotificationController;
import ma.dentalsoft.ui.controllers.PatientController;
import ma.dentalsoft.ui.controllers.RendezVousController;
import ma.dentalsoft.ui.controllers.StatistiqueController;
import ma.dentalsoft.ui.controllers.UtilisateurController;
import ma.dentalsoft.service.api.FactureService;
import ma.dentalsoft.service.api.NotificationService;
import ma.dentalsoft.service.api.PaiementService;
import ma.dentalsoft.service.api.RendezVousService;
import ma.dentalsoft.service.api.StatistiqueService;
import ma.dentalsoft.service.api.UtilisateurService;
import ma.dentalsoft.ui.controllers.RoleManagementController;
import ma.dentalsoft.service.api.RoleManagementService;
import ma.dentalsoft.ui.controllers.SessionAuditController;
import ma.dentalsoft.service.api.SessionAuditService;

/** Fenêtre unique de l'application : alterne entre l'écran de connexion et l'écran principal. */
public class AppFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int INTERVALLE_VERIFICATION_MS = 1000;

    private final LoginController controller;
    private final SessionManager session;
    private final Supplier<PatientController> patientControllerProvider;
    private final Timer minuterieExpiration;
    private final AWTEventListener ecouteurActivite = this::activiteDetectee;
    private boolean sessionSurveillee;

    public AppFrame(
            LoginController controller, Supplier<PatientController> patientControllerProvider) {
        super("DentalSoft");
        this.controller = controller;
        this.session = controller.getSession();
        this.patientControllerProvider = patientControllerProvider;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        java.awt.Rectangle maxBounds = java.awt.GraphicsEnvironment
                .getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int largeur = Math.min(1260, Math.max(880, maxBounds.width - 24));
        int hauteur = Math.min(800, Math.max(580, maxBounds.height - 24));
        setMinimumSize(new java.awt.Dimension(860, 560));
        setSize(largeur, hauteur);
        setLocationRelativeTo(null);
        if (maxBounds.width <= 1440 || maxBounds.height <= 860) {
            setExtendedState(getExtendedState() | MAXIMIZED_BOTH);
        }
        Toolkit.getDefaultToolkit().addAWTEventListener(ecouteurActivite,
                AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK
                        | AWTEvent.MOUSE_WHEEL_EVENT_MASK | AWTEvent.KEY_EVENT_MASK);
        minuterieExpiration = new Timer(INTERVALLE_VERIFICATION_MS, e -> verifierExpiration());
        minuterieExpiration.start();
        afficherConnexion();
    }

    private void afficherConnexion() {
        afficherConnexion(null);
    }

    private void afficherConnexion(String message) {
        afficher(new LoginPanel(controller, this::afficherPrincipal, message));
    }

    private void afficherPrincipal() {
        sessionSurveillee = true;
        var utilisateurController = new UtilisateurController(
                () -> ApplicationContext.getInstance().getBean(UtilisateurService.class));
        var roleManagementController = new RoleManagementController(
                () -> ApplicationContext.getInstance().getBean(RoleManagementService.class));
        var sessionAuditController = new SessionAuditController(
                () -> ApplicationContext.getInstance().getBean(SessionAuditService.class));
        var patientController = patientControllerProvider.get();
        Supplier<RendezVousService> rendezVousServiceProvider =
                () -> ApplicationContext.getInstance().getBean(RendezVousService.class);
        var rendezVousController = new RendezVousController(rendezVousServiceProvider);
        var agendaController = new AgendaController(rendezVousServiceProvider);
        var indisponibiliteController = new IndisponibiliteController(rendezVousServiceProvider);
        var ctx = ApplicationContext.getInstance();
        var factureService = ctx.getBean(FactureService.class);
        var paiementService = ctx.getBean(PaiementService.class);
        var statistiqueService = ctx.getBean(StatistiqueService.class);
        var notificationService = ctx.getBean(NotificationService.class);
        var factureController = new FactureController(factureService);
        var caisseController = new CaisseController(factureService, paiementService, statistiqueService);
        var statistiqueController = new StatistiqueController(statistiqueService);
        var notificationController = new NotificationController(notificationService);
        afficher(new MainPanel(controller.getSession(),
                () -> terminerSession(false), utilisateurController,
                roleManagementController, sessionAuditController, patientController,
                rendezVousController, agendaController, indisponibiliteController,
                factureController, caisseController, statistiqueController, notificationController));
    }

    private void activiteDetectee(AWTEvent evenement) {
        if (sessionSurveillee && estEvenementActivite(evenement)) {
            if (session.estValide()) {
                session.toucher();
                controller.enregistrerActivite();
            } else {
                terminerSession(true);
            }
        }
    }

    private boolean estEvenementActivite(AWTEvent evenement) {
        return evenement instanceof MouseEvent || evenement instanceof MouseWheelEvent
                || evenement instanceof KeyEvent;
    }

    private void verifierExpiration() {
        if (sessionSurveillee && !session.estValide()) {
            terminerSession(true);
        }
    }

    private void terminerSession(boolean expiree) {
        sessionSurveillee = false;
        fermerFenêtresProtegees();
        controller.deconnecter(expiree,
                () -> afficherConnexion(expiree ? "Session expirée" : null));
    }

    private void fermerFenêtresProtegees() {
        for (var fenetre : Window.getWindows()) {
            if (fenetre != this) {
                fenetre.dispose();
            }
        }
    }

    private void afficher(JComponent panneau) {
        setContentPane(panneau);
        revalidate();
        repaint();
    }

    @Override
    public void dispose() {
        minuterieExpiration.stop();
        Toolkit.getDefaultToolkit().removeAWTEventListener(ecouteurActivite);
        super.dispose();
    }
}
