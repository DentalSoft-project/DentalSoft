package ma.dentalsoft.ui.controllers;

import java.awt.Component;
import java.awt.Container;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Logger;
import javax.swing.SwingWorker;
import ma.dentalsoft.service.api.RoleManagementService;

/** Exécute les opérations de gestion des rôles hors de l'EDT. */
public final class RoleManagementController {
    private static final Logger LOGGER =
            Logger.getLogger(RoleManagementController.class.getName());

    private final Supplier<RoleManagementService> serviceProvider;

    public RoleManagementController(Supplier<RoleManagementService> serviceProvider) {
        this.serviceProvider = Objects.requireNonNull(serviceProvider, "serviceProvider");
    }

    public <T> void executer(
            Component composant,
            Function<RoleManagementService, T> operation,
            Consumer<T> succes,
            Consumer<Throwable> erreur) {
        Objects.requireNonNull(composant, "composant");
        Map<Component, Boolean> etats = new IdentityHashMap<>();
        memoriserEtDesactiver(composant, etats);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return operation.apply(serviceProvider.get());
            }

            @Override
            protected void done() {
                restaurerEtats(etats);
                try {
                    succes.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    LOGGER.warning("Une opération de gestion des rôles a été interrompue.");
                    erreur.accept(e);
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    LOGGER.fine("Une opération de gestion des rôles a échoué.");
                    erreur.accept(cause);
                }
            }
        }.execute();
    }

    private static void memoriserEtDesactiver(
            Component component, Map<Component, Boolean> etats) {
        etats.put(component, component.isEnabled());
        component.setEnabled(false);
        if (component instanceof Container container) {
            for (Component enfant : container.getComponents()) {
                memoriserEtDesactiver(enfant, etats);
            }
        }
    }

    private static void restaurerEtats(Map<Component, Boolean> etats) {
        etats.forEach(Component::setEnabled);
    }
}
