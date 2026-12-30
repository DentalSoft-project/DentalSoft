package ma.dentalsoft.repository.api;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;

/** Lecture des indicateurs financiers et opérationnels M6 ; aucun commit/rollback ici. */
public interface StatistiqueRepository {
    BigDecimal calculerRecettes(Connection cn, LocalDateTime debut, LocalDateTime finExcluse)
            throws SQLException;

    default BigDecimal calculerRecettes(
            Connection cn, LocalDateTime debut, LocalDateTime finExcluse, Long cabinetId) throws SQLException {
        return calculerRecettes(cn, debut, finExcluse);
    }

    long compterFacturesImpayees(Connection cn) throws SQLException;

    default long compterFacturesImpayees(Connection cn, Long cabinetId) throws SQLException {
        return compterFacturesImpayees(cn);
    }

    BigDecimal calculerMontantImpayes(Connection cn) throws SQLException;

    default BigDecimal calculerMontantImpayes(Connection cn, Long cabinetId) throws SQLException {
        return calculerMontantImpayes(cn);
    }

    long compterRdvDuJour(Connection cn, LocalDateTime debutJour, LocalDateTime finJourExcluse)
            throws SQLException;

    default long compterRdvDuJour(
            Connection cn, LocalDateTime debutJour, LocalDateTime finJourExcluse, Long cabinetId) throws SQLException {
        return compterRdvDuJour(cn, debutJour, finJourExcluse);
    }

    long compterPatientsEnAttente(Connection cn, LocalDateTime debutJour, LocalDateTime finJourExcluse)
            throws SQLException;

    default long compterPatientsEnAttente(
            Connection cn, LocalDateTime debutJour, LocalDateTime finJourExcluse, Long cabinetId) throws SQLException {
        return compterPatientsEnAttente(cn, debutJour, finJourExcluse);
    }
}
