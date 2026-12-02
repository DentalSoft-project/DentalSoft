package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Charge;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Connexion fournie par le service ; aucun commit/rollback dans le repository. */
public interface ChargeRepository {
    long obtenirCabinetId(Connection cn, long utilisateurId) throws SQLException;

    Charge inserer(Connection cn, Charge charge) throws SQLException;

    Optional<Charge> trouverParId(Connection cn, long chargeId) throws SQLException;

    List<Charge> listerToutes(Connection cn) throws SQLException;

    List<Charge> listerParPeriode(Connection cn, LocalDateTime debut, LocalDateTime finExcluse)
            throws SQLException;

    BigDecimal calculerTotalParPeriode(Connection cn, LocalDateTime debut, LocalDateTime finExcluse)
            throws SQLException;
}
