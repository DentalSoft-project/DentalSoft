package ma.dentalsoft.service.api;

import ma.dentalsoft.dto.SituationFinanciereDTO;
import ma.dentalsoft.exceptions.DentalSoftException;

import java.util.List;

public interface SituationFinanciereService {

    /** Retourne la situation financière d'un dossier médical. */
    SituationFinanciereDTO obtenirParDossier(Long dossierId) throws DentalSoftException;

    /** Liste toutes les situations financières, des plus endettées aux soldées. */
    List<SituationFinanciereDTO> listerSituationsFinancieres() throws DentalSoftException;

    /** Réinitialise les agrégats d'une situation financière à zéro (réservé au Médecin, F11.8). */
    SituationFinanciereDTO reinitialiserSituationFinanciere(Long sfId) throws DentalSoftException;
}
