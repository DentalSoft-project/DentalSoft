package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.service.api.RendezVousService;
import java.time.LocalDate;

/**
 * Contrôleur pour la gestion des indisponibilités (jours bloqués).
 */
public class IndisponibiliteController {

    private final RendezVousService service;

    public IndisponibiliteController(RendezVousService service) {
        this.service = service;
    }

    /**
     * Ajoute un jour d'indisponibilité pour un médecin.
     */
    public void ajouter(Long medecinId, LocalDate date, String motif) {
        try {
            service.ajouterJourIndisponible(medecinId, date, motif);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    /**
     * Supprime un jour d'indisponibilité par son ID.
     */
    public void supprimer(Long jourIndisponibleId) {
        try {
            service.supprimerJourIndisponible(jourIndisponibleId);
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }
}