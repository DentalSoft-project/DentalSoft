package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Paiement;
import ma.dentalsoft.domain.Revenu;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Connexion fournie par le service ; aucun commit/rollback dans le repository. */
public interface PaiementRepository {
    Optional<Paiement> trouverParReference(Connection cn, String reference) throws SQLException;

    Optional<Paiement> trouverParId(Connection cn, long paiementId) throws SQLException;

    List<Paiement> listerParFacture(Connection cn, long factureId) throws SQLException;

    Paiement inserer(Connection cn, Paiement paiement) throws SQLException;

    void crediterSituationFinanciere(Connection cn, long sfId, BigDecimal montant, long modifiePar)
            throws SQLException;

    long obtenirCabinetId(Connection cn, long utilisateurId) throws SQLException;

    void insererRevenu(Connection cn, Revenu revenu) throws SQLException;
}
