package ma.dentalsoft.service.api;

import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.Intervention;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public interface ConsultationService {

    // US-M5-01
    Consultation demarrerConsultation(Long dossierId, Long medecinId, Long rdvId) throws SQLException;

    Consultation trouverConsultation(Long consultationId) throws SQLException;

    List<Consultation> listerConsultationsDossier(Long dossierId) throws SQLException;

    List<Intervention> listerInterventions(Long consultationId) throws SQLException;

    // US-M5-03
    Intervention ajouterIntervention(Long consultationId, Long acteId, String dent, int quantite)
            throws SQLException;

    default Intervention ajouterIntervention(
            Long consultationId, Long acteId, String dent, int quantite, BigDecimal prixUnitaire)
            throws SQLException {
        return ajouterIntervention(consultationId, acteId, dent, quantite);
    }

    Intervention modifierIntervention(Long consultationId, Long interventionId, String dent, int quantite)
            throws SQLException;

    default Intervention modifierIntervention(
            Long consultationId, Long interventionId, String dent, int quantite, BigDecimal prixUnitaire)
            throws SQLException {
        return modifierIntervention(consultationId, interventionId, dent, quantite);
    }

    void supprimerIntervention(Long consultationId, Long interventionId) throws SQLException;

    // US-M5-04
    BigDecimal calculerTotalConsultation(Long consultationId) throws SQLException;

    Consultation enregistrerObservation(Long consultationId, String observation) throws SQLException;

    Consultation suspendreConsultation(Long consultationId) throws SQLException;

    Consultation reprendreConsultation(Long consultationId, Long prochainRdvId) throws SQLException;

    Consultation terminerConsultation(Long consultationId) throws SQLException;

    Consultation annulerConsultation(Long consultationId) throws SQLException;
}