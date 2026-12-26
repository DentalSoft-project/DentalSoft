package ma.dentalsoft.service.api;

import ma.dentalsoft.dto.ApercuFactureDTO;
import ma.dentalsoft.dto.ConsultationFacturableDTO;
import ma.dentalsoft.dto.ConsultationMontantsDTO;
import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.LigneFactureDTO;
import ma.dentalsoft.exceptions.DentalSoftException;

import java.util.List;

public interface FactureService {

    /**
     * Prépare le montant depuis les interventions M5, sans créer de facture.
     * L'existence, la validation et la présence d'interventions ne sont pas
     * encore garanties par M5 : cet aperçu ne permet pas la facturation.
     */
    ApercuFactureDTO previsualiserFacture(Long consultationId) throws DentalSoftException;

    /**
     * Crée un brouillon de facture et ses lignes figées depuis une consultation TERMINEE persistée.
     * Le numéro est fourni explicitement : aucune convention automatique imposée.
     * Le total est recalculé en transaction, jamais repris depuis l'aperçu mémoire.
     */
    FactureDTO genererBrouillon(Long consultationId, String numero) throws DentalSoftException;

    /**
     * Crée un brouillon de facture et ses lignes figées directement depuis le DTO consultation M5
     * (prêt pour le contrat ConsultationFacturableDTO).
     */
    FactureDTO genererBrouillonDepuisConsultation(ConsultationMontantsDTO consultation, String numero)
            throws DentalSoftException;

    /** Valide une facture BROUILLON et met à jour la situation financière associée. */
    FactureDTO validerFacture(Long factureId) throws DentalSoftException;

    /** Annule une facture sans paiement enregistré en exigeant un motif. */
    FactureDTO annulerFacture(Long factureId, String motifAnnulation) throws DentalSoftException;

    /** Retourne une facture par son identifiant. */
    FactureDTO obtenirFacture(Long factureId) throws DentalSoftException;

    /** Retourne la facture associée à une consultation. */
    FactureDTO obtenirFactureParConsultation(Long consultationId) throws DentalSoftException;

    /** Liste les factures existantes, de la plus récente à la plus ancienne. */
    List<FactureDTO> listerFactures() throws DentalSoftException;

    /** Retourne les lignes figées d'une facture ordonnées par position. */
    List<LigneFactureDTO> listerLignesFacture(Long factureId) throws DentalSoftException;

    /** Liste les consultations TERMINEE disponibles pour la facturation (tables principale et module M5). */
    default List<ConsultationFacturableDTO> listerConsultationsFacturables() throws DentalSoftException {
        return List.of();
    }

    /**
     * Facturation automatique à la clôture d'une consultation (§4) :
     * empêche la double facturation, met à jour la situation financière,
     * génère automatiquement la facture et notifie toutes les secrétaires du médecin.
     */
    default FactureDTO facturerConsultationCloturee(ma.dentalsoft.dto.FacturationClotureDTO dto)
            throws DentalSoftException {
        throw new UnsupportedOperationException("Non implémenté.");
    }

    /** Enregistre une impression de facture (compteur dashboard secrétaire). */
    default void enregistrerImpression(Long factureId) throws DentalSoftException {
    }
}
