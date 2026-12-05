package ma.dentalsoft.ui.controllers;

import java.awt.Component;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Logger;
import javax.swing.SwingWorker;
import ma.dentalsoft.service.api.UtilisateurService;

/** Exécute les opérations du service utilisateurs hors de l'EDT. */
public final class UtilisateurController {
    private static final Logger LOGGER =
            Logger.getLogger(UtilisateurController.class.getName());

    private final Supplier<UtilisateurService> serviceProvider;

    public UtilisateurController(Supplier<UtilisateurService> serviceProvider) {
        this.serviceProvider = Objects.requireNonNull(serviceProvider, "serviceProvider");
    }

    public <T> void executer(
            Component composant,
            Function<UtilisateurService, T> operation,
            Consumer<T> succes,
            Consumer<Throwable> erreur) {
        Objects.requireNonNull(composant, "composant");
        Objects.requireNonNull(operation, "operation");
        Objects.requireNonNull(succes, "succes");
        Objects.requireNonNull(erreur, "erreur");
        setEnabledRecursif(composant, false);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return operation.apply(serviceProvider.get());
            }

            @Override
            protected void done() {
                setEnabledRecursif(composant, true);
                try {
                    succes.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    LOGGER.warning("Une opération utilisateurs a été interrompue.");
                    erreur.accept(e);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    LOGGER.fine("Une opération utilisateurs a échoué.");
                    erreur.accept(cause);
                }
            }
        }.execute();
    }

    private static void setEnabledRecursif(Component component, boolean enabled) {
        component.setEnabled(enabled);
        if (component instanceof java.awt.Container container) {
            for (Component enfant : container.getComponents()) {
                setEnabledRecursif(enfant, enabled);
            }
        }
    }
}
