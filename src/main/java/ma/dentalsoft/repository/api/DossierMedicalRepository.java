package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.DossierMedical;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

public interface DossierMedicalRepository {
    DossierMedical inserer(Connection connection, DossierMedical dossier) throws SQLException;

    Optional<DossierMedical> trouverParPatientId(Connection connection, long patientId)
            throws SQLException;

    default Optional<Long> trouverPatientIdParDossierId(Connection connection, long dossierId)
            throws SQLException {
        return Optional.empty();
    }

    DossierMedical mettreAJour(Connection connection, DossierMedical dossier) throws SQLException;
}
