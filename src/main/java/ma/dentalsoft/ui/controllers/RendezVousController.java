package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.dto.MedecinOptionDTO;
import ma.dentalsoft.dto.PatientDossierDTO;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.api.RendezVousService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Contrôleur pour la gestion des rendez-vous.
 * Fait le lien entre les vues (RendezVousPanel, RendezVousDialog) et le service métier.
 */
public class RendezVousController {

    private final Supplier<RendezVousService> serviceProvider;

    public RendezVousController(RendezVousService rendezVousService) {
        this(() -> Objects.requireNonNull(rendezVousService, "rendezVousService"));
    }

    public RendezVousController(Supplier<RendezVousService> serviceProvider) {
        this.serviceProvider = Objects.requireNonNull(serviceProvider, "serviceProvider");
    }

    public RendezVousService getService() {
        return serviceProvider.get();
    }

    public List<MedecinOptionDTO> listerMedecinsActifs() throws DentalSoftException {
        return getService().listerMedecinsActifs();
    }

    public List<PatientDossierDTO> listerPatientsAvecDossier() throws DentalSoftException {
        return getService().listerPatientsAvecDossier();
    }

    public List<RendezVousRow> chargerRendezVous(Long medecinId, LocalDate dateDebut, LocalDate dateFin)
            throws DentalSoftException {
        return getService().getRendezVousParPeriode(medecinId, dateDebut, dateFin);
    }

    public RendezVous planifier(RendezVous rdv, Long utilisateurId) throws DentalSoftException {
        return getService().planifier(rdv, utilisateurId);
    }

    public RendezVous deplacer(Long rdvId, LocalDateTime nouveauDebut, LocalDateTime nouvelleFin)
            throws DentalSoftException {
        return getService().deplacerRendezVous(rdvId, nouveauDebut, nouvelleFin);
    }

    public void changerStatut(Long rdvId, String nouveauStatut) throws DentalSoftException {
        getService().changerStatut(rdvId, nouveauStatut);
    }

    public void marquerArrivee(Long rdvId) throws DentalSoftException {
        getService().marquerArrivee(rdvId);
    }
}
