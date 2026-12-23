package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.domain.Antecedent;
import ma.dentalsoft.domain.Assurance;
import ma.dentalsoft.domain.Medicament;
import ma.dentalsoft.service.api.ActeService;
import ma.dentalsoft.service.api.AntecedentService;
import ma.dentalsoft.service.api.AssuranceService;
import ma.dentalsoft.service.api.MedicamentService;

import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M2 : façade unifiée pour les référentiels du cabinet. */
public class ReferentielController {

    private final ActeService acteService;
    private final AntecedentService antecedentService;
    private final AssuranceService assuranceService;
    private final MedicamentService medicamentService;

    public ReferentielController(
            ActeService acteService,
            AntecedentService antecedentService,
            AssuranceService assuranceService,
            MedicamentService medicamentService) {
        this.acteService = Objects.requireNonNull(acteService, "acteService est obligatoire");
        this.antecedentService = Objects.requireNonNull(antecedentService, "antecedentService est obligatoire");
        this.assuranceService = Objects.requireNonNull(assuranceService, "assuranceService est obligatoire");
        this.medicamentService = Objects.requireNonNull(medicamentService, "medicamentService est obligatoire");
    }

    public List<Acte> listerActes() {
        return acteService.lister();
    }

    public List<Antecedent> listerAntecedents() {
        return antecedentService.lister();
    }

    public List<Assurance> listerAssurances() {
        return assuranceService.lister();
    }

    public List<Medicament> listerMedicaments() {
        return medicamentService.lister();
    }
}
