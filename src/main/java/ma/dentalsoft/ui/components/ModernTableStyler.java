package ma.dentalsoft.ui.components;

import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.Locale;

/**
 * Style de tableau moderne personnalisé (sans grille Excel) :
 * - En-tête bleu pastel arrondi, lignes aérées (42 px) zébrées douces
 * - Badges pilules colorés automatiques pour les colonnes de statut
 * - Montants en gras bleu marine alignés à droite
 */
public final class ModernTableStyler {

    private static final Color HEADER_BG = new Color(0xEDF4FC);
    private static final Color HEADER_FG = new Color(0x0F3559);
    private static final Color ROW_EVEN = Color.WHITE;
    private static final Color ROW_ODD = new Color(0xF8FBFF);
    private static final Color ROW_SEL_BG = new Color(0xE2F8F5);
    private static final Color ROW_SEL_FG = new Color(0x0F3559);
    private static final Color ROW_DIVIDER = new Color(0xEDF2F7);
    private static final Color TEXT_MAIN = new Color(0x1E293B);

    private ModernTableStyler() {}

    public static void apply(JTable table, JScrollPane scrollPane) {
        table.setRowHeight(42);
        table.setShowGrid(false);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(ROW_DIVIDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(ROW_SEL_BG);
        table.setSelectionForeground(ROW_SEL_FG);
        table.setFont(UiTypography.body());

        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 38));
        header.setReorderingAllowed(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xD5E4F2)));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object val, boolean sel, boolean foc, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, val, sel, foc, r, c);
                l.setBackground(HEADER_BG);
                l.setForeground(HEADER_FG);
                l.setFont(UiTypography.bold(12));
                l.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                l.setHorizontalAlignment(SwingConstants.LEFT);
                l.setOpaque(true);
                return l;
            }
        });

        table.setDefaultRenderer(Object.class, new ModernCellRenderer());

        if (scrollPane != null) {
            scrollPane.setBorder(BorderFactory.createLineBorder(new Color(0xDCE8F4), 1, true));
            scrollPane.getViewport().setBackground(Color.WHITE);
        }
    }

    private static final class ModernCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            String text = value == null ? "—" : value.toString();
            String colName = table.getColumnName(column).toLowerCase(Locale.ROOT);

            // Colonne Statut -> badge pilule coloré personnalisé
            if (colName.contains("statut") || colName.contains("règlement") || colName.contains("status")) {
                PillCell pill = new PillCell(text, isSelected ? ROW_SEL_BG : (row % 2 == 0 ? ROW_EVEN : ROW_ODD));
                return pill;
            }

            JLabel l = (JLabel) super.getTableCellRendererComponent(table, text, isSelected, false, row, column);
            l.setOpaque(true);
            l.setBackground(isSelected ? ROW_SEL_BG : (row % 2 == 0 ? ROW_EVEN : ROW_ODD));
            l.setForeground(isSelected ? ROW_SEL_FG : TEXT_MAIN);
            l.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));

            boolean isMoney = text.endsWith("DH") || text.endsWith("MAD")
                    || colName.contains("montant") || colName.contains("prix")
                    || colName.contains("total") || colName.contains("payé") || colName.contains("reste");
            if (isMoney) {
                l.setFont(UiTypography.bold(13));
                l.setForeground(new Color(0x0F3559));
                l.setHorizontalAlignment(SwingConstants.RIGHT);
            } else if (column == 0) {
                l.setFont(UiTypography.bold(12));
                l.setForeground(new Color(0x0F3559));
                l.setHorizontalAlignment(SwingConstants.LEFT);
            } else {
                l.setFont(UiTypography.body());
                l.setHorizontalAlignment(SwingConstants.LEFT);
            }
            return l;
        }
    }

    private static final class PillCell extends JLabel {
        private final Color pillBg;
        private final Color pillFg;
        private final Color cellBg;

        PillCell(String rawStatut, Color cellBg) {
            this.cellBg = cellBg;
            String upper = rawStatut == null ? "" : rawStatut.toUpperCase(Locale.ROOT);
            if (upper.contains("PAYEE") && !upper.contains("NON") && !upper.contains("PARTIEL")) {
                this.pillBg = new Color(0xDCFCE7); this.pillFg = new Color(0x15803D);
                setText("✓  Payé");
            } else if (upper.contains("PARTIEL")) {
                this.pillBg = new Color(0xFEF3C7); this.pillFg = new Color(0xB45309);
                setText("●  Partiel");
            } else if (upper.contains("NON_PAYEE") || upper.contains("ANNULE")) {
                this.pillBg = new Color(0xFEE2E2); this.pillFg = new Color(0xB91C1C);
                setText("✕  " + rawStatut);
            } else if (upper.contains("TERMINEE") || upper.contains("CLOTURE") || upper.contains("ACTIF") || upper.contains("VALIDE")) {
                this.pillBg = new Color(0xD1FAE5); this.pillFg = new Color(0x047857);
                setText("✓  " + formatStatut(rawStatut));
            } else if (upper.contains("EN_COURS") || upper.contains("CONSULTATION") || upper.contains("APPELE")) {
                this.pillBg = new Color(0xCCFBF1); this.pillFg = new Color(0x0F766E);
                setText("●  " + formatStatut(rawStatut));
            } else if (upper.contains("ATTENTE") || upper.contains("SUSPEND")) {
                this.pillBg = new Color(0xFEF3C7); this.pillFg = new Color(0xB45309);
                setText("●  " + formatStatut(rawStatut));
            } else {
                this.pillBg = new Color(0xDBEAFE); this.pillFg = new Color(0x1D4ED8);
                setText("●  " + formatStatut(rawStatut));
            }
            setFont(new Font(UiTypography.body().getFamily(), Font.BOLD, 11));
            setForeground(pillFg);
            setHorizontalAlignment(SwingConstants.CENTER);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        }

        private static String formatStatut(String s) {
            if (s == null || s.isBlank()) return "—";
            return s.replace("_", " ");
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(cellBg);
                g2.fillRect(0, 0, getWidth(), getHeight());

                int padX = 8;
                int h = 24;
                int y = (getHeight() - h) / 2;
                g2.setColor(pillBg);
                g2.fill(new RoundRectangle2D.Float(padX, y, Math.max(40, getWidth() - padX * 2), h, h, h));
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
