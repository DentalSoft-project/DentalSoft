package ma.dentalsoft.ui.theme;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.ScrollablePagePanel;
import ma.dentalsoft.ui.components.badges.StatusBadge;

import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Window;

/**
 * Global Swing theme configuration for DentalSoft (Light & Soft Slate Dark modes).
 * Synchronisé sur la charte visuelle de FileAttentePanel (Navy + Teal + cartes arrondies douces).
 */
public final class UiTheme {

    public static final String KEY_THEME_SKIP = "dentalsoft.theme.skip";
    private static final String KEY_ORIG_BG = "dentalsoft.theme.origBg";
    private static final String KEY_ORIG_FG = "dentalsoft.theme.origFg";
    private static final String KEY_ORIG_GRID = "dentalsoft.theme.origGrid";
    private static final String KEY_ORIG_SEL_BG = "dentalsoft.theme.origSelBg";
    private static final String KEY_ORIG_SEL_FG = "dentalsoft.theme.origSelFg";

    // Palette sombre douce (ardoise profonde inspirée de file-attente.css .dark-theme, reposante pour les yeux)
    public static final Color DARK_BG = new Color(0x131922);
    public static final Color DARK_SURFACE = new Color(0x1B2330);
    public static final Color DARK_SURFACE_ALT = new Color(0x232E3F);
    public static final Color DARK_BORDER = new Color(0x2E3C52);
    public static final Color DARK_SELECTION = new Color(0x1F3B5C);
    public static final Color DARK_TEXT = new Color(0xE6EEF7);
    public static final Color DARK_TEXT_MUTED = new Color(0x9FB0C4);
    public static final Color DARK_ACCENT = new Color(0x2DD4BF);
    public static final Color DARK_DANGER = new Color(0xF87171);
    public static final Color DARK_SUCCESS = new Color(0x34D399);
    public static final Color DARK_WARNING = new Color(0xFBBF24);

    private static final String[] OVERRIDE_KEYS = {
            "Panel.background", "Viewport.background", "ScrollPane.background",
            "TabbedPane.background", "TabbedPane.foreground", "TabbedPane.selectedForeground",
            "Label.foreground", "CheckBox.foreground", "RadioButton.foreground",
            "TextField.background", "TextField.foreground", "TextField.caretForeground",
            "TextArea.background", "TextArea.foreground",
            "PasswordField.background", "PasswordField.foreground",
            "ComboBox.background", "ComboBox.foreground",
            "Table.background", "Table.foreground", "Table.selectionBackground",
            "Table.selectionForeground", "Table.gridColor",
            "TableHeader.background", "TableHeader.foreground",
            "OptionPane.background", "OptionPane.messageForeground",
            "Button.background", "Button.foreground"
    };

    private static final int COMPONENT_ARC = 14;
    private static final int BUTTON_ARC = 14;
    private static final int TEXT_FIELD_ARC = 12;
    private static final int FOCUS_WIDTH = 2;
    private static final int TABLE_ROW_HEIGHT = 38;

    private static volatile boolean installed;
    private static volatile boolean darkMode;

    private UiTheme() {
        throw new AssertionError("Utility class cannot be instantiated");
    }

    public static boolean isDarkMode() {
        return darkMode;
    }

    /**
     * Installe le thème DentalSoft une seule fois au démarrage (ne réinitialise jamais
     * le mode sombre si un sous-écran ou dialogue appelle install() plus tard).
     */
    public static void install() {
        if (installed) {
            return;
        }
        installed = true;
        darkMode = false;
        FlatLaf.setGlobalExtraDefaults(java.util.Collections.singletonMap("@accentColor", "#0D8077"));
        FlatLightLaf.setup();
        configureCommonDefaults(TABLE_ROW_HEIGHT, 100);
        UIManager.put("Panel.background", UiColors.BACKGROUND);
    }

