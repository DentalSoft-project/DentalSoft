package ma.dentalsoft.service.api;

import ma.dentalsoft.dto.NotificationDTO;
import ma.dentalsoft.exceptions.DentalSoftException;

import java.util.List;

public interface NotificationService {

    /** Liste les notifications destinées à l'utilisateur connecté. */
    List<NotificationDTO> listerMesNotifications(boolean nonLuesSeulement) throws DentalSoftException;

    /** Marque une notification comme lue pour l'utilisateur connecté (F13.4). */
    NotificationDTO marquerCommeLue(Long notificationId) throws DentalSoftException;
}
