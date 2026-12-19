package ma.dentalsoft.ui.theme;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class UserAppearancePrefsTest {

    @Test
    void enregistreRecadreEnCarreEtSupprimeLaPhotoDeProfil(@TempDir Path tempDir) throws Exception {
        String loginTest = "test.avatar.unit." + System.nanoTime();
        BufferedImage rect = new BufferedImage(420, 260, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rect.createGraphics();
        g.setColor(new Color(0x1F4E79));
        g.fillRect(0, 0, 420, 260);
        g.dispose();

        File source = tempDir.resolve("photo-source.png").toFile();
        ImageIO.write(rect, "png", source);

        try {
            BufferedImage enregistree = UserAppearancePrefs.enregistrerAvatar(loginTest, source);
            assertNotNull(enregistree);
            assertEquals(256, enregistree.getWidth());
            assertEquals(256, enregistree.getHeight());
            assertNotNull(UserAppearancePrefs.chargerAvatar(loginTest));
        } finally {
            UserAppearancePrefs.supprimerAvatar(loginTest);
        }
        assertNull(UserAppearancePrefs.chargerAvatar(loginTest));
    }
}
