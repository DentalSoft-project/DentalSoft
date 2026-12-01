package ma.dentalsoft.service.api;

import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.exceptions.DentalSoftException;

import java.time.LocalDate;

public interface StatistiqueService {

    /**
     * Calcule la synthèse financière et les indicateurs du tableau de bord sur [dateDebut, dateFin].
     * Conformément à la matrice §1.4.1, {@code totalCharges} et {@code solde} sont renseignés pour le
     * Médecin uniquement (null pour la Secrétaire).
     */
    StatistiqueDTO obtenirStatistiques(LocalDate dateDebut, LocalDate dateFin) throws DentalSoftException;

    /** Raccourci pour le tableau de bord du jour courant. */
    StatistiqueDTO obtenirTableauDeBordDuJour() throws DentalSoftException;
}
