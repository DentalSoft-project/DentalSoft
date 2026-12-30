package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.Intervention;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface ConsultationModuleRepository {
    Consultation inserer(Consultation consultation) throws SQLException;

    Optional<Consultation> trouverParId(long consultationId) throws SQLException;

    Optional<Consultation> trouverParRdv(long rdvId) throws SQLException;

    List<Consultation> listerParDossier(long dossierId) throws SQLException;

    Consultation changerStatut(long consultationId, String statut, String... statutsAutorises)
            throws SQLException;

    Consultation reprendre(long consultationId, long prochainRdvId) throws SQLException;

    Consultation enregistrerObservation(long consultationId, String observation) throws SQLException;

    Intervention insererIntervention(Intervention intervention) throws SQLException;

    default Intervention modifierIntervention(long consultationId, long interventionId, String dent, int quantite)
            throws SQLException {
        throw new UnsupportedOperationException("Modification d'intervention non supportée.");
    }

    default Intervention modifierIntervention(
            long consultationId, long interventionId, String dent, int quantite, BigDecimal prixUnitaire)
            throws SQLException {
        return modifierIntervention(consultationId, interventionId, dent, quantite);
    }

    default void supprimerIntervention(long consultationId, long interventionId) throws SQLException {
        throw new UnsupportedOperationException("Suppression d'intervention non supportée.");
    }

    List<Intervention> listerInterventions(long consultationId) throws SQLException;

    BigDecimal calculerTotal(long consultationId) throws SQLException;

    /**
     * Retourne le statut du rendez-vous s'il existe dans la table rdv.
     * Par défaut vide pour les implémentations en mémoire.
     */
    default Optional<String> trouverStatutRdv(long rdvId) throws SQLException {
        return Optional.empty();
    }
}
