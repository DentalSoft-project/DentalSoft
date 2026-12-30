
package ma.dentalsoft.ui.components.tables;

import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.util.Objects;

/**
 * Shared table styling utility for DentalSoft.
 *
 * Applies a consistent visual appearance to standard
 * Swing JTable components without changing their data,
 * sorting or business logic.
 *
 * Visual dimensions are initial values to validate
 * against the approved Stitch mockups.
 */
public final class TableStyler {

    private static final int ROW_HEIGHT = 40;
    private static final int HEADER_HEIGHT = 40;
    private static final int HORIZONTAL_PADDING = 12;

    private TableStyler() {
        throw new AssertionError(
                "Utility class cannot be instantiated"
        );
    }

    /**
     * Applies the shared DentalSoft table appearance.
     *
     * <p>Call this method before installing any
     * screen-specific cell renderers.</p>
     *
     * @param table the JTable to style
     */
    public static void applyTo(JTable table) {

        Objects.requireNonNull(table, "table");

        configureTable(table);
        configureHeader(table.getTableHeader());
        installerSurvol(table);

        // Default renderer for ordinary text cells.
        // Specialized renderers can be installed afterward.
        table.setDefaultRenderer(
                Object.class,
                new TextCellRenderer()
        );
    }

    /** Filet 1 px autour d'une table : couleur recalculée à chaque peinture (clair / sombre). */
    private static final class ThemedLineBorder extends javax.swing.border.AbstractBorder {
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            g.setColor(ma.dentalsoft.ui.theme.UiTheme.isDarkMode()
                    ? ma.dentalsoft.ui.theme.UiTheme.DARK_BORDER : new Color(0xD3E2F1));
            g.drawRect(x, y, w - 1, h - 1);
        }

