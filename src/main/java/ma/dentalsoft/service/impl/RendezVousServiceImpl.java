package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.dto.CreneauDisponibleDTO;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.RendezVousRepository;
import ma.dentalsoft.service.api.RendezVousService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class RendezVousServiceImpl implements RendezVousService {

    private final RendezVousRepository repository;

    public RendezVousServiceImpl(RendezVousRepository repository) {
        this.repository = repository;
    }

    @Override
    public RendezVous planifier(RendezVous rdv, Long utilisateurId) throws DentalSoftException {
        valider(rdv);

        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            cn.setAutoCommit(false);
            try {
                // 1. Vérifier que le jour n'est pas indisponible
                if (repository.estJourIndisponible(cn, rdv.getMedecinId(), rdv.getDebut().toLocalDate())) {
                    throw new ValidationException("Le médecin est indisponible ce jour-là.");
                }

                // 2. Vérifier qu'il n'y a pas de conflit de créneau
                if (repository.existeConflit(cn, rdv.getMedecinId(), rdv.getDebut(), rdv.getFin())) {
                    throw new ValidationException("Ce créneau est déjà occupé pour ce médecin.");
                }

                // 3. Définir le statut par défaut et insérer
                if (rdv.getStatut() == null) {
                    rdv.setStatut("PLANIFIE");
                }
                rdv.setCreePar(utilisateurId);
                repository.inserer(cn, rdv);

                cn.commit();
                return rdv;

            } catch (SQLException e) {
                annuler(cn);
                throw new DatabaseException("Erreur lors de la planification du RDV.", e);
            } catch (DentalSoftException e) {
                annuler(cn);
                throw e;
            } finally {
                restaurerAutoCommit(cn);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connexion à la base impossible.", e);
        }
    }

    @Override
    public List<RendezVousRow> getRendezVousParPeriode(Long medecinId, LocalDate dateDebut, LocalDate dateFin) throws DentalSoftException {
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            return repository.rechercherParPeriode(cn, medecinId, dateDebut, dateFin);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors de la recherche des RDV.", e);
        }
    }

    @Override
    public List<RendezVousRow> getRendezVousParPatient(Long dossierId) throws DentalSoftException {
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            return repository.rechercherParPatient(cn, dossierId);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors de la recherche des RDV du patient.", e);
        }
    }

    @Override
    public void changerStatut(Long rdvId, String nouveauStatut) throws DentalSoftException {
        if (nouveauStatut == null || nouveauStatut.isBlank()) {
            throw new ValidationException("Le statut est obligatoire.");
        }
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            repository.mettreAJourStatut(cn, rdvId, nouveauStatut);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors du changement de statut.", e);
        }
    }

    @Override
    public void marquerArrivee(Long rdvId) throws DentalSoftException {
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            repository.marquerArrivee(cn, rdvId, LocalDateTime.now());
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors du marquage d'arrivée.", e);
        }
    }

    @Override
    public boolean estJourIndisponible(Long medecinId, LocalDate dateJour) throws DentalSoftException {
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            return repository.estJourIndisponible(cn, medecinId, dateJour);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors de la vérification d'indisponibilité.", e);
        }
    }

    @Override
    public List<LocalDate> getJoursIndisponibles(Long medecinId, int annee, int mois) throws DentalSoftException {
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            return repository.getJoursIndisponibles(cn, medecinId, annee, mois);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors de la récupération des jours indisponibles.", e);
        }
    }

    // --- NOUVELLES MÉTHODES (M4) ---

    @Override
    public RendezVous deplacerRendezVous(Long rdvId, LocalDateTime nouveauDebut, LocalDateTime nouvelleFin) throws DentalSoftException {
        if (nouveauDebut == null || nouvelleFin == null) {
            throw new ValidationException("Les dates de début et de fin sont obligatoires.");
        }
        if (!nouveauDebut.isBefore(nouvelleFin)) {
            throw new ValidationException("La date de début doit être avant la date de fin.");
        }
        if (nouveauDebut.isBefore(LocalDateTime.now())) {
            throw new ValidationException("Impossible de déplacer un RDV dans le passé.");
        }

        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            cn.setAutoCommit(false);
            try {
                // Pour être propre, il faudrait récupérer le RDV existant pour connaître le medecinId
                // On suppose que le contrôleur a déjà vérifié les conflits, mais on peut quand même vérifier
                // TODO: Ajouter une méthode findById dans RendezVousRepository

                String sql = "UPDATE rdv SET debut = ?, fin = ?, date_derniere_modification = CURRENT_TIMESTAMP WHERE id = ?";
                try (PreparedStatement ps = cn.prepareStatement(sql)) {
                    ps.setTimestamp(1, Timestamp.valueOf(nouveauDebut));
                    ps.setTimestamp(2, Timestamp.valueOf(nouvelleFin));
                    ps.setLong(3, rdvId);
                    int rows = ps.executeUpdate();
                    if (rows != 1) {
                        throw new SQLException("RDV non trouvé.");
                    }
                }
                cn.commit();

                RendezVous rdv = new RendezVous();
                rdv.setId(rdvId);
                rdv.setDebut(nouveauDebut);
                rdv.setFin(nouvelleFin);
                return rdv;

            } catch (SQLException e) {
                annuler(cn);
                throw new DatabaseException("Erreur lors du déplacement du RDV.", e);
            } finally {
                restaurerAutoCommit(cn);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connexion à la base impossible.", e);
        }
    }

    @Override
    public List<CreneauDisponibleDTO> getCreneauxDisponibles(Long medecinId, LocalDate date) throws DentalSoftException {
        List<CreneauDisponibleDTO> creneaux = new ArrayList<>();

        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            // 1. Vérifier si le jour est indisponible
            if (repository.estJourIndisponible(cn, medecinId, date)) {
                return creneaux; // Jour bloqué, aucun créneau
            }

            // 2. Récupérer les RDV existants pour cette journée
            List<RendezVousRow> rdvExistants = repository.rechercherParPeriode(cn, medecinId, date, date);

            // 3. Générer les créneaux de 08:00 à 18:00 par pas de 30 min
            LocalTime heureDebut = LocalTime.of(8, 0);
            LocalTime heureFin = LocalTime.of(18, 0);

            while (heureDebut.isBefore(heureFin)) {
                LocalDateTime debutCreneau = LocalDateTime.of(date, heureDebut);
                LocalDateTime finCreneau = debutCreneau.plusMinutes(30);

                // Vérifier si ce créneau chevauche un RDV existant
                boolean estOccupe = false;
                for (RendezVousRow rdv : rdvExistants) {
                    if (debutCreneau.isBefore(rdv.getFin()) && finCreneau.isAfter(rdv.getDebut())) {
                        estOccupe = true;
                        break;
                    }
                }

                if (!estOccupe) {
                    creneaux.add(new CreneauDisponibleDTO(debutCreneau, finCreneau));
                }
                heureDebut = heureDebut.plusMinutes(30);
            }
            return creneaux;
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors du calcul des créneaux disponibles.", e);
        }
    }

    @Override
    public void ajouterJourIndisponible(Long medecinId, LocalDate dateJour, String motif) throws DentalSoftException {
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            int annee = dateJour.getYear();
            int mois = dateJour.getMonthValue();

            String sql = "INSERT INTO jour_indisponible (agenda_id, date_jour, motif, cree_par) " +
                    "SELECT a.id, ?, ?, 1 FROM agenda_mensuel a " +
                    "WHERE a.medecin_id = ? AND a.annee = ? AND a.mois = ?";
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                ps.setDate(1, java.sql.Date.valueOf(dateJour));
                ps.setString(2, motif);
                ps.setLong(3, medecinId);
                ps.setInt(4, annee);
                ps.setInt(5, mois);
                int rows = ps.executeUpdate();
                if (rows == 0) {
                    throw new ValidationException("Aucun agenda trouvé pour ce médecin à cette période. Créez l'agenda d'abord.");
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors de l'ajout du jour indisponible.", e);
        }
    }

    @Override
    public void supprimerJourIndisponible(Long jourIndisponibleId) throws DentalSoftException {
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            String sql = "DELETE FROM jour_indisponible WHERE id = ?";
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                ps.setLong(1, jourIndisponibleId);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors de la suppression du jour indisponible.", e);
        }
    }

    // --- Validation métier ---

    private void valider(RendezVous rdv) throws ValidationException {
        if (rdv == null) throw new ValidationException("Le RDV est obligatoire.");
        if (rdv.getDossierId() == null) throw new ValidationException("Le dossier patient est obligatoire.");
        if (rdv.getMedecinId() == null) throw new ValidationException("Le médecin est obligatoire.");
        if (rdv.getDebut() == null) throw new ValidationException("La date de début est obligatoire.");
        if (rdv.getFin() == null) throw new ValidationException("La date de fin est obligatoire.");
        if (!rdv.getDebut().isBefore(rdv.getFin())) {
            throw new ValidationException("La date de début doit être avant la date de fin.");
        }
        if (rdv.getDebut().isBefore(LocalDateTime.now())) {
            throw new ValidationException("Impossible de planifier un RDV dans le passé.");
        }
    }

    private static void annuler(Connection cn) {
        try { cn.rollback(); } catch (SQLException ignored) {}
    }

    private static void restaurerAutoCommit(Connection cn) {
        try { cn.setAutoCommit(true); } catch (SQLException ignored) {}
    }
}