package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.CertificatMedical;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface CertificatMedicalRepository {
    CertificatMedical inserer(Connection connection, CertificatMedical certificat) throws SQLException;

    Optional<CertificatMedical> trouverParId(Connection connection, long certificatId)
            throws SQLException;

    List<CertificatMedical> listerParDossier(Connection connection, long dossierId) throws SQLException;

    List<CertificatMedical> listerParConsultation(Connection connection, long consultationId)
            throws SQLException;

    CertificatMedical modifier(Connection connection, CertificatMedical certificat) throws SQLException;

    CertificatMedical annuler(Connection connection, long certificatId, String motif, Long modifiePar)
            throws SQLException;
}
