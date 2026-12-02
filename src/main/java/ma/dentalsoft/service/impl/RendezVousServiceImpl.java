package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.RendezVousRepository;
import ma.dentalsoft.service.api.RendezVousService;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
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