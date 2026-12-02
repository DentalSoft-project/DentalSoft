package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.ChargeDTO;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.api.ChargeService;
import ma.dentalsoft.service.impl.ChargeServiceImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M6 : gestion des charges du cabinet via {@link ChargeService}. */
public class ChargeController {

    private final ChargeService chargeService;

    public ChargeController() {
        this(new ChargeServiceImpl());
    }

    public ChargeController(ChargeService chargeService) {
        this.chargeService = Objects.requireNonNull(chargeService, "chargeService est obligatoire");
    }

    public ChargeDTO enregistrerCharge(String titre, String description, BigDecimal montant, LocalDateTime dateCharge)
            throws DentalSoftException {
        return chargeService.enregistrerCharge(titre, description, montant, dateCharge);
    }

    public ChargeDTO obtenirCharge(Long chargeId) throws DentalSoftException {
        return chargeService.obtenirCharge(chargeId);
    }

    public List<ChargeDTO> listerToutesCharges() throws DentalSoftException {
        return chargeService.listerToutesCharges();
    }

    public List<ChargeDTO> listerChargesParPeriode(LocalDate dateDebut, LocalDate dateFin)
            throws DentalSoftException {
        return chargeService.listerChargesParPeriode(dateDebut, dateFin);
    }

    public BigDecimal calculerTotalCharges(LocalDate dateDebut, LocalDate dateFin) throws DentalSoftException {
        return chargeService.calculerTotalCharges(dateDebut, dateFin);
    }
}
