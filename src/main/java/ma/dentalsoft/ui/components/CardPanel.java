
package ma.dentalsoft.ui.components;

import ma.dentalsoft.ui.theme.UiColors;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.Objects;

/**
 * Reusable rounded content container for DentalSoft.
 *
 * Provides a consistent surface, border, corner radius,
 * and internal padding for Swing content.
 *
 * The card accepts any Swing components and layout manager.
 * It contains no application-specific business logic.
 *
 * Dimensions are initial design values to be validated
 * against the approved Stitch mockups.
 */
public class CardPanel extends JPanel {

    private static final int DEFAULT_RADIUS = 20;
    private static final int DEFAULT_PADDING = 18;

    private final int cornerRadius;

    /**
     * Creates a card with BorderLayout.
     */
    public CardPanel() {
        this(new BorderLayout());
    }

    /**
     * Creates a card with the specified layout manager.
     *
     * @param layout layout manager for the card's content
     */
    public CardPanel(LayoutManager layout) {
        this(layout, DEFAULT_PADDING, DEFAULT_RADIUS);
    }

    /**
     * Creates a card with configurable padding and radius.
     *
     * @param layout layout manager
     * @param padding internal padding in pixels
     * @param cornerRadius corner arc diameter in pixels
     */
    public CardPanel(
            LayoutManager layout,
            int padding,
            int cornerRadius) {

        super(Objects.requireNonNull(layout, "layout"));

        if (padding < 0 || cornerRadius < 0) {
            throw new IllegalArgumentException(
                    "Padding and corner radius cannot be negative"
            );
        }

        this.cornerRadius = cornerRadius;

        setOpaque(false);
        setBackground(UiColors.SURFACE);

        setBorder(new EmptyBorder(
                padding,
                padding,
                padding,
                padding
        ));
    }

    /**
     * Paints the rounded card background and border.
     */
    // Marge réservée dans les limites du composant pour l'ombre portée (la mise en page ne bouge pas).
    private static final int SHADOW_SIDE = 3;
    private static final int SHADOW_TOP = 1;
    private static final int SHADOW_BOTTOM = 6;

    private RoundRectangle2D.Float corps() {
        float arc = Math.max(cornerRadius, 20);
        return new RoundRectangle2D.Float(
                SHADOW_SIDE + 0.5f,
                SHADOW_TOP + 0.5f,
                getWidth() - 2f * SHADOW_SIDE - 1f,
                getHeight() - SHADOW_TOP - SHADOW_BOTTOM - 1f,
                arc,
                arc);
    }

    /**
     * Paints the rounded card background, soft shadow and border.
     */
    @Override
    protected void paintComponent(Graphics graphics) {

        super.paintComponent(graphics);

        if (getWidth() <= 2 * SHADOW_SIDE + 2 || getHeight() <= SHADOW_TOP + SHADOW_BOTTOM + 2) {
            return;
        }

        Graphics2D g2 = (Graphics2D) graphics.create();

        try {
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            RoundRectangle2D.Float shape = corps();
            boolean dark = ma.dentalsoft.ui.theme.UiTheme.isDarkMode();

            // Ombre portée douce (couches translucides décalées vers le bas)
            for (int k = SHADOW_SIDE; k >= 1; k--) {
                int alpha = dark ? 10 + (SHADOW_SIDE - k) * 6 : 5 + (SHADOW_SIDE - k) * 5;
                g2.setColor(dark ? new Color(0, 0, 0, alpha) : new Color(15, 53, 89, alpha));
                g2.fill(new RoundRectangle2D.Float(
                        shape.x - k, shape.y - k + 3,
                        shape.width + 2f * k, shape.height + 2f * k,
                        shape.arcwidth + 2f * k, shape.archeight + 2f * k));
            }

            // Card surface
            g2.setColor(dark ? ma.dentalsoft.ui.theme.UiTheme.DARK_SURFACE : getBackground());
            g2.fill(shape);

            // Subtle outline
            g2.setColor(dark ? ma.dentalsoft.ui.theme.UiTheme.DARK_BORDER : new Color(0xD3E2F1));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(shape);

        } finally {
            g2.dispose();
        }
    }

    /** Les liserés d'accent (KPI) suivent les coins arrondis de la carte au lieu de dépasser. */
    @Override
    protected void paintBorder(Graphics graphics) {
        javax.swing.border.Border bordure = getBorder();
        if (bordure == null || getWidth() <= 2 * SHADOW_SIDE + 2) {
            return;
        }
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D.Float shape = corps();
            g2.clip(shape);
            bordure.paintBorder(this, g2,
                    SHADOW_SIDE, SHADOW_TOP,
                    getWidth() - 2 * SHADOW_SIDE,
                    getHeight() - SHADOW_TOP - SHADOW_BOTTOM);
        } finally {
            g2.dispose();
        }
    }
}
