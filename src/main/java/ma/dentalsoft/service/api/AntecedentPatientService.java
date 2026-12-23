package ma.dentalsoft.service.api;

import ma.dentalsoft.domain.Antecedent;

import java.sql.SQLException;
import java.util.List;

/** Service M3 : gestion des antécédents médicaux affectés à un patient. */
public interface AntecedentPatientService {

    List<Antecedent> listerParPatient(long patientId) throws SQLException;

    void affecter(long patientId, long antecedentId, Long utilisateurId) throws SQLException;

    void dissocier(long patientId, long antecedentId) throws SQLException;
}
