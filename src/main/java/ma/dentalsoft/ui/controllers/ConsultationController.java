package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.Intervention;
import ma.dentalsoft.service.api.ConsultationService;
import ma.dentalsoft.service.impl.ConsultationServiceImpl;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M5 : cycle de vie des consultations et interventions cliniques. */
public class ConsultationController {

    private final ConsultationService service;

    public ConsultationController() {
        this(new ConsultationServiceImpl());
    }

    public ConsultationController(ConsultationService service) {
        this.service = Objects.requireNonNull(service, "service est obligatoire");
    }

    public Consultation demarrerConsultation(Long dossierId, Long medecinId, Long rdvId) throws SQLException {
        return service.demarrerConsultation(dossierId, medecinId, rdvId);
    }

    public Consultation trouverConsultation(Long consultationId) throws SQLException {
        return service.trouverConsultation(consultationId);
    }

    public List<Consultation> listerConsultationsDossier(Long dossierId) throws SQLException {
        return service.listerConsultationsDossier(dossierId);
    }

    public List<Intervention> listerInterventions(Long consultationId) throws SQLException {
        return service.listerInterventions(consultationId);
    }

    public Intervention ajouterIntervention(Long consultationId, Long acteId, String dent, int quantite)
            throws SQLException {
        return service.ajouterIntervention(consultationId, acteId, dent, quantite);
    }

    public Intervention ajouterIntervention(
            Long consultationId, Long acteId, String dent, int quantite, BigDecimal prixUnitaire)
            throws SQLException {
        return service.ajouterIntervention(consultationId, acteId, dent, quantite, prixUnitaire);
    }

    public Intervention modifierIntervention(Long consultationId, Long interventionId, String dent, int quantite)
            throws SQLException {
        return service.modifierIntervention(consultationId, interventionId, dent, quantite);
    }

    public Intervention modifierIntervention(
            Long consultationId, Long interventionId, String dent, int quantite, BigDecimal prixUnitaire)
            throws SQLException {
        return service.modifierIntervention(consultationId, interventionId, dent, quantite, prixUnitaire);
    }

    public void supprimerIntervention(Long consultationId, Long interventionId) throws SQLException {
        service.supprimerIntervention(consultationId, interventionId);
    }

    public BigDecimal calculerTotalConsultation(Long consultationId) throws SQLException {
        return service.calculerTotalConsultation(consultationId);
    }

    public Consultation enregistrerObservation(Long consultationId, String observation) throws SQLException {
        return service.enregistrerObservation(consultationId, observation);
    }

    public Consultation suspendreConsultation(Long consultationId) throws SQLException {
        return service.suspendreConsultation(consultationId);
    }

    public Consultation reprendreConsultation(Long consultationId, Long prochainRdvId) throws SQLException {
        return service.reprendreConsultation(consultationId, prochainRdvId);
    }

    public Consultation terminerConsultation(Long consultationId) throws SQLException {
        return service.terminerConsultation(consultationId);
    }

    public Consultation annulerConsultation(Long consultationId) throws SQLException {
        return service.annulerConsultation(consultationId);
    }
}
