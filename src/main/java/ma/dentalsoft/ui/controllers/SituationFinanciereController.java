package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.SituationFinanciereDTO;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.api.SituationFinanciereService;
import ma.dentalsoft.service.impl.SituationFinanciereServiceImpl;

import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M6 : consultation et réinitialisation des situations financières. */
public class SituationFinanciereController {

    private final SituationFinanciereService sfService;

    public SituationFinanciereController() {
        this(new SituationFinanciereServiceImpl());
    }

    public SituationFinanciereController(SituationFinanciereService sfService) {
        this.sfService = Objects.requireNonNull(sfService, "sfService est obligatoire");
    }

    public SituationFinanciereDTO obtenirParDossier(Long dossierId) throws DentalSoftException {
        return sfService.obtenirParDossier(dossierId);
    }

    public List<SituationFinanciereDTO> listerSituationsFinancieres() throws DentalSoftException {
        return sfService.listerSituationsFinancieres();
    }

    public SituationFinanciereDTO reinitialiserSituationFinanciere(Long sfId) throws DentalSoftException {
        return sfService.reinitialiserSituationFinanciere(sfId);
    }
}
