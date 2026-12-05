package ma.dentalsoft.ui.views;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import javax.swing.SwingUtilities;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.session.SessionManager;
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

        SwingUtilities.invokeAndWait(() -> {
            MainPanel panel = new MainPanel(session, () -> { }, null, null, null);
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
}
