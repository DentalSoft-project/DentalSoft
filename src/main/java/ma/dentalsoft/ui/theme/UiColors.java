package ma.dentalsoft.ui.theme;

import java.awt.Color;

public final class UiColors {
    public static final Color PRIMARY = new Color(0x1F4E79);
    public static final Color ACCENT = new Color(0x14B8A6);
    public static final Color SECONDARY = new Color(0x64748B);
    public static final Color BACKGROUND = new Color(0xF6F8FB);
    public static final Color SURFACE = Color.WHITE;
    public static final Color BORDER = new Color(0xE3E8EE);
    public static final Color TEXT = new Color(0x1F2937);
    public static final Color SELECTION_BACKGROUND = new Color(0xE7F5F6);
    public static final Color WARNING = new Color(0xB45309);
    public static final Color DANGER = new Color(0xC62828);
    public static final Color SUCCESS = new Color(0x15803D);

    private UiColors() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}
