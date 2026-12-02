package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.NotificationDTO;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.api.NotificationService;
import ma.dentalsoft.service.impl.NotificationServiceImpl;

import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M6 : lecture et acquittement des notifications utilisateur. */
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController() {
        this(new NotificationServiceImpl());
    }

    public NotificationController(NotificationService notificationService) {
        this.notificationService = Objects.requireNonNull(notificationService, "notificationService est obligatoire");
    }

    public List<NotificationDTO> listerMesNotifications(boolean nonLuesSeulement) throws DentalSoftException {
        return notificationService.listerMesNotifications(nonLuesSeulement);
    }

    public NotificationDTO marquerCommeLue(Long notificationId) throws DentalSoftException {
        return notificationService.marquerCommeLue(notificationId);
    }
}
