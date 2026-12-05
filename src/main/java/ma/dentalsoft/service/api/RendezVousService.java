package ma.dentalsoft.service.api;

import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.dto.CreneauDisponibleDTO;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.exceptions.DentalSoftException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Contrat métier pour la gestion des rendez-vous et de l'agenda.
 */
public interface RendezVousService {

    /**
     * Planifie un nouveau RDV.
     * Vérifie que la date est valide, que le jour n'est pas indisponible,
     * et qu'il n'y a pas de conflit avec un autre RDV du même médecin.
     */
    RendezVous planifier(RendezVous rdv, Long utilisateurId) throws DentalSoftException;

    /**
     * Récupère les RDV d'un médecin pour une période donnée.
     */
    List<RendezVousRow> getRendezVousParPeriode(Long medecinId, LocalDate dateDebut, LocalDate dateFin) throws DentalSoftException;

    /**
     * Récupère l'historique des RDV d'un patient.
     */
    List<RendezVousRow> getRendezVousParPatient(Long dossierId) throws DentalSoftException;

    /**
     * Change le statut d'un RDV (CONFIRME, ANNULE, etc.).
     */
    void changerStatut(Long rdvId, String nouveauStatut) throws DentalSoftException;

    /**
     * Marque l'arrivée du patient au cabinet.
     */
    void marquerArrivee(Long rdvId) throws DentalSoftException;

    /**
     * Vérifie si un jour est indisponible pour un médecin.
     */
    boolean estJourIndisponible(Long medecinId, LocalDate dateJour) throws DentalSoftException;

    /**
     * Récupère les jours indisponibles d'un médecin pour un mois.
     */
    List<LocalDate> getJoursIndisponibles(Long medecinId, int annee, int mois) throws DentalSoftException;

    /**
     * Déplace un RDV existant vers un nouveau créneau.
     * Vérifie les conflits et l'indisponibilité du médecin.
     */
    RendezVous deplacerRendezVous(Long rdvId, LocalDateTime nouveauDebut, LocalDateTime nouvelleFin) throws DentalSoftException;

    /**
     * Récupère la liste des créneaux disponibles pour un médecin à une date donnée.
     * Un créneau est considéré comme disponible s'il n'y a pas de RDV et si le jour n'est pas indisponible.
     */
    List<CreneauDisponibleDTO> getCreneauxDisponibles(Long medecinId, LocalDate date) throws DentalSoftException;

    /**
     * Ajoute un jour d'indisponibilité pour un médecin.
     */
    void ajouterJourIndisponible(Long medecinId, LocalDate dateJour, String motif) throws DentalSoftException;

    /**
     * Supprime un jour d'indisponibilité.
     */
    void supprimerJourIndisponible(Long jourIndisponibleId) throws DentalSoftException;
}