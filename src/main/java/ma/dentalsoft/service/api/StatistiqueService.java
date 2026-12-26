package ma.dentalsoft.service.api;

import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.exceptions.DentalSoftException;

import java.time.LocalDate;

public interface StatistiqueService {

    /**
     * Calcule la synthèse financière et les indicateurs du tableau de bord sur [dateDebut, dateFin].
     */
    StatistiqueDTO obtenirStatistiques(LocalDate dateDebut, LocalDate dateFin) throws DentalSoftException;

    /** Raccourci pour le tableau de bord du jour courant. */
    StatistiqueDTO obtenirTableauDeBordDuJour() throws DentalSoftException;
}
