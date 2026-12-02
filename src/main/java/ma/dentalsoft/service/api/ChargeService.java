package ma.dentalsoft.service.api;

import ma.dentalsoft.dto.ChargeDTO;
import ma.dentalsoft.exceptions.DentalSoftException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface ChargeService {

    /**
     * Enregistre une charge du cabinet (réservé au Médecin selon la matrice §1.4.1).
     * N'affecte jamais les factures ni les situations financières des patients (BF-32).
     */
    ChargeDTO enregistrerCharge(String titre, String description, BigDecimal montant, LocalDateTime dateCharge)
            throws DentalSoftException;

    /** Retourne une charge par son identifiant (réservé au Médecin). */
    ChargeDTO obtenirCharge(Long chargeId) throws DentalSoftException;

    /** Liste toutes les charges du cabinet, de la plus récente à la plus ancienne (réservé au Médecin). */
    List<ChargeDTO> listerToutesCharges() throws DentalSoftException;

    /** Liste les charges sur une période [dateDebut, dateFin] incluse (réservé au Médecin). */
    List<ChargeDTO> listerChargesParPeriode(LocalDate dateDebut, LocalDate dateFin) throws DentalSoftException;

    /** Calcule le total des charges sur une période [dateDebut, dateFin] incluse (réservé au Médecin). */
    BigDecimal calculerTotalCharges(LocalDate dateDebut, LocalDate dateFin) throws DentalSoftException;
}
