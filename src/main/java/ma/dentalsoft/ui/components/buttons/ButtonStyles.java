
package ma.dentalsoft.ui.components.buttons;

import com.formdev.flatlaf.FlatClientProperties;
import ma.dentalsoft.ui.theme.UiColors;

import javax.swing.JButton;
import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

/**
 * Standard DentalSoft button styles.
 *
 * Colors follow the approved visual identity.
 * Additional shades and dimensions are initial values
 * to validate against the Stitch mockups.
 */
public final class ButtonStyles {

    private static final Color WHITE = Color.WHITE;

    // Provisional neutral from the visual style guide.
    private static final Color INVERTED_BACKGROUND =
            new Color(0x252B30);

    public static final ButtonStyle PRIMARY = button ->
            applyStyle(
                    button,
                    UiColors.PRIMARY,
                    WHITE
            );

    public static final ButtonStyle SECONDARY = button ->
            applyStyle(
                    button,
                    new Color(0x0D8077),
                    WHITE
            );

    public static final ButtonStyle INVERTED = button ->
            applyStyle(
                    button,
                    INVERTED_BACKGROUND,
                    WHITE
            );

    public static final ButtonStyle OUTLINED = button -> {
            applyStyle(
                    button,
                    WHITE,
                    UiColors.PRIMARY
            );
            @SuppressWarnings("unchecked")
            Map<String, Object> style = (Map<String, Object>) button.getClientProperty(FlatClientProperties.STYLE);
            style.put("borderColor", new Color(0xC3D5E7));
            style.put("hoverBorderColor", new Color(0x14B8A6));
            style.put("pressedBorderColor", new Color(0x0D8077));
            style.put("focusedBorderColor", new Color(0x14B8A6));
            button.putClientProperty(FlatClientProperties.STYLE, style);
    };

    public static final ButtonStyle DANGER = button ->
            applyStyle(
                    button,
                    new Color(0xC62828),
                    WHITE
            );

    private ButtonStyles() {
        throw new AssertionError("Utility class");
    }

    private static void applyStyle(
            JButton button,
            Color background,
            Color foreground) {

            button.setBackground(background);
            button.setForeground(foreground);
            button.setOpaque(false);

            Map<String, Object> style = new HashMap<>();

            style.put("focusedBackground", background);
        style.put("focusedForeground", foreground);

        style.put("hoverForeground", foreground);
        style.put("pressedForeground", foreground);

        style.put(
                "hoverBackground",
                blend(background, UiColors.PRIMARY, 0.10f)
        );

        style.put(
                "pressedBackground",
                blend(background, UiColors.PRIMARY, 0.18f)
        );

        button.putClientProperty(
                FlatClientProperties.STYLE,
                style
        );
    }

    private static Color blend(
            Color first,
            Color second,
            float ratio) {

        float inverse = 1.0f - ratio;

        return new Color(
                Math.round(first.getRed() * inverse
                        + second.getRed() * ratio),
                Math.round(first.getGreen() * inverse
                        + second.getGreen() * ratio),
                Math.round(first.getBlue() * inverse
                        + second.getBlue() * ratio)
        );
    }
}
