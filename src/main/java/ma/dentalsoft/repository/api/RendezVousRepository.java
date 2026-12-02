package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.dto.RendezVousRow;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Contrat d'accès aux rendez-vous, agenda et indisponibilités.
 * La connexion est fournie par le service.
 */
public interface RendezVousRepository {

    // --- Gestion des RDV ---

    /**
     * Insère un nouveau RDV. Vérifie les conflits avant insertion (dans le service).
     */
    RendezVous inserer(Connection cn, RendezVous rdv) throws SQLException;

    /**
     * Vérifie s'il existe un RDV qui chevauche le créneau [debut, fin] pour un médecin.
     * Un chevauchement existe si : (debut1 < fin2) ET (debut2 < fin1).
     */
    boolean existeConflit(Connection cn, Long medecinId, LocalDateTime debut, LocalDateTime fin) throws SQLException;

    /**
     * Récupère la liste des RDV d'un médecin pour une période donnée.
     */
    List<RendezVousRow> rechercherParPeriode(Connection cn, Long medecinId, LocalDate dateDebut, LocalDate dateFin) throws SQLException;

    /**
     * Récupère la liste des RDV d'un patient (pour son historique).
     */
    List<RendezVousRow> rechercherParPatient(Connection cn, Long dossierId) throws SQLException;

    /**
     * Met à jour le statut d'un RDV (confirmer, annuler, etc.).
     */
    void mettreAJourStatut(Connection cn, Long rdvId, String nouveauStatut) throws SQLException;

    /**
     * Marque l'arrivée d'un patient (arrivee_at = maintenant).
     */
    void marquerArrivee(Connection cn, Long rdvId, LocalDateTime arriveeAt) throws SQLException;

    // --- Gestion de l'agenda ---

    /**
     * Vérifie si un jour est marqué comme indisponible pour un médecin.
     */
    boolean estJourIndisponible(Connection cn, Long medecinId, LocalDate dateJour) throws SQLException;

    /**
     * Récupère la liste des jours indisponibles d'un médecin pour un mois donné.
     */
    List<LocalDate> getJoursIndisponibles(Connection cn, Long medecinId, int annee, int mois) throws SQLException;
}