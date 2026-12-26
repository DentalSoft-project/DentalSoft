package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.domain.CabinetMedical;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.api.CabinetService;

import java.util.List;
import java.util.Objects;

/** Contrôleur MVC pour la gestion multi-cabinet et les affectations médecin ↔ secrétaires. */
public class CabinetController {

    private final CabinetService cabinetService;

    public CabinetController(CabinetService cabinetService) {
        this.cabinetService = Objects.requireNonNull(cabinetService, "cabinetService");
    }

    public List<CabinetMedical> listerCabinets() throws DentalSoftException {
        return cabinetService.listerCabinets();
    }

    public CabinetMedical creerCabinet(CabinetMedical cabinet) throws DentalSoftException {
        return cabinetService.creerCabinet(cabinet);
    }

    public CabinetMedical modifierCabinet(CabinetMedical cabinet) throws DentalSoftException {
        return cabinetService.modifierCabinet(cabinet);
    }

    public void affecterUtilisateurAuCabinet(Long utilisateurId, Long cabinetId) throws DentalSoftException {
        cabinetService.affecterUtilisateurAuCabinet(utilisateurId, cabinetId);
    }

    public List<Long> listerSecretairesDuMedecin(Long medecinId) throws DentalSoftException {
        return cabinetService.listerSecretairesDuMedecin(medecinId);
    }

    public void associerSecretaire(Long medecinId, Long secretaireId) throws DentalSoftException {
        cabinetService.associerSecretaire(medecinId, secretaireId);
    }

    public void dissocierSecretaire(Long medecinId, Long secretaireId) throws DentalSoftException {
        cabinetService.dissocierSecretaire(medecinId, secretaireId);
    }
}
