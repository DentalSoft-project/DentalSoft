package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.CertificatMedicalDTO;
import ma.dentalsoft.dto.OrdonnanceDTO;
import ma.dentalsoft.service.CertificatMedicalService;
import ma.dentalsoft.service.OrdonnanceService;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M3 : vue consolidée des documents médicaux d'un dossier (ordonnances et certificats). */
public class DocumentMedicalController {

    private final OrdonnanceService ordonnanceService;
    private final CertificatMedicalService certificatService;

    public DocumentMedicalController() {
        this(new OrdonnanceService(), new CertificatMedicalService());
    }

    public DocumentMedicalController(
            OrdonnanceService ordonnanceService,
            CertificatMedicalService certificatService) {
        this.ordonnanceService = Objects.requireNonNull(ordonnanceService, "ordonnanceService est obligatoire");
        this.certificatService = Objects.requireNonNull(certificatService, "certificatService est obligatoire");
    }

    public List<OrdonnanceDTO> listerOrdonnancesDossier(long dossierId) throws SQLException {
        return ordonnanceService.listerParDossier(dossierId);
    }

    public List<CertificatMedicalDTO> listerCertificatsDossier(long dossierId) throws SQLException {
        return certificatService.listerParDossier(dossierId);
    }
}
