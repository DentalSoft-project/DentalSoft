package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.service.api.RendezVousService;

import javax.swing.*;
import java.time.LocalDate;
import java.util.List;

/**
 * Contrôleur pour la gestion des rendez-vous.
 * Fait le lien entre la vue (RendezVousPanel) et le service.
 */
public class RendezVousController {

    private final RendezVousService rendezVousService;

    public RendezVousController(RendezVousService rendezVousService) {
        this.rendezVousService = rendezVousService;
    }

    /**
     * Permet de récupérer le service (utile pour ouvrir le dialogue de création).
     */
    public RendezVousService getService() {
        return rendezVousService;
    }

    /**
     * Charge les RDV d'un médecin pour une période donnée.
     */
    public List<RendezVousRow> chargerRendezVous(Long medecinId, LocalDate dateDebut, LocalDate dateFin) {
        try {
            return rendezVousService.getRendezVousParPeriode(medecinId, dateDebut, dateFin);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                    "Erreur lors du chargement des RDV : " + e.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
            return List.of();
        }
    }

    /**
     * Change le statut d'un RDV.
     */
    public void changerStatut(Long rdvId, String nouveauStatut) {
        try {
            rendezVousService.changerStatut(rdvId, nouveauStatut);
            JOptionPane.showMessageDialog(null, "Statut mis à jour avec succès.",
                    "Succès", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                    "Erreur lors du changement de statut : " + e.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Marque l'arrivée d'un patient.
     */
    public void marquerArrivee(Long rdvId) {
        try {
            rendezVousService.marquerArrivee(rdvId);
            JOptionPane.showMessageDialog(null, "Arrivée enregistrée.",
                    "Succès", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                    "Erreur lors du marquage d'arrivée : " + e.getMessage(),
                    "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }
}