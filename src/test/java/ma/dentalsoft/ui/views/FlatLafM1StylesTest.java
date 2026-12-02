package ma.dentalsoft.ui.views;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.ui.FlatStylingSupport.StyleableUI;
import java.awt.Component;
import java.awt.Container;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import ma.dentalsoft.ui.theme.UiTheme;
import org.junit.jupiter.api.Test;

class FlatLafM1StylesTest {

    @Test
    void lesStylesDesBoutonsDeConnexionSontConnusDeFlatLaf() throws Exception {
        UiTheme.install();
        SwingUtilities.invokeAndWait(() -> {
            LoginPanel panel = new LoginPanel(null, () -> { });
            verifierStyles(panel);
            JPanel dangerButton = new JPanel();
            dangerButton.add(M1UiStyling.dangerButton("Supprimer"));
            verifierStyles(dangerButton);
        });
    }

    private static void verifierStyles(Container parent) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JButton button) {
                Object value = button.getClientProperty(FlatClientProperties.STYLE);
                if (value instanceof Map<?, ?> style) {
                    var supported = ((StyleableUI) button.getUI())
                            .getStyleableInfos(button).keySet();
                    for (Object property : style.keySet()) {
                        assertTrue(supported.contains(property),
                                () -> "Propriété FlatLaf inconnue : " + property
                                        + "; propriétés prises en charge : " + supported
                                        + "; UI : " + button.getUI().getClass().getName());
                    }
                }
            }
            if (component instanceof Container child) {
                verifierStyles(child);
            }
        }
    }
}
