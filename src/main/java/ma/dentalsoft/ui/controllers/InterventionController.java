package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.domain.Intervention;
import ma.dentalsoft.service.api.ConsultationService;
import ma.dentalsoft.service.impl.ConsultationServiceImpl;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M5 : gestion des interventions réalisées au cours d'une consultation. */
public class InterventionController {

    private final ConsultationService service;

    public InterventionController() {
        this(new ConsultationServiceImpl());
    }

    public InterventionController(ConsultationService service) {
        this.service = Objects.requireNonNull(service, "service est obligatoire");
    }

    public List<Intervention> lister(Long consultationId) throws SQLException {
        return service.listerInterventions(consultationId);
    }

    public Intervention ajouter(Long consultationId, Long acteId, String dent, int quantite) throws SQLException {
        return service.ajouterIntervention(consultationId, acteId, dent, quantite);
    }

    public Intervention modifier(Long consultationId, Long interventionId, String dent, int quantite)
            throws SQLException {
        return service.modifierIntervention(consultationId, interventionId, dent, quantite);
    }

    public void supprimer(Long consultationId, Long interventionId) throws SQLException {
        service.supprimerIntervention(consultationId, interventionId);
    }

    public BigDecimal calculerTotal(Long consultationId) throws SQLException {
        return service.calculerTotalConsultation(consultationId);
    }
}
