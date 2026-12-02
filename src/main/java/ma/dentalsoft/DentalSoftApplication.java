package ma.dentalsoft;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.service.api.AssuranceService;
import ma.dentalsoft.service.api.AuthService;
import ma.dentalsoft.service.api.PatientService;
import ma.dentalsoft.service.api.SessionAuditService;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.controllers.LoginController;
import ma.dentalsoft.ui.controllers.PatientController;
import ma.dentalsoft.ui.theme.UiTheme;
import ma.dentalsoft.ui.views.AppFrame;


public class DentalSoftApplication {

    private static final Logger LOGGER = Logger.getLogger(DentalSoftApplication.class.getName());

    public static void main(String[] args) {
        UiTheme.install();

        SwingUtilities.invokeLater(() -> {
            try {
                var contexte = new AtomicReference<ApplicationContext>();
                var controller = new LoginController(
                        () -> {
                            var applicationContext = ApplicationContext.reconnecter();
                            contexte.set(applicationContext);
                            return applicationContext.getBean(AuthService.class);
                        },
                        SessionManager.getInstance(),
                        () -> {
                            var applicationContext = contexte.get();
                            if (applicationContext == null) {
                                throw new IllegalStateException("Le contexte applicatif est indisponible.");
                            }
                            return applicationContext.getBean(SessionAuditService.class);
                        });
                Supplier<PatientController> patientController = () -> {
                    var applicationContext = contexte.get();
                    if (applicationContext == null) {
                        throw new IllegalStateException("Le contexte applicatif est indisponible.");
                    }
                    return new PatientController(
                            applicationContext.getBean(PatientService.class),
                            applicationContext.getBean(AssuranceService.class),
                            SessionManager.getInstance());
                };
                new AppFrame(controller, patientController).setVisible(true);
            } catch (RuntimeException e) {
                LOGGER.log(Level.SEVERE, "Échec du démarrage de l'application.", e);
                JOptionPane.showMessageDialog(null,
                        "Démarrage impossible. Veuillez réessayer.",
                        "DentalSoft", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}