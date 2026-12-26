package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.ApercuFactureDTO;
import ma.dentalsoft.dto.ConsultationFacturableDTO;
import ma.dentalsoft.dto.ConsultationMontantsDTO;
import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.LigneFactureDTO;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.api.FactureService;

import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M6 : délègue la facturation et la lecture des factures à {@link FactureService}. */
public class FactureController {

    private final FactureService factureService;

    public FactureController(FactureService factureService) {
        this.factureService = Objects.requireNonNull(factureService, "factureService est obligatoire");
    }

    public ApercuFactureDTO previsualiserFacture(Long consultationId) throws DentalSoftException {
        return factureService.previsualiserFacture(consultationId);
    }

    public FactureDTO genererBrouillon(Long consultationId, String numero) throws DentalSoftException {
        return factureService.genererBrouillon(consultationId, numero);
    }

    public FactureDTO genererBrouillonDepuisConsultation(ConsultationMontantsDTO consultation, String numero)
            throws DentalSoftException {
        return factureService.genererBrouillonDepuisConsultation(consultation, numero);
    }

    public FactureDTO validerFacture(Long factureId) throws DentalSoftException {
        return factureService.validerFacture(factureId);
    }

    public FactureDTO annulerFacture(Long factureId, String motifAnnulation) throws DentalSoftException {
        return factureService.annulerFacture(factureId, motifAnnulation);
    }

    public FactureDTO obtenirFacture(Long factureId) throws DentalSoftException {
        return factureService.obtenirFacture(factureId);
    }

    public FactureDTO obtenirFactureParConsultation(Long consultationId) throws DentalSoftException {
        return factureService.obtenirFactureParConsultation(consultationId);
    }

    public List<FactureDTO> listerFactures() throws DentalSoftException {
        return factureService.listerFactures();
    }

    public List<LigneFactureDTO> listerLignesFacture(Long factureId) throws DentalSoftException {
        return factureService.listerLignesFacture(factureId);
    }

    public List<ConsultationFacturableDTO> listerConsultationsFacturables() throws DentalSoftException {
        return factureService.listerConsultationsFacturables();
    }

    public FactureDTO facturerConsultationCloturee(ma.dentalsoft.dto.FacturationClotureDTO dto)
            throws DentalSoftException {
        return factureService.facturerConsultationCloturee(dto);
    }

    public void enregistrerImpression(Long factureId) throws DentalSoftException {
        factureService.enregistrerImpression(factureId);
    }
}
