package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.CreneauDisponibleDTO;
import ma.dentalsoft.dto.JourIndisponibleDTO;
import ma.dentalsoft.service.api.RendezVousService;

import javax.swing.*;
import java.time.LocalDate;
import java.util.List;

public class AgendaController {

    private final RendezVousService service;

    public AgendaController(RendezVousService service) {
        this.service = service;
    }

    public List<CreneauDisponibleDTO> chargerCreneauxDisponibles(Long medecinId, LocalDate date) {
        try {
            return service.getCreneauxDisponibles(medecinId, date);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Erreur : " + e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
            return List.of();
        }
    }

    public void ajouterJourIndisponible(Long medecinId, LocalDate date, String motif) {
        try {
            service.ajouterJourIndisponible(medecinId, date, motif);
            JOptionPane.showMessageDialog(null, "Jour ajouté avec succès.", "Succès", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Erreur : " + e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }
}