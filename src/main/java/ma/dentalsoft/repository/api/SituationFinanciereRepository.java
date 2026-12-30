package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.SituationFinanciere;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Connexion fournie par le service ; aucun commit/rollback dans le repository. */
public interface SituationFinanciereRepository {
    Optional<SituationFinanciere> trouverParId(Connection cn, long sfId) throws SQLException;

    Optional<SituationFinanciere> trouverParDossier(Connection cn, long dossierId) throws SQLException;

    Optional<SituationFinanciere> verrouillerParId(Connection cn, long sfId) throws SQLException;

    List<SituationFinanciere> listerToutes(Connection cn) throws SQLException;

    default List<SituationFinanciere> listerToutes(Connection cn, Long cabinetId) throws SQLException {
        return listerToutes(cn);
    }

    void reinitialiser(Connection cn, long sfId, long modifiePar) throws SQLException;
}
