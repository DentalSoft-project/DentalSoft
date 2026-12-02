package ma.dentalsoft.ui.theme;

import java.awt.Font;
import java.awt.GraphicsEnvironment;

public final class UiTypography {
    public static final int PAGE_TITLE_SIZE = 24;
    public static final int SECTION_TITLE_SIZE = 18;
    public static final int BODY_SIZE = 14;
    public static final int LABEL_SIZE = 13;
    public static final int CAPTION_SIZE = 12;

    private static final String FONT_FAMILY = resolveFontFamily();

    private UiTypography() {
        throw new AssertionError("Utility class cannot be instantiated");
    }

    public static Font regular(int size) {
        return new Font(FONT_FAMILY, Font.PLAIN, size);
    }

    public static Font bold(int size) {
        return new Font(FONT_FAMILY, Font.BOLD, size);
    }

    public static Font pageTitle() {
        return bold(PAGE_TITLE_SIZE);
    }

    public static Font sectionTitle() {
        return bold(SECTION_TITLE_SIZE);
    }

    public static Font body() {
        return regular(BODY_SIZE);
    }

    public static Font label() {
        return regular(LABEL_SIZE);
    }

    public static Font caption() {
        return regular(CAPTION_SIZE);
    }

    private static String resolveFontFamily() {
        for (String family : GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames()) {
            if ("Inter".equalsIgnoreCase(family)) {
                return family;
            }
        }
        return Font.SANS_SERIF;
    }
}
