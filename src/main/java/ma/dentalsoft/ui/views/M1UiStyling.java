package ma.dentalsoft.ui.views;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.JTableHeader;
import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.components.tables.TableStyler;
import ma.dentalsoft.ui.components.buttons.ButtonFactory;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

/** Ajustements de présentation propres aux vues M1, sans modifier les composants partagés. */
final class M1UiStyling {

    private M1UiStyling() {
        throw new AssertionError("Utility class");
    }

    static void styleInput(JComponent input) {
        input.setFont(UiTypography.body());
        input.setBackground(ma.dentalsoft.ui.theme.UiTheme.isDarkMode()
                ? ma.dentalsoft.ui.theme.UiTheme.DARK_SURFACE_ALT : Color.WHITE);
        input.setForeground(ma.dentalsoft.ui.theme.UiTheme.isDarkMode()
                ? ma.dentalsoft.ui.theme.UiTheme.DARK_TEXT : UiColors.TEXT);
    }

    static CardPanel glassCard(LayoutManager layout, int padding, int radius) {
        return new GlassCardPanel(layout, padding, radius);
    }

    static JButton dangerButton(String text) {
        JButton button = ButtonFactory.create(text, target -> {
            target.setBackground(new Color(0xB42318));
            target.setForeground(Color.WHITE);
            target.setOpaque(true);
            Map<String, Object> style = new HashMap<>();
            style.put("focusedBackground", new Color(0xB42318));
            style.put("focusedForeground", Color.WHITE);
            style.put("hoverForeground", Color.WHITE);
            style.put("pressedForeground", Color.WHITE);
            style.put("hoverBackground", new Color(0x912018));
            style.put("pressedBackground", new Color(0x791B15));
            target.putClientProperty(FlatClientProperties.STYLE, style);
        });
        return button;
    }

    static void styleTable(JTable table) {
        // Style, hauteur de ligne et en-tête identiques à toutes les autres tables (TableStyler).
        TableStyler.applyTo(table);
    }

    static void styleScrollPane(JScrollPane scroll) {
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiColors.SURFACE);
    }

    private static final class GlassCardPanel extends CardPanel {
        private final int radius;

        private GlassCardPanel(LayoutManager layout, int padding, int radius) {
            super(layout, padding, radius);
            this.radius = radius;
            setBackground(new Color(255, 255, 255, 232));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            if (getWidth() < 24 || getHeight() < 24) {
                super.paintComponent(graphics);
                return;
            }

            Graphics2D g2 = (Graphics2D) graphics.create();
            try {
                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                float x = 8f;
                float y = 5f;
                float width = getWidth() - 16f;
                float height = getHeight() - 17f;
                float arc = Math.max(12, radius * 2);

                RoundRectangle2D.Float surface = new RoundRectangle2D.Float(
                        x, y, width, height, arc, arc);
                if (ma.dentalsoft.ui.theme.UiTheme.isDarkMode()) {
                    g2.setColor(ma.dentalsoft.ui.theme.UiTheme.DARK_SURFACE);
                    g2.fill(surface);
                    g2.setStroke(new BasicStroke(1f));
                    g2.setColor(ma.dentalsoft.ui.theme.UiTheme.DARK_BORDER);
                    g2.draw(surface);
                } else {
                    for (int layer = 7; layer >= 1; layer--) {
                        float spread = layer * 0.65f;
                        g2.setColor(new Color(31, 62, 91, 2 + (8 - layer) * 2));
                        g2.fill(new RoundRectangle2D.Float(
                                x - spread / 2f,
                                y + spread,
                                width + spread,
                                height + spread,
                                arc + spread,
                                arc + spread));
                    }
                    g2.setPaint(new GradientPaint(
                            0, y, new Color(255, 255, 255, 246),
                            0, y + height, new Color(255, 255, 255, 224)));
                    g2.fill(surface);

                    g2.setStroke(new BasicStroke(1f));
                    g2.setColor(new Color(255, 255, 255, 245));
                    g2.draw(surface);
                    g2.setColor(new Color(196, 213, 227, 155));
                    g2.draw(new RoundRectangle2D.Float(
                            x + 1f, y + 1f, width - 2f, height - 2f, arc - 2f, arc - 2f));

                    g2.setStroke(new BasicStroke(1.2f));
                    g2.setColor(new Color(255, 255, 255, 180));
                    g2.drawLine(
                            (int) (x + 18), (int) (y + 1),
                            (int) (x + width - 18), (int) (y + 1));
                }
            } finally {
                g2.dispose();
            }
        }
    }
}
