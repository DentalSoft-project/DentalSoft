package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.CertificatMedicalDTO;
import ma.dentalsoft.dto.CertificatMedicalSaisieDTO;
import ma.dentalsoft.service.CertificatMedicalService;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M5 : création, consultation, modification et annulation de certificats médicaux. */
public class CertificatMedicalController {

    private final CertificatMedicalService service;

    public CertificatMedicalController() {
        this(new CertificatMedicalService());
    }

    public CertificatMedicalController(CertificatMedicalService service) {
        this.service = Objects.requireNonNull(service, "service est obligatoire");
    }

    public CertificatMedicalDTO creer(CertificatMedicalSaisieDTO saisie) throws SQLException {
        return service.creer(saisie);
    }

    public CertificatMedicalDTO trouverParId(long certificatId) throws SQLException {
        return service.trouverParId(certificatId);
    }

    public List<CertificatMedicalDTO> listerParDossier(long dossierId) throws SQLException {
        return service.listerParDossier(dossierId);
    }

    public List<CertificatMedicalDTO> listerParConsultation(long consultationId) throws SQLException {
        return service.listerParConsultation(consultationId);
    }

    public CertificatMedicalDTO modifier(long certificatId, CertificatMedicalSaisieDTO saisie) throws SQLException {
        return service.modifier(certificatId, saisie);
    }

    public CertificatMedicalDTO annuler(long certificatId, String motif) throws SQLException {
        return service.annuler(certificatId, motif);
    }
}
