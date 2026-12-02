package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Consultation;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

public interface ConsultationRepository {
    Consultation inserer(Connection connection, Consultation consultation) throws SQLException;

    Optional<Consultation> trouverParRdv(Connection connection, long rdvId) throws SQLException;

    Optional<Consultation> trouverSuspendueParDossier(Connection connection, long dossierId)
            throws SQLException;

    Consultation suspendre(Connection connection, long consultationId) throws SQLException;

    Consultation reprendre(Connection connection, long consultationId, long prochainRdvId)
            throws SQLException;
}