    private static void configureCommonDefaults(int rowHeight, int fontScalePercent) {
        Font base = UiTypography.body();
        float scaledSize = Math.max(11f, base.getSize2D() * (fontScalePercent / 100f));
        UIManager.put("defaultFont", new FontUIResource(base.deriveFont(scaledSize)));
        UIManager.put("Component.arc", COMPONENT_ARC);
        UIManager.put("Button.arc", 999);
        UIManager.put("TextComponent.arc", 14);
        UIManager.put("Component.borderColor", darkMode ? new Color(0x3A4A63) : new Color(0xC3D5E7));
        UIManager.put("Component.innerFocusWidth", 0);
        UIManager.put("Button.hoverBorderColor", darkMode ? DARK_ACCENT : new Color(0x14B8A6));
        UIManager.put("Component.focusWidth", FOCUS_WIDTH);
        UIManager.put("Table.rowHeight", rowHeight);

        // --- Finitions globales FlatLaf (cohérence de toutes les pages, clair & sombre) ---
        Color accent = darkMode ? DARK_ACCENT : new Color(0x0D8077);
        UIManager.put("Component.focusColor", accent);
        UIManager.put("Component.focusedBorderColor", accent);
        UIManager.put("Button.default.focusColor", accent);
        UIManager.put("ScrollBar.width", 11);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new java.awt.Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.showButtons", false);
        UIManager.put("ScrollBar.hoverTrackColor", null);
        UIManager.put("TabbedPane.tabType", "underlined");
        UIManager.put("TabbedPane.tabHeight", 40);
        UIManager.put("TabbedPane.tabInsets", new java.awt.Insets(6, 16, 6, 16));
        UIManager.put("TabbedPane.underlineColor", accent);
        UIManager.put("TabbedPane.inactiveUnderlineColor", darkMode ? DARK_BORDER : UiColors.BORDER);
        UIManager.put("TabbedPane.selectedBackground", null);
        UIManager.put("TabbedPane.tabAreaBackground", darkMode ? DARK_BG : UiColors.BACKGROUND);
        UIManager.put("TabbedPane.hoverColor", darkMode ? new Color(0x1F2B3C) : new Color(0xE6F1F9));
        UIManager.put("TabbedPane.contentSeparatorHeight", 1);
        UIManager.put("TabbedPane.showTabSeparators", false);
        UIManager.put("Table.cellFocusColor", accent);
        UIManager.put("TableHeader.height", 38);
        UIManager.put("ToolTip.border", javax.swing.BorderFactory.createEmptyBorder(6, 10, 6, 10));
        UIManager.put("PopupMenu.borderCornerRadius", 12);
        UIManager.put("MenuItem.selectionArc", 8);
        UIManager.put("ComboBox.padding", new java.awt.Insets(3, 8, 3, 8));
        UIManager.put("TextComponent.padding", new java.awt.Insets(3, 8, 3, 8));
        UIManager.put("Component.minimumWidth", 24);
    }

    /**
     * Dimension de fenêtre bornée à la zone utile de l'écran (barre des tâches exclue),
     * pour qu'aucune boîte de dialogue ne dépasse les portables 1366×768 ni les écrans secondaires.
     */
    public static java.awt.Dimension fitToScreen(int largeur, int hauteur) {
        java.awt.Rectangle zone = java.awt.GraphicsEnvironment
                .getLocalGraphicsEnvironment().getMaximumWindowBounds();
        return new java.awt.Dimension(
                Math.min(largeur, Math.max(640, zone.width - 32)),
                Math.min(hauteur, Math.max(480, zone.height - 32)));
    }

