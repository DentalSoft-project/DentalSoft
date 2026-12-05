package ma.dentalsoft.ui.views;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import ma.dentalsoft.domain.Admin;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import org.junit.jupiter.api.Test;

class UtilisateursCsvExportTest {

    @Test
    void exporteUnCsvUtf8AvecBomPourLesAccentsEtLesTableurs() throws Exception {
        Utilisateur utilisateur = new Admin(
                1L, "El Amrani", "Yassine", "admin", "hash", true,
                new Role(1L, Role.ADMIN, "Administrateur", Set.of()));
        utilisateur.setCin("CIN-001");
        utilisateur.setEmail("yassine@example.test");

        StringWriter sortie = new StringWriter();
        UtilisateursPanel.ecrireCsv(sortie, List.of(utilisateur));

        byte[] contenu = sortie.toString().getBytes(StandardCharsets.UTF_8);
        assertArrayEquals(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF},
                new byte[] {contenu[0], contenu[1], contenu[2]});
        String csv = new String(contenu, StandardCharsets.UTF_8);
        assertTrue(csv.contains("Nom;Prénom;CIN;Spécialité;Identifiant;E-mail;Rôle;Statut"));
        assertTrue(csv.contains("\"El Amrani\";\"Yassine\";\"CIN-001\""));
        assertTrue(csv.contains("\"Administrateur\";\"Actif\""));
    }

    @Test
    void echappeLesSeparateursEtGuillemetsDansLesValeurs() throws Exception {
        Utilisateur utilisateur = new Admin(
                1L, "Nom; \"Cabinet\"", "Prénom", "admin", "hash", false,
                new Role(1L, Role.ADMIN, "Administrateur", Set.of()));

        StringWriter sortie = new StringWriter();
        UtilisateursPanel.ecrireCsv(sortie, List.of(utilisateur));

        assertTrue(sortie.toString().contains("\"Nom; \"\"Cabinet\"\"\""));
        assertTrue(sortie.toString().endsWith("\"Inactif\"" + System.lineSeparator()));
    }
}
