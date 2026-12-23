package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.Assurance;
import ma.dentalsoft.dto.AssuranceDTO;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.api.AssuranceService;

import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M2 : gestion du référentiel des assurances / mutuelles. */
public class AssuranceController {

    private final AssuranceService service;

    public AssuranceController() {
        this(ApplicationContext.getInstance().getBean(AssuranceService.class));
    }

    public AssuranceController(AssuranceService service) {
        this.service = Objects.requireNonNull(service, "service est obligatoire");
    }

    public List<AssuranceDTO> listerAssurances() throws DentalSoftException {
        return service.listerAssurances();
    }

    public List<Assurance> lister() {
        return service.lister();
    }

    public void ajouter(Assurance assurance, Long userId) {
        service.ajouter(assurance, userId);
    }

    public void modifier(Assurance assurance, Long userId) {
        service.modifier(assurance, userId);
    }

    public void supprimer(Long id, Long userId) {
        service.supprimer(id, userId);
    }
}
