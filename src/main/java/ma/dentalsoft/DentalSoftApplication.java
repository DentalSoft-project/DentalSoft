package ma.dentalsoft;

import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.util.concurrent.atomic.AtomicReference;
import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.service.api.AuthService;
import ma.dentalsoft.service.api.SessionAuditService;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.controllers.LoginController;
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
                new AppFrame(controller).setVisible(true);
            } catch (RuntimeException e) {
                LOGGER.severe("Échec du démarrage de l'application.");
                JOptionPane.showMessageDialog(null,
                        "Démarrage impossible. Veuillez réessayer.",
                        "DentalSoft", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}