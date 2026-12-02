package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Ordonnance;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface OrdonnanceRepository {
    Ordonnance inserer(Connection connection, Ordonnance ordonnance) throws SQLException;

    Optional<Ordonnance> trouverParId(Connection connection, long ordonnanceId) throws SQLException;

    List<Ordonnance> listerParDossier(Connection connection, long dossierId) throws SQLException;

    List<Ordonnance> listerParConsultation(Connection connection, long consultationId) throws SQLException;

    Ordonnance modifier(Connection connection, Ordonnance ordonnance) throws SQLException;

    Ordonnance annuler(Connection connection, long ordonnanceId, String motif, Long modifiePar)
            throws SQLException;
}
