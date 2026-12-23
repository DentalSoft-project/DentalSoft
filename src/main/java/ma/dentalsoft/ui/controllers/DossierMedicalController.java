package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.DossierMedical;
import ma.dentalsoft.service.DossierMedicalService;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/** Contrôleur Swing M3 : gestion des dossiers médicaux patients. */
public class DossierMedicalController {

    private final DossierMedicalService service;

    public DossierMedicalController() {
        this(ApplicationContext.getInstance().getDossierMedicalService());
    }

    public DossierMedicalController(DossierMedicalService service) {
        this.service = Objects.requireNonNull(service, "service est obligatoire");
    }

    public DossierMedical creer(DossierMedical dossier) throws SQLException {
        return service.creer(dossier);
    }

    public DossierMedical enregistrerNotes(long dossierId, long patientId, String notes, Long utilisateurId)
            throws SQLException {
        return service.enregistrerNotes(dossierId, patientId, notes, utilisateurId);
    }

    public Optional<DossierMedical> trouverParPatient(long patientId) throws SQLException {
        return service.trouverParPatient(patientId);
    }
}