    /**
     * Applique dynamiquement et intégralement le mode clair ou sombre à TOUTE l'application
     * (toutes les fenêtres, tous les onglets/cartes CardLayout et tous les composants).
     */
    public static void applyAppearance(
            UserAppearancePrefs.ThemeMode mode,
            UserAppearancePrefs.Densite densite,
            int fontScalePercent) {
        installed = true;
        darkMode = mode == UserAppearancePrefs.ThemeMode.SOMBRE;

        // Nettoyer systématiquement toutes les clés surchargées pour éviter tout résidu sombre en mode clair
        for (String key : OVERRIDE_KEYS) {
            UIManager.put(key, null);
        }

        if (darkMode) {
            FlatLaf.setGlobalExtraDefaults(java.util.Collections.singletonMap("@accentColor", "#14B8A6"));
            FlatDarkLaf.setup();
            UIManager.put("Panel.background", DARK_BG);
            UIManager.put("Viewport.background", DARK_BG);
            UIManager.put("ScrollPane.background", DARK_BG);
            UIManager.put("TabbedPane.background", DARK_BG);
            UIManager.put("TabbedPane.foreground", DARK_TEXT);
            UIManager.put("TabbedPane.selectedForeground", DARK_ACCENT);
            UIManager.put("Label.foreground", DARK_TEXT);
            UIManager.put("CheckBox.foreground", DARK_TEXT);
            UIManager.put("RadioButton.foreground", DARK_TEXT);
            UIManager.put("TextField.background", DARK_SURFACE_ALT);
            UIManager.put("TextField.foreground", DARK_TEXT);
            UIManager.put("TextField.caretForeground", DARK_TEXT);
            UIManager.put("TextArea.background", DARK_SURFACE_ALT);
            UIManager.put("TextArea.foreground", DARK_TEXT);
            UIManager.put("PasswordField.background", DARK_SURFACE_ALT);
            UIManager.put("PasswordField.foreground", DARK_TEXT);
            UIManager.put("ComboBox.background", DARK_SURFACE_ALT);
            UIManager.put("ComboBox.foreground", DARK_TEXT);
            UIManager.put("Table.background", DARK_SURFACE);
            UIManager.put("Table.foreground", DARK_TEXT);
            UIManager.put("Table.selectionBackground", DARK_SELECTION);
            UIManager.put("Table.selectionForeground", DARK_TEXT);
            UIManager.put("Table.gridColor", DARK_BORDER);
            UIManager.put("TableHeader.background", DARK_SURFACE_ALT);
            UIManager.put("TableHeader.foreground", DARK_TEXT_MUTED);
            UIManager.put("OptionPane.background", DARK_SURFACE);
            UIManager.put("OptionPane.messageForeground", DARK_TEXT);
            UIManager.put("Button.background", DARK_SURFACE_ALT);
            UIManager.put("Button.foreground", DARK_TEXT);
        } else {
            FlatLaf.setGlobalExtraDefaults(java.util.Collections.singletonMap("@accentColor", "#0D8077"));
            FlatLightLaf.setup();
            UIManager.put("Panel.background", UiColors.BACKGROUND);
        }

        configureCommonDefaults(
                densite == null ? TABLE_ROW_HEIGHT : densite.hauteurLigne(),
                fontScalePercent);
        FlatLaf.updateUI();
        applyThemeToAllWindows();
    }

