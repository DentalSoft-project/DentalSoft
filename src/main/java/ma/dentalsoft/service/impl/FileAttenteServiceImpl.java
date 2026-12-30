package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Notification;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.FileAttenteItemDTO;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.CabinetRepository;
import ma.dentalsoft.repository.api.FileAttenteRepository;
import ma.dentalsoft.repository.api.NotificationRepository;
import ma.dentalsoft.service.api.FileAttenteService;
import ma.dentalsoft.session.SessionManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Orchestration sécurisée du parcours salle d'attente :
 * Planifié -> En attente -> Appelé -> En consultation -> Clôturé.
 * Diffuse automatiquement les notifications au médecin et à TOUTES ses secrétaires.
 */
public class FileAttenteServiceImpl implements FileAttenteService {

    private final FileAttenteRepository fileAttenteRepository;
    private final CabinetRepository cabinetRepository;
    private final NotificationRepository notificationRepository;

    public FileAttenteServiceImpl(
            FileAttenteRepository fileAttenteRepository,
            CabinetRepository cabinetRepository,
            NotificationRepository notificationRepository) {
        this.fileAttenteRepository = Objects.requireNonNull(fileAttenteRepository, "fileAttenteRepository");
        this.cabinetRepository = Objects.requireNonNull(cabinetRepository, "cabinetRepository");
        this.notificationRepository = Objects.requireNonNull(notificationRepository, "notificationRepository");
    }

    protected Connection ouvrirConnexion() throws SQLException {
        return JdbcConnectionFactory.getConnection();
    }

    @Override
    public List<FileAttenteItemDTO> listerFileDuJour(Long medecinId) throws DentalSoftException {
        Utilisateur u = exigerSession();
        Long cabinetFiltre = Role.ADMIN.equals(u.getRole().getCode()) ? null : u.getCabinetId();
        Long medFiltre = Role.MEDECIN.equals(u.getRole().getCode()) ? u.getIdUtilisateur() : medecinId;
        try (Connection cn = ouvrirConnexion()) {
            return fileAttenteRepository.listerRdvDuJour(cn, LocalDate.now(), cabinetFiltre, medFiltre);
        } catch (SQLException e) {
            throw new DatabaseException("Impossible de charger la salle d'attente.", e);
        }
    }

