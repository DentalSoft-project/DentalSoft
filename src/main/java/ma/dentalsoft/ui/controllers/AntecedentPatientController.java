package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.domain.Antecedent;
import ma.dentalsoft.service.api.AntecedentPatientService;
import ma.dentalsoft.service.impl.AntecedentPatientServiceImpl;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M3 : gestion des antécédents médicaux associés à un patient. */
public class AntecedentPatientController {

    private final AntecedentPatientService service;

    public AntecedentPatientController() {
        this(new AntecedentPatientServiceImpl());
    }

    public AntecedentPatientController(AntecedentPatientService service) {
        this.service = Objects.requireNonNull(service, "service est obligatoire");
    }

    public List<Antecedent> listerParPatient(long patientId) throws SQLException {
        return service.listerParPatient(patientId);
    }

    public void affecter(long patientId, long antecedentId, Long utilisateurId) throws SQLException {
        service.affecter(patientId, antecedentId, utilisateurId);
    }

    public void dissocier(long patientId, long antecedentId) throws SQLException {
        service.dissocier(patientId, antecedentId);
    }
}
