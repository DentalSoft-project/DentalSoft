package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.domain.Sauvegarde;
import ma.dentalsoft.service.api.SauvegardeService;

import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M2 : déclenchement et historique des sauvegardes de base de données. */
public class SauvegardeController {

    private final SauvegardeService service;

    public SauvegardeController(SauvegardeService service) {
        this.service = Objects.requireNonNull(service, "service est obligatoire");
    }

    public Sauvegarde creer(Long userId) {
        return service.creer(userId);
    }

    public List<Sauvegarde> lister() {
        return service.lister();
    }
}
