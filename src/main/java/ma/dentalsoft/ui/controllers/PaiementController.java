package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.PaiementDTO;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.api.PaiementService;
import ma.dentalsoft.service.impl.PaiementServiceImpl;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M6 : délègue les encaissements et leur historique à {@link PaiementService}. */
public class PaiementController {

    private final PaiementService paiementService;

    public PaiementController() {
        this(new PaiementServiceImpl());
    }

    public PaiementController(PaiementService paiementService) {
        this.paiementService = Objects.requireNonNull(paiementService, "paiementService est obligatoire");
    }

    public PaiementDTO enregistrerPaiement(Long factureId, BigDecimal montant, String mode, String reference)
            throws DentalSoftException {
        return paiementService.enregistrerPaiement(factureId, montant, mode, reference);
    }

    public PaiementDTO obtenirPaiement(Long paiementId) throws DentalSoftException {
        return paiementService.obtenirPaiement(paiementId);
    }

    public List<PaiementDTO> listerPaiementsFacture(Long factureId) throws DentalSoftException {
        return paiementService.listerPaiementsFacture(factureId);
    }
}
