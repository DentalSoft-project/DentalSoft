package ma.dentalsoft.service.api;

import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.dto.CreneauDisponibleDTO;
import ma.dentalsoft.dto.JourIndisponibleDTO;
import ma.dentalsoft.dto.MedecinOptionDTO;
import ma.dentalsoft.dto.PatientDossierDTO;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.exceptions.DentalSoftException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Contrat métier pour la gestion des rendez-vous et de l'agenda.
 */
public interface RendezVousService {

    RendezVous planifier(RendezVous rdv, Long utilisateurId) throws DentalSoftException;

    List<RendezVousRow> getRendezVousParPeriode(Long medecinId, LocalDate dateDebut, LocalDate dateFin)
            throws DentalSoftException;

    List<RendezVousRow> getRendezVousParPatient(Long dossierId) throws DentalSoftException;

    void changerStatut(Long rdvId, String nouveauStatut) throws DentalSoftException;

    void marquerArrivee(Long rdvId) throws DentalSoftException;

    boolean estJourIndisponible(Long medecinId, LocalDate dateJour) throws DentalSoftException;

    List<LocalDate> getJoursIndisponibles(Long medecinId, int annee, int mois) throws DentalSoftException;

    List<JourIndisponibleDTO> getJoursIndisponiblesDetails(Long medecinId, int annee, int mois)
            throws DentalSoftException;

    RendezVous deplacerRendezVous(Long rdvId, LocalDateTime nouveauDebut, LocalDateTime nouvelleFin)
            throws DentalSoftException;

    List<CreneauDisponibleDTO> getCreneauxDisponibles(Long medecinId, LocalDate date) throws DentalSoftException;

    void ajouterJourIndisponible(Long medecinId, LocalDate dateJour, String motif) throws DentalSoftException;

    void supprimerJourIndisponible(Long jourIndisponibleId) throws DentalSoftException;

    List<MedecinOptionDTO> listerMedecinsActifs() throws DentalSoftException;

    List<PatientDossierDTO> listerPatientsAvecDossier() throws DentalSoftException;
}
