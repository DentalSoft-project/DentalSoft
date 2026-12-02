package ma.dentalsoft.service.api;

import ma.dentalsoft.dto.PaiementDTO;
import ma.dentalsoft.exceptions.DentalSoftException;

import java.math.BigDecimal;
import java.util.List;

public interface PaiementService {

    /**
     * Enregistre un paiement sur une facture VALIDEE dans une transaction atomique :
     * insertion du paiement, mise à jour de la situation financière et création du revenu associé.
     * Refuse tout montant nul/négatif, tout trop-perçu et toute référence déjà encaissée.
     */
    PaiementDTO enregistrerPaiement(Long factureId, BigDecimal montant, String mode, String reference)
            throws DentalSoftException;

    /** Retourne un paiement par son identifiant. */
    PaiementDTO obtenirPaiement(Long paiementId) throws DentalSoftException;

    /** Liste les paiements enregistrés pour une facture, par ordre chronologique. */
    List<PaiementDTO> listerPaiementsFacture(Long factureId) throws DentalSoftException;
}
