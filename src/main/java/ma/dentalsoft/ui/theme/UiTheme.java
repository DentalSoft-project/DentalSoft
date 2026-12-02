package ma.dentalsoft.ui.theme;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;

public final class UiTheme {
    private UiTheme() {
        throw new AssertionError("Utility class cannot be instantiated");
    }

    public static void install() {
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new FontUIResource(UiTypography.body()));
        UIManager.put("Panel.background", UiColors.BACKGROUND);
        UIManager.put("Component.arc", 12);
        UIManager.put("Button.arc", 12);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Component.focusWidth", 2);
        UIManager.put("Table.rowHeight", 36);
    }
}
