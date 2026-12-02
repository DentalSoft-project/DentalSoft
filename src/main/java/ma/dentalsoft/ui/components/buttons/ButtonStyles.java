package ma.dentalsoft.ui.components.buttons;

import com.formdev.flatlaf.FlatClientProperties;
import ma.dentalsoft.ui.theme.UiColors;

import javax.swing.JButton;
import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

public final class ButtonStyles {
    public static final ButtonStyle PRIMARY = button ->
            applyStyle(button, UiColors.PRIMARY, Color.WHITE, UiColors.PRIMARY);
    public static final ButtonStyle SECONDARY = button ->
            applyStyle(button, UiColors.ACCENT, UiColors.PRIMARY.darker(), UiColors.ACCENT);
    public static final ButtonStyle OUTLINED = button ->
            applyStyle(button, Color.WHITE, UiColors.PRIMARY, UiColors.SECONDARY);
    public static final ButtonStyle DANGER = button ->
            applyStyle(button, UiColors.DANGER, Color.WHITE, UiColors.DANGER);

    private ButtonStyles() {
    }

    private static void applyStyle(JButton button, Color background, Color foreground, Color border) {
        Map<String, Object> style = new HashMap<>();
        style.put("background", background);
        style.put("foreground", foreground);
        style.put("borderColor", border);
        style.put("focusedBackground", background);
        style.put("focusedForeground", foreground);
        style.put("hoverForeground", foreground);
        style.put("pressedForeground", foreground);
        style.put("arc", 10);
        style.put("borderWidth", 1);
        style.put("focusWidth", 2);
        button.putClientProperty(FlatClientProperties.STYLE, style);
    }
}
