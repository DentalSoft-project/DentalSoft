package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.domain.Antecedent;
import ma.dentalsoft.service.api.AntecedentService;

import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M2 : gestion du référentiel des antécédents médicaux. */
public class AntecedentController {

    private final AntecedentService service;

    public AntecedentController(AntecedentService service) {
        this.service = Objects.requireNonNull(service, "service est obligatoire");
    }

    public List<Antecedent> lister() {
        return service.lister();
    }

    public void ajouter(Antecedent antecedent, Long userId) {
        service.ajouter(antecedent, userId);
    }

    public void modifier(Antecedent antecedent, Long userId) {
        service.modifier(antecedent, userId);
    }

    public void supprimer(Long id, Long userId) {
        service.supprimer(id, userId);
    }
}
