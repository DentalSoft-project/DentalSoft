package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.dto.JourIndisponibleDTO;
import ma.dentalsoft.dto.MedecinOptionDTO;
import ma.dentalsoft.dto.PatientDossierDTO;
import ma.dentalsoft.dto.RendezVousRow;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Contrat d'accès aux rendez-vous, agenda et indisponibilités.
 * La connexion est fournie par le service.
 */
public interface RendezVousRepository {

    RendezVous inserer(Connection cn, RendezVous rdv) throws SQLException;

    Optional<RendezVous> trouverParId(Connection cn, Long rdvId) throws SQLException;

    boolean existeConflit(Connection cn, Long medecinId, LocalDateTime debut, LocalDateTime fin) throws SQLException;

    boolean existeConflitExcluantRdv(
            Connection cn, Long medecinId, LocalDateTime debut, LocalDateTime fin, Long rdvExcluId) throws SQLException;

    List<RendezVousRow> rechercherParPeriode(
            Connection cn, Long medecinId, LocalDate dateDebut, LocalDate dateFin) throws SQLException;

    List<RendezVousRow> rechercherParPatient(Connection cn, Long dossierId) throws SQLException;

    void mettreAJourStatut(Connection cn, Long rdvId, String nouveauStatut) throws SQLException;

    void deplacer(
            Connection cn, Long rdvId, LocalDateTime nouveauDebut, LocalDateTime nouvelleFin, Long modifiePar)
            throws SQLException;

    void marquerArrivee(Connection cn, Long rdvId, LocalDateTime arriveeAt) throws SQLException;

    boolean estJourIndisponible(Connection cn, Long medecinId, LocalDate dateJour) throws SQLException;

    List<LocalDate> getJoursIndisponibles(Connection cn, Long medecinId, int annee, int mois) throws SQLException;

    List<JourIndisponibleDTO> getJoursIndisponiblesDetails(
            Connection cn, Long medecinId, int annee, int mois) throws SQLException;

    long assurerAgendaMensuel(
            Connection cn, Long medecinId, int annee, int mois, Long utilisateurId) throws SQLException;

    void insererJourIndisponible(
            Connection cn, long agendaId, LocalDate dateJour, String motif, Long utilisateurId) throws SQLException;

    void supprimerJourIndisponible(Connection cn, Long jourIndisponibleId) throws SQLException;

    List<MedecinOptionDTO> listerMedecinsActifs(Connection cn) throws SQLException;

    default List<MedecinOptionDTO> listerMedecinsActifs(Connection cn, Long cabinetId) throws SQLException {
        return listerMedecinsActifs(cn);
    }

    List<PatientDossierDTO> listerPatientsAvecDossier(Connection cn) throws SQLException;

    default List<PatientDossierDTO> listerPatientsAvecDossier(Connection cn, Long cabinetId) throws SQLException {
        return listerPatientsAvecDossier(cn);
    }
}
