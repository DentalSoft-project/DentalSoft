package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.DossierMedical;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

public interface DossierMedicalRepository {
    DossierMedical inserer(Connection connection, DossierMedical dossier) throws SQLException;

    Optional<DossierMedical> trouverParPatientId(Connection connection, long patientId)
            throws SQLException;

    DossierMedical mettreAJour(Connection connection, DossierMedical dossier) throws SQLException;

    int purgerInactifs(Connection connection, LocalDateTime dateLimite, long annees) throws SQLException;
}
