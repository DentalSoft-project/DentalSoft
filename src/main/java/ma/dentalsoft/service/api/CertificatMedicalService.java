package ma.dentalsoft.service.api;

import ma.dentalsoft.dto.CertificatMedicalDTO;
import ma.dentalsoft.dto.CertificatMedicalSaisieDTO;

import java.sql.SQLException;
import java.util.List;

public interface CertificatMedicalService {
    CertificatMedicalDTO creer(CertificatMedicalSaisieDTO saisie) throws SQLException;

    CertificatMedicalDTO trouverParId(long certificatId) throws SQLException;

    List<CertificatMedicalDTO> listerParDossier(long dossierId) throws SQLException;

    List<CertificatMedicalDTO> listerParConsultation(long consultationId) throws SQLException;

    CertificatMedicalDTO modifier(long certificatId, CertificatMedicalSaisieDTO saisie)
            throws SQLException;

    CertificatMedicalDTO annuler(long certificatId, String motif) throws SQLException;
}
