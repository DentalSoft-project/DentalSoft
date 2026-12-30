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
        synchroniserFuseauHoraireWindows();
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

    /**
     * Sur Windows, Java mappe "Morocco Standard Time" sur Africa/Casablanca (+01:00)
     * même lorsque l'horloge Windows utilise ActiveTimeBias = 0 (UTC+00:00), ce qui
     * décale Java d'une heure (et bascule au lendemain après 23h00).
     * Cette méthode aligne automatiquement TimeZone.getDefault() sur le décalage réel de Windows.
     */
    private static void synchroniserFuseauHoraireWindows() {
        String os = System.getProperty("os.name", "");
        if (!os.toLowerCase(java.util.Locale.ROOT).contains("win")) {
            return;
        }
        try {
            Process p = new ProcessBuilder(
                    "reg", "query",
                    "HKLM\\SYSTEM\\CurrentControlSet\\Control\\TimeZoneInformation",
                    "/v", "ActiveTimeBias")
                    .redirectErrorStream(true)
                    .start();
            String output = new String(p.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            if (!p.waitFor(2, java.util.concurrent.TimeUnit.SECONDS) || p.exitValue() != 0) {
                return;
            }
            var matcher = java.util.regex.Pattern.compile("ActiveTimeBias\\s+REG_DWORD\\s+0x([0-9a-fA-F]+)")
                    .matcher(output);
            if (!matcher.find()) {
                return;
            }
            int biasMinutes = (int) Long.parseLong(matcher.group(1), 16);
            int windowsOffsetSeconds = -biasMinutes * 60;
            int javaOffsetSeconds = java.time.ZoneId.systemDefault()
                    .getRules()
                    .getOffset(java.time.Instant.now())
                    .getTotalSeconds();
            if (windowsOffsetSeconds != javaOffsetSeconds) {
                java.time.ZoneOffset offset = java.time.ZoneOffset.ofTotalSeconds(windowsOffsetSeconds);
                String tzId = windowsOffsetSeconds == 0 ? "UTC" : "GMT" + offset.getId();
                java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone(tzId));
            }
        } catch (Exception ignored) {
            // Conserver le fuseau JVM par défaut en cas d'indisponibilité de reg.exe
        }
    }
}