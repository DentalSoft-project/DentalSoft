package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.JourIndisponibleDTO;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.api.RendezVousService;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Contrôleur pour la gestion des indisponibilités (jours bloqués).
 */
public class IndisponibiliteController {

    private final Supplier<RendezVousService> serviceProvider;

    public IndisponibiliteController(RendezVousService service) {
        this(() -> Objects.requireNonNull(service, "service"));
    }

    public IndisponibiliteController(Supplier<RendezVousService> serviceProvider) {
        this.serviceProvider = Objects.requireNonNull(serviceProvider, "serviceProvider");
    }

    public List<JourIndisponibleDTO> listerParMois(Long medecinId, int annee, int mois)
            throws DentalSoftException {
        return serviceProvider.get().getJoursIndisponiblesDetails(medecinId, annee, mois);
    }

    public void ajouter(Long medecinId, LocalDate date, String motif) throws DentalSoftException {
        serviceProvider.get().ajouterJourIndisponible(medecinId, date, motif);
    }

    public void supprimer(Long jourIndisponibleId) throws DentalSoftException {
        serviceProvider.get().supprimerJourIndisponible(jourIndisponibleId);
    }
}
