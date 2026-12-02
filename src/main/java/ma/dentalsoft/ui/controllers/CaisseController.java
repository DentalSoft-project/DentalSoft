package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.PaiementDTO;
import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.api.FactureService;
import ma.dentalsoft.service.api.PaiementService;
import ma.dentalsoft.service.api.StatistiqueService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Contrôleur Swing M6 : orchestre les opérations de l'écran caisse
 * (factures à encaisser, paiements et synthèse de caisse).
 */
public class CaisseController {

    private final FactureService factureService;
    private final PaiementService paiementService;
    private final StatistiqueService statistiqueService;

    public CaisseController(FactureService factureService,
                            PaiementService paiementService,
                            StatistiqueService statistiqueService) {
        this.factureService = Objects.requireNonNull(factureService, "factureService est obligatoire");
        this.paiementService = Objects.requireNonNull(paiementService, "paiementService est obligatoire");
        this.statistiqueService = Objects.requireNonNull(statistiqueService, "statistiqueService est obligatoire");
    }

    public List<FactureDTO> listerFactures() throws DentalSoftException {
        return factureService.listerFactures();
    }

    public FactureDTO obtenirFacture(Long factureId) throws DentalSoftException {
        return factureService.obtenirFacture(factureId);
    }

    public PaiementDTO encaisser(Long factureId, BigDecimal montant, String mode, String reference)
            throws DentalSoftException {
        return paiementService.enregistrerPaiement(factureId, montant, mode, reference);
    }

    public List<PaiementDTO> listerPaiementsFacture(Long factureId) throws DentalSoftException {
        return paiementService.listerPaiementsFacture(factureId);
    }

    public StatistiqueDTO obtenirSyntheseDuJour() throws DentalSoftException {
        return statistiqueService.obtenirTableauDeBordDuJour();
    }

    public StatistiqueDTO obtenirSynthesePeriode(LocalDate dateDebut, LocalDate dateFin)
            throws DentalSoftException {
        return statistiqueService.obtenirStatistiques(dateDebut, dateFin);
    }
}
