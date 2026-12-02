package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.api.StatistiqueService;
import ma.dentalsoft.service.impl.StatistiqueServiceImpl;

import java.time.LocalDate;
import java.util.Objects;

/** Contrôleur Swing M6 : indicateurs de caisse et tableau de bord via {@link StatistiqueService}. */
public class StatistiqueController {

    private final StatistiqueService statistiqueService;

    public StatistiqueController() {
        this(new StatistiqueServiceImpl());
    }

    public StatistiqueController(StatistiqueService statistiqueService) {
        this.statistiqueService = Objects.requireNonNull(statistiqueService, "statistiqueService est obligatoire");
    }

    public StatistiqueDTO obtenirStatistiques(LocalDate dateDebut, LocalDate dateFin) throws DentalSoftException {
        return statistiqueService.obtenirStatistiques(dateDebut, dateFin);
    }

    public StatistiqueDTO obtenirTableauDeBordDuJour() throws DentalSoftException {
        return statistiqueService.obtenirTableauDeBordDuJour();
    }
}
