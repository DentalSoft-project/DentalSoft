package ma.dentalsoft.ui.views;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import javax.swing.SwingUtilities;
import ma.dentalsoft.domain.Assurance;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Patient;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.dto.AssuranceDTO;
import ma.dentalsoft.dto.PageResultatDTO;
import ma.dentalsoft.dto.PatientRow;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.service.api.AssuranceService;
import ma.dentalsoft.service.api.PatientService;
import ma.dentalsoft.ui.controllers.PatientController;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MainPanelTest {

    private final SessionManager session = SessionManager.getInstance();

    @AfterEach
    void fermerSession() {
        session.fermer();
    }

    @Test
    void construitLeMenuDuMedecinEtNavigueVersUneEntreeAutorisee() throws Exception {
        Role role = new Role(2L, Role.MEDECIN, "Médecin", Set.of(
                Permission.DASHBOARD_CONSULTER,
                Permission.PATIENTS_CONSULTER,
                Permission.RDV_CONSULTER,
                Permission.AGENDA_CONSULTER,
                Permission.CAISSE_CONSULTER,
                Permission.DOSSIER_CLINIQUE_CONSULTER,
                Permission.CONSULTATIONS_CONSULTER,
                Permission.ORDONNANCES_CONSULTER,
                Permission.CERTIFICATS_CONSULTER));
        session.ouvrir(new Medecin(
                2L, "Test", "Médecin", "medecin-test", "hash", true, role, "Orthodontie"));
        PatientController patientController = creerPatientController();

        SwingUtilities.invokeAndWait(() -> {
            MainPanel panel = new MainPanel(session, () -> { }, null, null, null, patientController);
            assertEquals("ACCUEIL", panel.getPageCourante());

            panel.naviguerVers("PATIENTS");

            assertEquals("PATIENTS", panel.getPageCourante());

            panel.naviguerVers("CONSULTATIONS");

            assertEquals("CONSULTATIONS", panel.getPageCourante());

            panel.naviguerVers("ORDONNANCES");

            assertEquals("ORDONNANCES", panel.getPageCourante());

            panel.naviguerVers("CERTIFICATS");

            assertEquals("CERTIFICATS", panel.getPageCourante());
        });
    }

    private PatientController creerPatientController() {
        PatientService patientService = new PatientService() {
            @Override
            public Patient creerPatient(Patient patient, Long utilisateurId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public List<PatientRow> rechercher(String motCle) {
                return List.of();
            }

            @Override
            public PageResultatDTO<PatientRow> rechercherPaginer(
                    String motCle, int page, int taillePage) {
                return new PageResultatDTO<>(List.of(), 0, page, taillePage);
            }
        };
        AssuranceService assuranceService = new AssuranceService() {
            @Override
            public List<AssuranceDTO> listerAssurances() {
                return List.of();
            }

            @Override
            public List<Assurance> lister() {
                return List.of();
            }

            @Override
            public void ajouter(Assurance assurance, Long userId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void modifier(Assurance assurance, Long userId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void supprimer(Long id, Long userId) {
                throw new UnsupportedOperationException();
            }
        };
        return new PatientController(patientService, assuranceService, session);
    }
}
