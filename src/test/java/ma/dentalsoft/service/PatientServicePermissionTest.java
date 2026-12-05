package ma.dentalsoft.service;

import java.util.Set;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Secretaire;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.impl.PatientServiceImpl;
import ma.dentalsoft.session.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PatientServicePermissionTest {

    @AfterEach
    void fermerSession() {
        SessionManager.getInstance().fermer();
    }

    @Test
    void permissionDeConsultationNePermetPasDeCreerUnPatient() {
        var role = new Role(
                1L, Role.SECRETAIRE, "Secrétaire", Set.of(Permission.PATIENTS_CONSULTER));
        var utilisateur = new Secretaire(
                1L, "Test", "Secrétaire", "test", "hash", true, role, null, null);
        SessionManager.getInstance().ouvrir(utilisateur);
        var service = new PatientServiceImpl(null, null);

        var exception = assertThrows(
                DentalSoftException.class, () -> service.creerPatient(null, 1L));
        assertEquals("Cette action n'est pas autorisée pour votre rôle.", exception.getMessage());
    }
}
