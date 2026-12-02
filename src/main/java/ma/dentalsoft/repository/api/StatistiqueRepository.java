package ma.dentalsoft.repository.api;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;

/** Lecture des indicateurs financiers et opérationnels M6 ; aucun commit/rollback ici. */
public interface StatistiqueRepository {
    BigDecimal calculerRecettes(Connection cn, LocalDateTime debut, LocalDateTime finExcluse)
            throws SQLException;

    BigDecimal calculerCharges(Connection cn, LocalDateTime debut, LocalDateTime finExcluse)
            throws SQLException;

    long compterFacturesImpayees(Connection cn) throws SQLException;

    BigDecimal calculerMontantImpayes(Connection cn) throws SQLException;

    long compterRdvDuJour(Connection cn, LocalDateTime debutJour, LocalDateTime finJourExcluse)
            throws SQLException;

    long compterPatientsEnAttente(Connection cn, LocalDateTime debutJour, LocalDateTime finJourExcluse)
            throws SQLException;
}
