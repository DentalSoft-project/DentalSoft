package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.dto.CreneauDisponibleDTO;
import ma.dentalsoft.dto.JourIndisponibleDTO;
import ma.dentalsoft.dto.MedecinOptionDTO;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.api.RendezVousService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Contrôleur pour l'écran Agenda (AgendaFX) et les créneaux disponibles.
 */
public class AgendaController {

    private final Supplier<RendezVousService> serviceProvider;

    public AgendaController(RendezVousService service) {
        this(() -> Objects.requireNonNull(service, "service"));
    }

    public AgendaController(Supplier<RendezVousService> serviceProvider) {
        this.serviceProvider = Objects.requireNonNull(serviceProvider, "serviceProvider");
    }

    public RendezVousService getService() {
        return serviceProvider.get();
    }

    public List<MedecinOptionDTO> listerMedecinsActifs() throws DentalSoftException {
        return getService().listerMedecinsActifs();
    }

    public List<RendezVousRow> chargerRendezVous(Long medecinId, LocalDate debut, LocalDate fin)
            throws DentalSoftException {
        return getService().getRendezVousParPeriode(medecinId, debut, fin);
    }

    public List<CreneauDisponibleDTO> chargerCreneauxDisponibles(Long medecinId, LocalDate date)
            throws DentalSoftException {
        return getService().getCreneauxDisponibles(medecinId, date);
    }

    public List<JourIndisponibleDTO> chargerJoursIndisponibles(Long medecinId, int annee, int mois)
            throws DentalSoftException {
        return getService().getJoursIndisponiblesDetails(medecinId, annee, mois);
    }

    public RendezVous deplacerRendezVous(Long rdvId, LocalDateTime debut, LocalDateTime fin)
            throws DentalSoftException {
        return getService().deplacerRendezVous(rdvId, debut, fin);
    }

    public void changerStatut(Long rdvId, String nouveauStatut) throws DentalSoftException {
        getService().changerStatut(rdvId, nouveauStatut);
    }

    public void marquerArrivee(Long rdvId) throws DentalSoftException {
        getService().marquerArrivee(rdvId);
    }

    public void ajouterJourIndisponible(Long medecinId, LocalDate date, String motif)
            throws DentalSoftException {
        getService().ajouterJourIndisponible(medecinId, date, motif);
    }

    public void supprimerJourIndisponible(Long jourIndisponibleId) throws DentalSoftException {
        getService().supprimerJourIndisponible(jourIndisponibleId);
    }
}