    @Override
    public FileAttenteItemDTO confirmerPresence(Long rdvId, String salle) throws DentalSoftException {
        Utilisateur acteur = exigerSession();
        validerRdvId(rdvId);
        String sallePropre = (salle == null || salle.isBlank()) ? "Salle 1" : salle.trim();
        try (Connection cn = ouvrirConnexion()) {
            boolean autoCommit = cn.getAutoCommit();
            cn.setAutoCommit(false);
            try {
                FileAttenteItemDTO item = fileAttenteRepository.trouverParRdvId(cn, rdvId)
                        .orElseThrow(() -> new ValidationException("Rendez-vous introuvable."));
                if (item.debut() != null && !item.debut().toLocalDate().equals(LocalDate.now())) {
                    throw new ValidationException("Seul un rendez-vous prévu aujourd'hui peut entrer en salle d'attente.");
                }
                if (!"PLANIFIE".equals(item.statut()) && !"CONFIRME".equals(item.statut())) {
                    throw new ValidationException("Ce patient est déjà enregistré dans la file (" + item.statut() + ").");
                }
                fileAttenteRepository.confirmerArrivee(cn, rdvId, sallePropre, LocalDateTime.now(), acteur.getIdUtilisateur());

                // Notifier le médecin que son patient attend en salle d'attente
                Notification notifMed = new Notification(
                        item.medecinId(),
                        "Patient en salle d'attente",
                        item.patientNomComplet() + " est arrivé et attend en " + sallePropre + ".",
                        "FILE_ATTENTE",
                        "HAUTE",
                        LocalDateTime.now(),
                        null
                );
                notifMed.setCreePar(acteur.getIdUtilisateur());
                notificationRepository.inserer(cn, notifMed);

                FileAttenteItemDTO maj = fileAttenteRepository.trouverParRdvId(cn, rdvId).orElse(item);
                cn.commit();
                return maj;
            } catch (Exception e) {
                rollbackSilencieux(cn);
                if (e instanceof DentalSoftException dse) throw dse;
                if (e instanceof SQLException sql) throw new DatabaseException("Échec de la confirmation de présence.", sql);
                throw new DatabaseException("Erreur inattendue lors de la confirmation de présence.", e);
            } finally {
                restaurerAutoCommit(cn, autoCommit);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connexion à la base impossible.", e);
        }
    }

    @Override
    public FileAttenteItemDTO appelerPatient(Long rdvId) throws DentalSoftException {
        Utilisateur acteur = exigerMedecin();
        validerRdvId(rdvId);
        try (Connection cn = ouvrirConnexion()) {
            boolean autoCommit = cn.getAutoCommit();
            cn.setAutoCommit(false);
            try {
                FileAttenteItemDTO item = fileAttenteRepository.trouverParRdvId(cn, rdvId)
                        .orElseThrow(() -> new ValidationException("Rendez-vous introuvable."));
                if (!"EN_ATTENTE".equals(item.statut())) {
                    throw new ValidationException("Seul un patient en attente peut être appelé.");
                }
                fileAttenteRepository.changerStatut(cn, rdvId, "APPELE", acteur.getIdUtilisateur());

                // Notifier TOUTES les secrétaires du médecin (§2 & §3.5)
                List<Long> secretaires = cabinetRepository.listerSecretairesDuMedecin(cn, item.medecinId());
                for (Long secId : secretaires) {
                    Notification notifSec = new Notification(
                            secId,
                            "Patient appelé en consultation",
                            item.medecinNomComplet() + " appelle " + item.patientNomComplet()
                                    + " (" + item.salleAffichage() + "). Merci de le faire entrer.",
                            "APPEL_PATIENT",
                            "HAUTE",
                            LocalDateTime.now(),
                            null
                    );
                    notifSec.setCreePar(acteur.getIdUtilisateur());
                    notificationRepository.inserer(cn, notifSec);
                }

                FileAttenteItemDTO maj = fileAttenteRepository.trouverParRdvId(cn, rdvId).orElse(item);
                cn.commit();
                return maj;
            } catch (Exception e) {
                rollbackSilencieux(cn);
                if (e instanceof DentalSoftException dse) throw dse;
                if (e instanceof SQLException sql) throw new DatabaseException("Échec de l'appel du patient.", sql);
                throw new DatabaseException("Erreur inattendue lors de l'appel du patient.", e);
            } finally {
                restaurerAutoCommit(cn, autoCommit);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connexion à la base impossible.", e);
        }
    }

    @Override
    public FileAttenteItemDTO demarrerConsultation(Long rdvId) throws DentalSoftException {
        Utilisateur acteur = exigerMedecin();
        validerRdvId(rdvId);
        try (Connection cn = ouvrirConnexion()) {
            FileAttenteItemDTO item = fileAttenteRepository.trouverParRdvId(cn, rdvId)
                    .orElseThrow(() -> new ValidationException("Rendez-vous introuvable."));
            if (!"APPELE".equals(item.statut()) && !"EN_ATTENTE".equals(item.statut())) {
                throw new ValidationException("Impossible de démarrer la consultation depuis le statut " + item.statut() + ".");
            }
            fileAttenteRepository.changerStatut(cn, rdvId, "EN_CONSULTATION", acteur.getIdUtilisateur());
            return fileAttenteRepository.trouverParRdvId(cn, rdvId).orElse(item);
        } catch (SQLException e) {
            throw new DatabaseException("Impossible de démarrer la consultation.", e);
        }
    }

    @Override
    public FileAttenteItemDTO passerEnAttentePaiement(Long rdvId) throws DentalSoftException {
        Utilisateur acteur = exigerSession();
        validerRdvId(rdvId);
        try (Connection cn = ouvrirConnexion()) {
            boolean autoCommit = cn.getAutoCommit();
            cn.setAutoCommit(false);
            try {
                FileAttenteItemDTO item = fileAttenteRepository.trouverParRdvId(cn, rdvId)
                        .orElseThrow(() -> new ValidationException("Rendez-vous introuvable."));
                fileAttenteRepository.changerStatut(cn, rdvId, "ATTENTE_PAIEMENT", acteur.getIdUtilisateur());

                // Notifier toutes les secrétaires qu'un patient doit régler sa consultation
                List<Long> secretaires = cabinetRepository.listerSecretairesDuMedecin(cn, item.medecinId());
                for (Long secId : secretaires) {
                    Notification notif = new Notification(
                            secId,
                            "Patient en attente de paiement",
                            item.patientNomComplet() + " a terminé sa consultation avec "
                                    + item.medecinNomComplet() + " et attend à la caisse pour le règlement.",
                            "FACTURATION",
                            "HAUTE",
                            LocalDateTime.now(),
                            null
                    );
                    notif.setCreePar(acteur.getIdUtilisateur());
                    notificationRepository.inserer(cn, notif);
                }

                FileAttenteItemDTO maj = fileAttenteRepository.trouverParRdvId(cn, rdvId).orElse(item);
                cn.commit();
                return maj;
            } catch (Exception e) {
                rollbackSilencieux(cn);
                if (e instanceof DentalSoftException dse) throw dse;
                if (e instanceof SQLException sql) {
                    throw new DatabaseException("Impossible de passer le patient en attente de paiement.", sql);
                }
                throw new DatabaseException("Erreur lors du passage en attente de paiement.", e);
            } finally {
                restaurerAutoCommit(cn, autoCommit);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Impossible de passer le patient en attente de paiement.", e);
        }
    }

    @Override
    public FileAttenteItemDTO cloturerPassage(Long rdvId) throws DentalSoftException {
        Utilisateur acteur = exigerSession();
        validerRdvId(rdvId);
        try (Connection cn = ouvrirConnexion()) {
            fileAttenteRepository.changerStatut(cn, rdvId, "CLOTURE", acteur.getIdUtilisateur());
            return fileAttenteRepository.trouverParRdvId(cn, rdvId)
                    .orElseThrow(() -> new ValidationException("Rendez-vous introuvable."));
        } catch (SQLException e) {
            throw new DatabaseException("Impossible de clôturer le passage.", e);
        }
    }

    private static Utilisateur exigerSession() {
        Utilisateur u = SessionManager.getInstance().getUtilisateur();
        if (u == null) throw new SecurityException("Session utilisateur requise.");
        return u;
    }

    private static Utilisateur exigerMedecin() {
        Utilisateur u = exigerSession();
        if (u.getRole() == null || !Role.MEDECIN.equals(u.getRole().getCode())) {
            throw new SecurityException("Action réservée au médecin.");
        }
        return u;
    }

    private static void validerRdvId(Long rdvId) throws ValidationException {
        if (rdvId == null || rdvId <= 0) {
            throw new ValidationException("Identifiant de rendez-vous invalide.");
        }
    }

    private static void rollbackSilencieux(Connection cn) {
        if (cn != null) {
            try { cn.rollback(); } catch (SQLException ignored) {}
        }
    }

    private static void restaurerAutoCommit(Connection cn, boolean prev) {
        if (cn != null) {
            try { cn.setAutoCommit(prev); } catch (SQLException ignored) {}
        }
    }
}
