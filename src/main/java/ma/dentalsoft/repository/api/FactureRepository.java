package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Facture;
import ma.dentalsoft.domain.LigneFacture;
import ma.dentalsoft.dto.ConsultationFacturableDTO;
import ma.dentalsoft.dto.ConsultationMontantsDTO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Connexion fournie par le service ; aucun commit/rollback dans le repository. */
public interface FactureRepository {
    Optional<ConsultationMontantsDTO> verrouillerConsultation(Connection cn, long consultationId)
            throws SQLException;

    Optional<Facture> trouverParConsultation(Connection cn, long consultationId) throws SQLException;

    Optional<Facture> trouverParId(Connection cn, long factureId) throws SQLException;

    Optional<Facture> verrouillerFacture(Connection cn, long factureId) throws SQLException;

    List<Facture> listerToutes(Connection cn) throws SQLException;

    default List<Facture> listerToutes(Connection cn, Long cabinetId) throws SQLException {
        return listerToutes(cn);
    }

    long obtenirSituationFinanciere(Connection cn, long dossierId, long auteurId) throws SQLException;

    Facture inserer(Connection cn, Facture facture) throws SQLException;

    void insererLignes(Connection cn, List<LigneFacture> lignes) throws SQLException;

    List<LigneFacture> listerLignes(Connection cn, long factureId) throws SQLException;

    BigDecimal calculerTotalPaye(Connection cn, long factureId) throws SQLException;

    void valider(Connection cn, long factureId, long modifiePar) throws SQLException;

    void annuler(Connection cn, long factureId, String motifAnnulation, long modifiePar) throws SQLException;

    void ajusterSituationFinanciere(Connection cn, long sfId, BigDecimal deltaTotalActes, long modifiePar)
            throws SQLException;

    default List<ConsultationFacturableDTO> listerConsultationsFacturables(Connection cn) throws SQLException {
        return List.of();
    }

    default List<ConsultationFacturableDTO> listerConsultationsFacturables(Connection cn, Long cabinetId)
            throws SQLException {
        return listerConsultationsFacturables(cn);
    }

    default void enregistrerImpression(Connection cn, long factureId, long modifiePar) throws SQLException {
    }
}