    public static void applyThemeToAllWindows() {
        Runnable task = () -> {
            for (Window w : Window.getWindows()) {
                if (w != null && w.isDisplayable()) {
                    applyThemeToTree(w);
                    w.revalidate();
                    w.repaint();
                }
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    /**
     * Applique de manière 100 % réversible la palette sombre ou restaure proprement la palette claire
     * sur toute une arborescence Swing (y compris les cartes masquées d'un CardLayout).
     */
    public static void applyThemeToTree(Component root) {
        if (root == null) {
            return;
        }
        if (root instanceof StatusBadge) {
            return;
        }
        if (root instanceof JComponent jc && Boolean.TRUE.equals(jc.getClientProperty(KEY_THEME_SKIP))) {
            return;
        }
        if (root instanceof JEditorPane ep && "text/html".equalsIgnoreCase(ep.getContentType())) {
            return;
        }

        if (root instanceof JComponent jc) {
            stylerComposant(jc);
        } else {
            root.setBackground(darkMode ? DARK_BG : UiColors.BACKGROUND);
        }

        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                applyThemeToTree(child);
            }
        }
    }

    private static void stylerComposant(JComponent jc) {
        Color origBg = (Color) jc.getClientProperty(KEY_ORIG_BG);
        Color origFg = (Color) jc.getClientProperty(KEY_ORIG_FG);

        // Ne mémoriser comme couleur d'origine QUE des couleurs du mode clair (jamais nos couleurs sombres)
        if (origBg == null && jc.isBackgroundSet()) {
            Color curBg = jc.getBackground();
            if (curBg != null && !estNotreCouleurSombre(curBg)) {
                origBg = curBg;
                jc.putClientProperty(KEY_ORIG_BG, origBg);
            }
        }
        if (origFg == null && jc.isForegroundSet()) {
            Color curFg = jc.getForeground();
            if (curFg != null && !estNotreTexteSombre(curFg)) {
                origFg = curFg;
                jc.putClientProperty(KEY_ORIG_FG, origFg);
            }
        }

        if (!darkMode) {
            restaurerClair(jc, origBg, origFg);
            return;
        }

        // --- MODE SOMBRE DOUX ---
        if (jc instanceof JTable table) {
            if (table.getClientProperty(KEY_ORIG_GRID) == null && !estNotreCouleurSombre(table.getGridColor())) {
                table.putClientProperty(KEY_ORIG_GRID, table.getGridColor());
                table.putClientProperty(KEY_ORIG_SEL_BG, table.getSelectionBackground());
                table.putClientProperty(KEY_ORIG_SEL_FG, table.getSelectionForeground());
            }
            table.setBackground(DARK_SURFACE);
            table.setForeground(DARK_TEXT);
            table.setGridColor(DARK_BORDER);
            table.setSelectionBackground(DARK_SELECTION);
            table.setSelectionForeground(DARK_TEXT);
            JTableHeader header = table.getTableHeader();
            if (header != null) {
                header.setBackground(DARK_SURFACE_ALT);
                header.setForeground(DARK_TEXT_MUTED);
            }
            return;
        }

        if (jc instanceof JTableHeader) {
            jc.setBackground(DARK_SURFACE_ALT);
            jc.setForeground(DARK_TEXT_MUTED);
            return;
        }

        if (jc instanceof JTextComponent tc) {
            tc.setBackground(DARK_SURFACE_ALT);
            tc.setForeground(DARK_TEXT);
            tc.setCaretColor(DARK_TEXT);
            return;
        }

        if (jc instanceof JComboBox<?>) {
            jc.setBackground(DARK_SURFACE_ALT);
            jc.setForeground(DARK_TEXT);
            return;
        }

        if (jc instanceof AbstractButton btn) {
            if (origBg != null && estCouleurClaire(origBg)) {
                btn.setBackground(DARK_SURFACE_ALT);
                btn.setForeground(DARK_TEXT);
            } else if (origFg != null && estCouleurSombre(origFg) && (origBg == null || !btn.isContentAreaFilled())) {
                btn.setForeground(adapterTexteSombre(origFg));
            }
            return;
        }

        if (jc instanceof CardPanel) {
            jc.setBackground(DARK_SURFACE);
            return;
        }

        if (jc instanceof ScrollablePagePanel || jc instanceof JScrollPane || jc instanceof JViewport) {
            Color cible = (jc instanceof JViewport vp && vp.getView() instanceof JTable)
                    ? DARK_SURFACE
                    : DARK_BG;
            jc.setBackground(cible);
            return;
        }

        if (jc instanceof JTabbedPane) {
            jc.setBackground(DARK_BG);
            jc.setForeground(DARK_TEXT);
            return;
        }

        if (origBg != null && estCouleurClaire(origBg)) {
            jc.setBackground(estSurfaceTeintee(origBg) ? DARK_SURFACE_ALT : DARK_BG);
        }

        if (jc instanceof JLabel) {
            if (origFg == null || estCouleurSombre(origFg)) {
                jc.setForeground(origFg == null ? DARK_TEXT : adapterTexteSombre(origFg));
            }
        } else if (origFg != null && estCouleurSombre(origFg)) {
            jc.setForeground(adapterTexteSombre(origFg));
        }
    }

    private static void restaurerClair(JComponent jc, Color origBg, Color origFg) {
        if (jc instanceof JTable table) {
            Color g = (Color) table.getClientProperty(KEY_ORIG_GRID);
            Color sb = (Color) table.getClientProperty(KEY_ORIG_SEL_BG);
            Color sf = (Color) table.getClientProperty(KEY_ORIG_SEL_FG);
            table.setBackground(origBg != null ? origBg : UiColors.SURFACE);
            table.setForeground(origFg != null ? origFg : UiColors.TEXT);
            table.setGridColor(g != null ? g : UiColors.BORDER);
            table.setSelectionBackground(sb != null ? sb : UiColors.SELECTION_BACKGROUND);
            table.setSelectionForeground(sf != null ? sf : UiColors.TEXT);
            JTableHeader header = table.getTableHeader();
            if (header != null) {
                header.setBackground(new Color(0xEDF3FA));
                header.setForeground(new Color(0x0F3559));
            }
            return;
        }
        if (jc instanceof JTableHeader) {
            jc.setBackground(origBg != null ? origBg : new Color(0xEDF3FA));
            jc.setForeground(origFg != null ? origFg : new Color(0x0F3559));
            return;
        }
        if (jc instanceof JTextComponent tc) {
            tc.setBackground(origBg != null ? origBg : Color.WHITE);
            tc.setForeground(origFg != null ? origFg : UiColors.TEXT);
            tc.setCaretColor(UiColors.TEXT);
            return;
        }
        if (jc instanceof JComboBox<?>) {
            jc.setBackground(origBg != null ? origBg : Color.WHITE);
            jc.setForeground(origFg != null ? origFg : UiColors.TEXT);
            return;
        }
        if (jc instanceof CardPanel) {
            jc.setBackground(origBg != null ? origBg : UiColors.SURFACE);
            return;
        }
        if (jc instanceof ScrollablePagePanel || jc instanceof JScrollPane || jc instanceof JViewport) {
            Color def = (jc instanceof JViewport vp && vp.getView() instanceof JTable)
                    ? UiColors.SURFACE
                    : UiColors.BACKGROUND;
            jc.setBackground(origBg != null ? origBg : def);
            return;
        }
        if (jc instanceof JTabbedPane) {
            jc.setBackground(origBg != null ? origBg : UiColors.BACKGROUND);
            jc.setForeground(origFg != null ? origFg : UiColors.TEXT);
            return;
        }
        if (origBg != null) {
            jc.setBackground(origBg);
        } else if (jc.isBackgroundSet() && estNotreCouleurSombre(jc.getBackground())) {
            jc.setBackground(UiColors.BACKGROUND);
        }
        if (origFg != null) {
            jc.setForeground(origFg);
        } else if (jc.isForegroundSet() && estNotreTexteSombre(jc.getForeground())) {
            jc.setForeground(UiColors.TEXT);
        }
    }

    private static boolean estNotreCouleurSombre(Color c) {
        return DARK_BG.equals(c) || DARK_SURFACE.equals(c) || DARK_SURFACE_ALT.equals(c)
                || DARK_BORDER.equals(c) || DARK_SELECTION.equals(c);
    }

    private static boolean estNotreTexteSombre(Color c) {
        return DARK_TEXT.equals(c) || DARK_TEXT_MUTED.equals(c)
                || DARK_DANGER.equals(c) || DARK_SUCCESS.equals(c) || DARK_WARNING.equals(c);
    }

    private static boolean estCouleurClaire(Color c) {
        double lum = (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) / 255.0;
        return lum > 0.68;
    }

    private static boolean estCouleurSombre(Color c) {
        double lum = (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue()) / 255.0;
        return lum < 0.56;
    }

    private static boolean estSurfaceTeintee(Color c) {
        int max = Math.max(c.getRed(), Math.max(c.getGreen(), c.getBlue()));
        int min = Math.min(c.getRed(), Math.min(c.getGreen(), c.getBlue()));
        return (max - min) >= 14;
    }

    private static Color adapterTexteSombre(Color c) {
        int r = c.getRed();
        int g = c.getGreen();
        int b = c.getBlue();
        if (r > g + 45 && r > b + 45) {
            return DARK_DANGER;
        }
        if (g > r + 20 && g >= b - 25 && g > 70) {
            return DARK_SUCCESS;
        }
        if (r > 110 && g > 65 && b < 45) {
            return DARK_WARNING;
        }
        if (Math.abs(r - g) < 25 && Math.abs(g - b) < 35 && r >= 75 && r <= 155) {
            return DARK_TEXT_MUTED;
        }
        return DARK_TEXT;
    }
}
