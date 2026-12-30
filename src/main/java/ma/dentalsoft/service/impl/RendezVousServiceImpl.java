package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.CreneauDisponibleDTO;
import ma.dentalsoft.dto.JourIndisponibleDTO;
import ma.dentalsoft.dto.MedecinOptionDTO;
import ma.dentalsoft.dto.PatientDossierDTO;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.RendezVousRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcRendezVousRepository;
import ma.dentalsoft.service.api.RendezVousService;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.AccesRefuseException;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class RendezVousServiceImpl implements RendezVousService {

    private static final Set<String> STATUTS_AUTORISES = Set.of(
            "PLANIFIE", "CONFIRME", "EN_ATTENTE", "APPELE", "EN_CONSULTATION",
            "ATTENTE_PAIEMENT", "CLOTURE", "ANNULE", "TERMINE");

    private final RendezVousRepository repository;

    public RendezVousServiceImpl() {
        this(new JdbcRendezVousRepository());
    }

    public RendezVousServiceImpl(RendezVousRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    @Override
    public RendezVous planifier(RendezVous rdv, Long utilisateurId) throws DentalSoftException {
        exigerPermission(Permission.RDV_CREER);
        valider(rdv);

        try (Connection cn = ouvrirConnexion()) {
            cn.setAutoCommit(false);
            try {
                if (repository.estJourIndisponible(cn, rdv.getMedecinId(), rdv.getDebut().toLocalDate())) {
                    throw new ValidationException("Le médecin est indisponible ce jour-là.");
                }
                if (repository.existeConflit(cn, rdv.getMedecinId(), rdv.getDebut(), rdv.getFin())) {
                    throw new ValidationException("Ce créneau est déjà occupé pour ce médecin.");
                }

                if (rdv.getStatut() == null || rdv.getStatut().isBlank()) {
                    rdv.setStatut("PLANIFIE");
                }
                rdv.setCreePar(utilisateurId != null ? utilisateurId : utilisateurConnecteId());
                repository.inserer(cn, rdv);
                notifierCreationRdv(cn, rdv);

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
    public List<RendezVousRow> getRendezVousParPeriode(
            Long medecinId, LocalDate dateDebut, LocalDate dateFin) throws DentalSoftException {
        exigerUnePermission(Permission.RDV_CONSULTER, Permission.AGENDA_CONSULTER);
        validerId(medecinId, "médecin");
        if (dateDebut == null || dateFin == null || dateFin.isBefore(dateDebut)) {
            throw new ValidationException("La période de recherche est invalide.");
        }
        try (Connection cn = ouvrirConnexion()) {
            return repository.rechercherParPeriode(cn, medecinId, dateDebut, dateFin);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors de la recherche des RDV.", e);
        }
    }

    @Override
    public List<RendezVousRow> getRendezVousParPatient(Long dossierId) throws DentalSoftException {
        exigerPermission(Permission.RDV_CONSULTER);
        validerId(dossierId, "dossier médical");
        try (Connection cn = ouvrirConnexion()) {
            return repository.rechercherParPatient(cn, dossierId);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors de la recherche des RDV du patient.", e);
        }
    }

    @Override
    public void changerStatut(Long rdvId, String nouveauStatut) throws DentalSoftException {
        exigerPermission(Permission.RDV_MODIFIER);
        validerId(rdvId, "rendez-vous");
        if (nouveauStatut == null || nouveauStatut.isBlank()) {
            throw new ValidationException("Le statut est obligatoire.");
        }
        String statutNormalise = nouveauStatut.trim().toUpperCase();
        if (!STATUTS_AUTORISES.contains(statutNormalise)) {
            throw new ValidationException("Statut de rendez-vous non autorisé : " + statutNormalise);
        }
        try (Connection cn = ouvrirConnexion()) {
            var existant = repository.trouverParId(cn, rdvId);
            repository.mettreAJourStatut(cn, rdvId, statutNormalise);
            if (existant.isPresent() && ("ANNULE".equals(statutNormalise) || "CONFIRME".equals(statutNormalise))) {
                String objet = "ANNULE".equals(statutNormalise) ? "Rendez-vous annulé" : "Rendez-vous confirmé";
                notifierEvenementRdv(cn, existant.get(), objet, utilisateurConnecteId());
            }
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors du changement de statut.", e);
        }
    }

    @Override
    public void marquerArrivee(Long rdvId) throws DentalSoftException {
        exigerPermission(Permission.RDV_MODIFIER);
        validerId(rdvId, "rendez-vous");
        try (Connection cn = ouvrirConnexion()) {
            repository.marquerArrivee(cn, rdvId, LocalDateTime.now());
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors du marquage d'arrivée.", e);
        }
    }

    @Override
    public boolean estJourIndisponible(Long medecinId, LocalDate dateJour) throws DentalSoftException {
        exigerUnePermission(Permission.AGENDA_CONSULTER, Permission.RDV_CONSULTER);
        validerId(medecinId, "médecin");
        if (dateJour == null) {
            throw new ValidationException("La date est obligatoire.");
        }
        try (Connection cn = ouvrirConnexion()) {
            return repository.estJourIndisponible(cn, medecinId, dateJour);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors de la vérification d'indisponibilité.", e);
        }
    }

    @Override
    public List<LocalDate> getJoursIndisponibles(Long medecinId, int annee, int mois)
            throws DentalSoftException {
        exigerUnePermission(Permission.AGENDA_CONSULTER, Permission.RDV_CONSULTER);
        validerId(medecinId, "médecin");
        try (Connection cn = ouvrirConnexion()) {
            return repository.getJoursIndisponibles(cn, medecinId, annee, mois);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors de la récupération des jours indisponibles.", e);
        }
    }

    @Override
    public List<JourIndisponibleDTO> getJoursIndisponiblesDetails(Long medecinId, int annee, int mois)
            throws DentalSoftException {
        exigerUnePermission(Permission.AGENDA_CONSULTER, Permission.RDV_CONSULTER);
        validerId(medecinId, "médecin");
        try (Connection cn = ouvrirConnexion()) {
            return repository.getJoursIndisponiblesDetails(cn, medecinId, annee, mois);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors du chargement des indisponibilités.", e);
        }
    }

    @Override
    public RendezVous deplacerRendezVous(Long rdvId, LocalDateTime nouveauDebut, LocalDateTime nouvelleFin)
            throws DentalSoftException {
        exigerPermission(Permission.RDV_MODIFIER);
        validerId(rdvId, "rendez-vous");
        if (nouveauDebut == null || nouvelleFin == null) {
            throw new ValidationException("Les dates de début et de fin sont obligatoires.");
        }
        if (!nouveauDebut.isBefore(nouvelleFin)) {
            throw new ValidationException("La date de début doit être avant la date de fin.");
        }
        if (nouveauDebut.isBefore(LocalDateTime.now())) {
            throw new ValidationException("Impossible de déplacer un RDV dans le passé.");
        }

        try (Connection cn = ouvrirConnexion()) {
            cn.setAutoCommit(false);
            try {
                RendezVous existant = repository.trouverParId(cn, rdvId)
                        .orElseThrow(() -> new ValidationException("Rendez-vous introuvable."));
                if ("ANNULE".equals(existant.getStatut())) {
                    throw new ValidationException("Un rendez-vous annulé ne peut pas être déplacé.");
                }
                if (repository.estJourIndisponible(cn, existant.getMedecinId(), nouveauDebut.toLocalDate())) {
                    throw new ValidationException("Le médecin est indisponible ce jour-là.");
                }
                if (repository.existeConflitExcluantRdv(
                        cn, existant.getMedecinId(), nouveauDebut, nouvelleFin, rdvId)) {
                    throw new ValidationException("Ce créneau est déjà occupé pour ce médecin.");
                }

                repository.deplacer(cn, rdvId, nouveauDebut, nouvelleFin, utilisateurConnecteId());
                existant.setDebut(nouveauDebut);
                existant.setFin(nouvelleFin);
                notifierEvenementRdv(cn, existant, "Rendez-vous déplacé", utilisateurConnecteId());
                cn.commit();
                return existant;
            } catch (SQLException e) {
                annuler(cn);
                throw new DatabaseException("Erreur lors du déplacement du RDV.", e);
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
    public List<CreneauDisponibleDTO> getCreneauxDisponibles(Long medecinId, LocalDate date)
            throws DentalSoftException {
        exigerUnePermission(Permission.AGENDA_CONSULTER, Permission.RDV_CONSULTER);
        validerId(medecinId, "médecin");
        if (date == null) {
            throw new ValidationException("La date est obligatoire.");
        }

        List<CreneauDisponibleDTO> creneaux = new ArrayList<>();
        try (Connection cn = ouvrirConnexion()) {
            if (repository.estJourIndisponible(cn, medecinId, date)) {
                return creneaux;
            }

            List<RendezVousRow> rdvExistants = repository.rechercherParPeriode(cn, medecinId, date, date);
            LocalTime heureDebut = LocalTime.of(8, 0);
            LocalTime heureFin = LocalTime.of(18, 0);
            LocalDateTime maintenant = LocalDateTime.now();

            while (heureDebut.isBefore(heureFin)) {
                LocalDateTime debutCreneau = LocalDateTime.of(date, heureDebut);
                LocalDateTime finCreneau = debutCreneau.plusMinutes(30);

                if (date.equals(maintenant.toLocalDate()) && debutCreneau.isBefore(maintenant)) {
                    heureDebut = heureDebut.plusMinutes(30);
                    continue;
                }

                boolean estOccupe = false;
                for (RendezVousRow rdv : rdvExistants) {
                    if (!"ANNULE".equals(rdv.getStatut())
                            && debutCreneau.isBefore(rdv.getFin())
                            && finCreneau.isAfter(rdv.getDebut())) {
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
    public void ajouterJourIndisponible(Long medecinId, LocalDate dateJour, String motif)
            throws DentalSoftException {
        exigerPermission(Permission.AGENDA_CREER);
        validerId(medecinId, "médecin");
        if (dateJour == null) {
            throw new ValidationException("La date est obligatoire.");
        }

        Long auteurId = utilisateurConnecteId();
        try (Connection cn = ouvrirConnexion()) {
            cn.setAutoCommit(false);
            try {
                long agendaId = repository.assurerAgendaMensuel(
                        cn, medecinId, dateJour.getYear(), dateJour.getMonthValue(), auteurId);
                repository.insererJourIndisponible(cn, agendaId, dateJour, motif, auteurId);
                cn.commit();
            } catch (SQLIntegrityConstraintViolationException e) {
                annuler(cn);
                throw new ValidationException("Ce jour est déjà marqué comme indisponible.", e);
            } catch (SQLException e) {
                annuler(cn);
                throw new DatabaseException("Erreur lors de l'ajout du jour indisponible.", e);
            } finally {
                restaurerAutoCommit(cn);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connexion à la base impossible.", e);
        }
    }

    @Override
    public void supprimerJourIndisponible(Long jourIndisponibleId) throws DentalSoftException {
        exigerPermission(Permission.AGENDA_SUPPRIMER);
        validerId(jourIndisponibleId, "jour indisponible");
        try (Connection cn = ouvrirConnexion()) {
            repository.supprimerJourIndisponible(cn, jourIndisponibleId);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors de la suppression du jour indisponible.", e);
        }
    }

    @Override
    public List<MedecinOptionDTO> listerMedecinsActifs() throws DentalSoftException {
        exigerUnePermission(Permission.RDV_CONSULTER, Permission.AGENDA_CONSULTER);
        Long cabinetId = cabinetFiltreSession();
        try (Connection cn = ouvrirConnexion()) {
            return repository.listerMedecinsActifs(cn, cabinetId);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors du chargement des médecins.", e);
        }
    }

    @Override
    public List<PatientDossierDTO> listerPatientsAvecDossier() throws DentalSoftException {
        exigerUnePermission(Permission.RDV_CONSULTER, Permission.RDV_CREER, Permission.AGENDA_CONSULTER);
        Long cabinetId = cabinetFiltreSession();
        try (Connection cn = ouvrirConnexion()) {
            return repository.listerPatientsAvecDossier(cn, cabinetId);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors du chargement des patients.", e);
        }
    }

    private Long cabinetFiltreSession() {
        var u = SessionManager.getInstance().getUtilisateur();
        if (u == null || u.getRole() == null || "ADMIN".equals(u.getRole().getCode())) {
            return null;
        }
        return u.getCabinetId();
    }

    protected Connection ouvrirConnexion() throws SQLException {
        return JdbcConnectionFactory.getConnection();
    }

    private void notifierCreationRdv(Connection cn, RendezVous rdv) {
        notifierEvenementRdv(cn, rdv, "Nouveau rendez-vous planifié", rdv == null ? null : rdv.getCreePar());
    }

    private void notifierEvenementRdv(Connection cn, RendezVous rdv, String objet, Long auteurId) {
        if (rdv == null || rdv.getMedecinId() == null) {
            return;
        }
        try {
            var notifRepo = new ma.dentalsoft.repository.impl.jdbc_mysql.JdbcNotificationRepository();
            var cabRepo = new ma.dentalsoft.repository.impl.jdbc_mysql.JdbcCabinetRepository();
            String dateTxt = rdv.getDebut() == null ? ""
                    : java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm").format(rdv.getDebut());
            String patientTxt = "Dossier #" + rdv.getDossierId();
            try (var ps = cn.prepareStatement("""
                    SELECT CONCAT(p.prenom, ' ', p.nom)
                    FROM dossier_medical d JOIN patient p ON p.id = d.patient_id
                    WHERE d.id = ?
                    """)) {
                ps.setLong(1, rdv.getDossierId());
                try (var rs = ps.executeQuery()) {
                    if (rs.next() && rs.getString(1) != null && !rs.getString(1).isBlank()) {
                        patientTxt = rs.getString(1).trim();
                    }
                }
            }
            String motifTxt = (rdv.getMotif() == null || rdv.getMotif().isBlank())
                    ? "" : " — Motif : " + rdv.getMotif().trim();
            String message = objet + " pour " + patientTxt + " le " + dateTxt + motifTxt + ".";

            var destinataires = new java.util.LinkedHashSet<Long>();
            destinataires.add(rdv.getMedecinId());
            destinataires.addAll(cabRepo.listerSecretairesDuMedecin(cn, rdv.getMedecinId()));
            for (Long destId : destinataires) {
                var notif = new ma.dentalsoft.domain.Notification(
                        destId,
                        objet,
                        message,
                        "RDV",
                        "NORMALE",
                        LocalDateTime.now(),
                        null);
                notif.setCreePar(auteurId);
                notifRepo.inserer(cn, notif);
            }
        } catch (SQLException ignored) {
            // Ne jamais bloquer une opération RDV si la notification échoue
        }
    }

    private void exigerPermission(Permission permission) {
        SessionManager.getInstance().exiger(permission);
    }

    private void exigerUnePermission(Permission... permissions) {
        SessionManager session = SessionManager.getInstance();
        for (Permission permission : permissions) {
            if (session.peut(permission)) {
                return;
            }
        }
        throw new AccesRefuseException("Accès refusé.");
    }

    private Long utilisateurConnecteId() {
        Utilisateur utilisateur = SessionManager.getInstance().getUtilisateur();
        return utilisateur == null ? null : utilisateur.getIdUtilisateur();
    }

    private void validerId(Long id, String nomEntite) throws ValidationException {
        if (id == null || id <= 0) {
            throw new ValidationException("L'identifiant de " + nomEntite + " doit être positif.");
        }
    }

    private void valider(RendezVous rdv) throws ValidationException {
        if (rdv == null) {
            throw new ValidationException("Le RDV est obligatoire.");
        }
        if (rdv.getDossierId() == null) {
            throw new ValidationException("Le dossier patient est obligatoire.");
        }
        if (rdv.getMedecinId() == null) {
            throw new ValidationException("Le médecin est obligatoire.");
        }
        if (rdv.getDebut() == null) {
            throw new ValidationException("La date de début est obligatoire.");
        }
        if (rdv.getFin() == null) {
            throw new ValidationException("La date de fin est obligatoire.");
        }
        if (!rdv.getDebut().isBefore(rdv.getFin())) {
            throw new ValidationException("La date de début doit être avant la date de fin.");
        }
        if (rdv.getDebut().isBefore(LocalDateTime.now())) {
            throw new ValidationException("Impossible de planifier un RDV dans le passé.");
        }
    }

    private static void annuler(Connection cn) {
        try {
            cn.rollback();
        } catch (SQLException ignored) {
        }
    }

    private static void restaurerAutoCommit(Connection cn) {
        try {
            cn.setAutoCommit(true);
        } catch (SQLException ignored) {
        }
    }
}