        @Override
        public java.awt.Insets getBorderInsets(Component c) {
            return new java.awt.Insets(1, 1, 1, 1);
        }
    }

    private static final String CLE_SURVOL = "dentalsoft.table.hoverRow";

    /** Surbrillance de la ligne survolée (purement visuelle, aucun écouteur métier modifié). */
    private static void installerSurvol(JTable table) {
        if (Boolean.TRUE.equals(table.getClientProperty("dentalsoft.table.hoverInstalled"))) {
            return;
        }
        table.putClientProperty("dentalsoft.table.hoverInstalled", Boolean.TRUE);
        // Cadre du JScrollPane parent : liseré qui suit le mode clair / sombre.
        table.addHierarchyListener(ev -> {
            java.awt.Container parent = table.getParent();
            if (parent instanceof javax.swing.JViewport vp
                    && vp.getParent() instanceof JScrollPane sp
                    && !(sp.getBorder() instanceof ThemedLineBorder)) {
                sp.setBorder(new ThemedLineBorder());
            }
        });
        java.awt.event.MouseAdapter ecouteur = new java.awt.event.MouseAdapter() {
            private void maj(java.awt.event.MouseEvent e) {
                int ligne = table.rowAtPoint(e.getPoint());
                Object avant = table.getClientProperty(CLE_SURVOL);
                if (avant instanceof Integer i && i == ligne) {
                    return;
                }
                table.putClientProperty(CLE_SURVOL, ligne < 0 ? null : ligne);
                table.repaint();
            }

            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                maj(e);
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                table.putClientProperty(CLE_SURVOL, null);
                table.repaint();
            }
        };
        table.addMouseMotionListener(ecouteur);
        table.addMouseListener(ecouteur);
    }

    /**
     * Configures the table's general appearance.
     */
    private static void configureTable(JTable table) {

        table.setBackground(UiColors.SURFACE);
        table.setForeground(UiColors.TEXT);
        table.setFont(UiTypography.body());

        // Hauteur de ligne : respecte la densité choisie (Compacte 36 / Confort 48), bornée pour la lisibilité.
        int densite = javax.swing.UIManager.getInt("Table.rowHeight");
        table.setRowHeight(densite > 0 ? Math.max(36, Math.min(44, densite)) : ROW_HEIGHT);

        // Subtle horizontal separators.
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(UiColors.BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));

        // Consistent selection behavior.
        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        table.setSelectionBackground(
                UiColors.SELECTION_BACKGROUND
        );

        table.setSelectionForeground(UiColors.TEXT);

        table.setFillsViewportHeight(true);
    }

    /**
     * Configures column headers.
     */
    private static void configureHeader(JTableHeader header) {

        if (header == null) {
            return;
        }

        header.setFont(
                UiTypography.bold(UiTypography.CAPTION_SIZE)
        );

        boolean dark = ma.dentalsoft.ui.theme.UiTheme.isDarkMode();
        header.setForeground(dark ? ma.dentalsoft.ui.theme.UiTheme.DARK_TEXT_MUTED : new Color(0x0F3559));
        header.setBackground(dark ? ma.dentalsoft.ui.theme.UiTheme.DARK_SURFACE_ALT : new Color(0xEDF3FA));

        header.setReorderingAllowed(false);

        Dimension size = header.getPreferredSize();

        header.setPreferredSize(
                new Dimension(size.width, HEADER_HEIGHT)
        );

        // En-tête cohérent avec les cellules : même marge, filet inférieur, montants à droite.
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object val, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, val == null ? "" : String.valueOf(val).toUpperCase(java.util.Locale.ROOT), false, false, r, c);
                boolean d = ma.dentalsoft.ui.theme.UiTheme.isDarkMode();
                setOpaque(true);
                setBackground(d ? ma.dentalsoft.ui.theme.UiTheme.DARK_SURFACE_ALT : new Color(0xEDF3FA));
                setForeground(d ? ma.dentalsoft.ui.theme.UiTheme.DARK_TEXT_MUTED : new Color(0x35506E));
                setFont(UiTypography.bold(11));
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0,
                                d ? ma.dentalsoft.ui.theme.UiTheme.DARK_BORDER : new Color(0xD5E4F2)),
                        BorderFactory.createEmptyBorder(0, HORIZONTAL_PADDING, 0, HORIZONTAL_PADDING)));
                setHorizontalAlignment(isMontant(String.valueOf(val), null)
                        ? SwingConstants.RIGHT : SwingConstants.LEFT);
                setToolTipText(val == null ? null : String.valueOf(val));
                return this;
            }
        });
    }

    /** Colonne ou valeur monétaire / numérique : alignée à droite pour comparer les chiffres. */
    static boolean isMontant(String colonne, String valeur) {
        if (valeur != null) {
            String v = valeur.trim();
            if (v.endsWith(" DH") || v.endsWith("MAD")) {
                return true;
            }
        }
        if (colonne == null) {
            return false;
        }
        String c = colonne.toLowerCase(java.util.Locale.ROOT);
        return c.contains("montant") || c.contains("total") || c.contains("reste")
                || c.contains("payé") || c.contains("solde") || c.contains("prix")
                || c.contains("(dh)");
    }

    /**
     * Shared renderer for ordinary table text.
     *
     * <p>Uses consistent padding and preserves selected
     * row colors and keyboard focus visibility.</p>
     */
    private static final class TextCellRenderer
            extends DefaultTableCellRenderer {

        private final Border normalBorder =
                BorderFactory.createEmptyBorder(
                        0, HORIZONTAL_PADDING,
                        0, HORIZONTAL_PADDING
                );

        private Border focusedBorder(boolean dark) {
            return BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(
                            dark ? ma.dentalsoft.ui.theme.UiTheme.DARK_ACCENT : UiColors.PRIMARY
                    ),
                    BorderFactory.createEmptyBorder(
                            0, HORIZONTAL_PADDING - 1,
                            0, HORIZONTAL_PADDING - 1
                    )
            );
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {

            super.getTableCellRendererComponent(
                    table,
                    value,
                    isSelected,
                    hasFocus,
                    row,
                    column
            );

            setFont(UiTypography.body());
            String texte = value == null ? "" : value.toString();
            setHorizontalAlignment(isMontant(table.getColumnName(column), texte)
                    ? SwingConstants.RIGHT : SwingConstants.LEFT);
            // Info-bulle sur les textes tronqués
            setToolTipText(texte.length() > 24 ? texte : null);
            boolean dark = ma.dentalsoft.ui.theme.UiTheme.isDarkMode();
            Object survol = table.getClientProperty(CLE_SURVOL);
            boolean enSurvol = survol instanceof Integer i && i == row && !isSelected;
            boolean impaire = row % 2 == 1;
            if (dark) {
                setBackground(isSelected
                        ? ma.dentalsoft.ui.theme.UiTheme.DARK_SELECTION
                        : enSurvol ? new Color(0x27354A)
                        : impaire ? new Color(0x1F2937) : ma.dentalsoft.ui.theme.UiTheme.DARK_SURFACE);
                setForeground(ma.dentalsoft.ui.theme.UiTheme.DARK_TEXT);
            } else {
                setBackground(isSelected ? UiColors.SELECTION_BACKGROUND
                        : enSurvol ? new Color(0xE8F3FB)
                        : impaire ? new Color(0xF6F9FD) : UiColors.SURFACE);
                setForeground(UiColors.TEXT);
            }

            setBorder(
                    hasFocus ? focusedBorder(dark) : normalBorder
            );

            return this;
        }
    }
}
