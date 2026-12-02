package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Notification;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.NotificationDTO;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.api.NotificationRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcNotificationRepository;
import ma.dentalsoft.service.api.NotificationService;
import ma.dentalsoft.session.SessionManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** M6 : lecture et marquage des notifications pour le seul destinataire authentifié. */
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationServiceImpl() {
        this(new JdbcNotificationRepository());
    }

    public NotificationServiceImpl(NotificationRepository notificationRepository) {
        this.notificationRepository = Objects.requireNonNull(notificationRepository);
    }

    @Override
    public List<NotificationDTO> listerMesNotifications(boolean nonLuesSeulement) throws DentalSoftException {
        Utilisateur utilisateur = verifierSessionActive();
        try (Connection cn = ouvrirConnexion()) {
            List<Notification> liste = notificationRepository.listerParUtilisateur(
                    cn, utilisateur.getIdUtilisateur(), nonLuesSeulement);
            var dtos = new ArrayList<NotificationDTO>(liste.size());
            for (Notification notif : liste) {
                dtos.add(toDTO(notif));
            }
            return dtos;
        } catch (SQLException e) {
            throw new DatabaseException("Échec du chargement des notifications.", e);
        }
    }

    @Override
    public NotificationDTO marquerCommeLue(Long notificationId) throws DentalSoftException {
        Utilisateur utilisateur = verifierSessionActive();
        if (notificationId == null || notificationId <= 0) {
            throw new ValidationException("L'identifiant de notification doit être positif.");
        }

        try (Connection cn = ouvrirConnexion()) {
            cn.setAutoCommit(false);
            try {
                Notification notif = notificationRepository.trouverParId(cn, notificationId)
                        .orElseThrow(() -> new ValidationException("Notification introuvable."));
                if (!utilisateur.getIdUtilisateur().equals(notif.getUtilisateurId())) {
                    throw new SecurityException("Accès refusé : cette notification ne vous est pas destinée.");
                }
                if (notif.getDateLecture() == null) {
                    LocalDateTime lecture = LocalDateTime.now();
                    notificationRepository.marquerCommeLue(
                            cn, notificationId, utilisateur.getIdUtilisateur(), lecture);
                    notif.setDateLecture(lecture);
                }
                cn.commit();
                return toDTO(notif);
            } catch (SQLException | DentalSoftException | RuntimeException e) {
                try {
                    cn.rollback();
                } catch (SQLException rollback) {
                    e.addSuppressed(rollback);
                }
                if (e instanceof SQLException sql) {
                    throw new DatabaseException("Échec de la mise à jour de la notification.", sql);
                }
                throw e;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connexion ou transaction de notification impossible.", e);
        }
    }

    /** Réutilise la factory existante ; surcharge possible uniquement pour les tests isolés. */
    protected Connection ouvrirConnexion() throws SQLException {
        return JdbcConnectionFactory.getConnection();
    }

    private Utilisateur verifierSessionActive() {
        var utilisateur = SessionManager.getInstance().getUtilisateur();
        if (utilisateur == null || !utilisateur.isActif()
                || utilisateur.getIdUtilisateur() == null || utilisateur.getIdUtilisateur() <= 0) {
            throw new SecurityException("Accès refusé : session active requise.");
        }
        return utilisateur;
    }

    private NotificationDTO toDTO(Notification notif) {
        return new NotificationDTO(
                notif.getId(),
                notif.getUtilisateurId(),
                notif.getObjet(),
                notif.getMessage(),
                notif.getType(),
                notif.getPriorite(),
                notif.getDateNotification(),
                notif.getDateLecture()
        );
    }
}
