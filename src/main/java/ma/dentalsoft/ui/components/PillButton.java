package ma.dentalsoft.ui.components;

import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Bouton pilule moderne personnalisé (coins totalement arrondis, dégradé turquoise ou bleu marine,
 * effet de survol fluide), aligné sur les maquettes DentalSoft.
 */
public class PillButton extends JButton {

    public enum Style {
        TEAL_PRIMARY,
        NAVY_PRIMARY,
        OUTLINED,
        DANGER_SOFT
    }

    private final Style style;
    private boolean hovered;

    public PillButton(String text, Style style) {
        super(text);
        this.style = style;
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(UiTypography.bold(12));
        setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));

        setForeground(switch (style) {
            case TEAL_PRIMARY, NAVY_PRIMARY -> Color.WHITE;
            case OUTLINED -> new Color(0x0F3559);
            case DANGER_SOFT -> new Color(0xB91C1C);
        });

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            float arc = h;
            RoundRectangle2D shape = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, arc, arc);

            boolean dark = ma.dentalsoft.ui.theme.UiTheme.isDarkMode();
            if (!isEnabled()) {
                g2.setColor(dark ? new Color(0x1E2534) : new Color(0xE8EDF3));
                g2.fill(shape);
                setForeground(dark ? new Color(0x7C8CA3) : new Color(0x6F7E93));
            } else {
                switch (style) {
                    case TEAL_PRIMARY -> {
                        // Teals légèrement assombris : texte blanc >= 4.5:1 (WCAG AA)
                        Color c1 = hovered ? new Color(0x08605C) : new Color(0x0A6B66);
                        Color c2 = hovered ? new Color(0x0A736C) : new Color(0x0D8077);
                        g2.setPaint(new GradientPaint(0, 0, c1, w, h, c2));
                        g2.fill(shape);
                        setForeground(Color.WHITE);
                    }
                    case NAVY_PRIMARY -> {
                        Color c1 = hovered ? new Color(0x0B2847) : new Color(0x0F3559);
                        Color c2 = hovered ? new Color(0x164E7D) : new Color(0x1F4E79);
                        g2.setPaint(new GradientPaint(0, 0, c1, w, h, c2));
                        g2.fill(shape);
                        setForeground(Color.WHITE);
                    }
                    case OUTLINED -> {
                        g2.setColor(dark
                                ? (hovered ? new Color(0x28354C) : new Color(0x1C2536))
                                : (hovered ? new Color(0xEFF7FD) : Color.WHITE));
                        g2.fill(shape);
                        g2.setColor(hovered ? new Color(0x14B8A6)
                                : (dark ? new Color(0x3B4D6B) : new Color(0xCBDCEB)));
                        g2.setStroke(new BasicStroke(1.3f));
                        g2.draw(shape);
                        setForeground(dark ? new Color(0xF8FAFC) : new Color(0x0F3559));
                    }
                    case DANGER_SOFT -> {
                        g2.setColor(dark
                                ? (hovered ? new Color(0x5B1D24) : new Color(0x3F151B))
                                : (hovered ? new Color(0xFECACA) : new Color(0xFEE2E2)));
                        g2.fill(shape);
                        g2.setColor(dark ? new Color(0xF87171) : new Color(0xFCA5A5));
                        g2.setStroke(new BasicStroke(1.2f));
                        g2.draw(shape);
                        setForeground(dark ? new Color(0xFCA5A5) : new Color(0xB91C1C));
                    }
                }
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
