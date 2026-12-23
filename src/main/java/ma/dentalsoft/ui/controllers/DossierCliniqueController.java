package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.DossierMedical;
import ma.dentalsoft.service.DossierMedicalService;

import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/** Contrôleur Swing M5 : consultation et mise à jour des dossiers médicaux cliniques. */
public class DossierCliniqueController {

    private final DossierMedicalService service;

    public DossierCliniqueController() {
        this(ApplicationContext.getInstance().getDossierMedicalService());
    }

    public DossierCliniqueController(DossierMedicalService service) {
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
