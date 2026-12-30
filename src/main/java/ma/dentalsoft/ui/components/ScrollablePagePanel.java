package ma.dentalsoft.ui.components;

import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

/**
 * Conteneur de page verticale unifié pour les écrans multi-blocs DentalSoft :
 * suit exactement la largeur du viewport (aucun débordement ni scroll horizontal de page),
 * permet un défilement vertical fluide et recalcule proprement la hauteur des barres WrapLayout
 * sans jamais écraser ni étirer les blocs.
 */
public class ScrollablePagePanel extends JPanel implements Scrollable {

    private final boolean modeSections;
    private int nextRow;
    private Component bottomGlue;

    public ScrollablePagePanel() {
        super(new GridBagLayout());
        this.modeSections = true;
        setBackground(UiColors.BACKGROUND);
        setBorder(new EmptyBorder(16, 20, 20, 20));
    }

    public ScrollablePagePanel(LayoutManager layout) {
        super(layout);
        this.modeSections = false;
        setBackground(UiColors.BACKGROUND);
    }

    /**
     * Ajoute une section pleine largeur avec un espacement vertical régulier en dessous.
     * Utilise GridBagLayout (weightx=1, weighty=0) + glue en bas afin que chaque section
     * garde exactement sa hauteur préférée (y compris après passage à la ligne d'un WrapLayout).
     */
    public void addSection(JComponent section, int spacingAfter) {
        if (!modeSections) {
            add(section);
            return;
        }
        if (bottomGlue != null) {
            remove(bottomGlue);
        }
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = nextRow++;
        gbc.weightx = 1.0;
        gbc.weighty = 0.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.insets = new Insets(0, 0, Math.max(0, spacingAfter), 0);
        add(section, gbc);

        bottomGlue = Box.createVerticalGlue();
        GridBagConstraints glueGbc = new GridBagConstraints();
        glueGbc.gridx = 0;
        glueGbc.gridy = nextRow;
        glueGbc.weightx = 1.0;
        glueGbc.weighty = 1.0;
        glueGbc.fill = GridBagConstraints.BOTH;
        add(bottomGlue, glueGbc);
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        boolean widthChanged = width != getWidth();
        super.setBounds(x, y, width, height);
        if (widthChanged) {
            revalidate();
        }
    }

    /**
     * Enveloppe une page dans un JScrollPane vertical fluide et sans bordure.
     */
    public static JScrollPane wrap(JComponent body) {
        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setBackground(UiColors.BACKGROUND);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        scroll.getVerticalScrollBar().setBlockIncrement(80);
        return scroll;
    }

    /**
     * Crée un en-tête de page standardisé sans risque de superposition :
     * titre et sous-titre dans CENTER, boutons d'action dans EAST.
     */
    public static JPanel creerEntetePage(String titreTexte, String sousTitreTexte, JComponent... actions) {
        JPanel entete = new BandeauPage(new BorderLayout(12, 4));
        entete.setBorder(new EmptyBorder(12, 30, 12, 16));

        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));

        JLabel titre = new JLabel(titreTexte);
        titre.setFont(UiTypography.pageTitle());
        titre.setForeground(UiColors.PRIMARY);
        titre.setAlignmentX(Component.LEFT_ALIGNMENT);
        titres.add(titre);

        if (sousTitreTexte != null && !sousTitreTexte.isBlank()) {
            JLabel sousTitre = new JLabel(sousTitreTexte);
            sousTitre.setFont(UiTypography.caption());
            sousTitre.setForeground(UiColors.SECONDARY);
            sousTitre.setAlignmentX(Component.LEFT_ALIGNMENT);
            titres.add(Box.createVerticalStrut(2));
            titres.add(sousTitre);
        }

        entete.add(titres, BorderLayout.CENTER);

        if (actions != null && actions.length > 0) {
            JPanel barreActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
            barreActions.setOpaque(false);
            for (JComponent action : actions) {
                if (action != null) {
                    barreActions.add(action);
                }
            }
            entete.add(barreActions, BorderLayout.EAST);
        }
        return entete;
    }

    /** Bandeau d'en-tête : carte douce teintée teal, liseré d'accent et halo décoratif. */
    private static final class BandeauPage extends JPanel {
        BandeauPage(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            try {
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                boolean dark = ma.dentalsoft.ui.theme.UiTheme.isDarkMode();
                int w = getWidth();
                int h = getHeight();
                java.awt.Shape forme = new java.awt.geom.RoundRectangle2D.Float(
                        0.5f, 0.5f, w - 2f, h - 2f, 22f, 22f);
                java.awt.Color debut = dark ? ma.dentalsoft.ui.theme.UiTheme.DARK_SURFACE
                        : java.awt.Color.WHITE;
                java.awt.Color fin = dark ? new java.awt.Color(0x17323A) : new java.awt.Color(0xE3F5F3);
                g2.setPaint(new java.awt.GradientPaint(0, 0, debut, w, 0, fin));
                g2.fill(forme);
                java.awt.Shape ancien = g2.getClip();
                g2.clip(forme);
                g2.setColor(new java.awt.Color(20, 184, 166, dark ? 26 : 30));
                g2.fillOval(w - 150, -70, 220, 220);
                g2.setColor(new java.awt.Color(31, 78, 121, dark ? 30 : 16));
                g2.fillOval(w - 70, h - 40, 140, 140);
                g2.setClip(ancien);
                g2.setColor(dark ? ma.dentalsoft.ui.theme.UiTheme.DARK_BORDER
                        : new java.awt.Color(0xCFE6E4));
                g2.draw(forme);
                // Liseré d'accent à gauche du titre
                g2.setPaint(new java.awt.GradientPaint(0, 14, new java.awt.Color(0x14B8A6),
                        0, h - 14, new java.awt.Color(0x1F4E79)));
                g2.fill(new java.awt.geom.RoundRectangle2D.Float(15f, 14f, 5f, Math.max(10f, h - 28f), 5f, 5f));
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    /**
     * Rend un JTable lisible sur toutes les tailles d'écran :
     * occupe 100 % de la largeur lorsque l'espace suffit, et active un scroll horizontal
     * propre en dessous de {@code minWidthForAllColumns} pour ne jamais écraser les colonnes.
     */
    public static void configurerTableResponsive(JTable table, JScrollPane scroll, int minWidthForAllColumns) {
        Runnable ajuster = () -> {
            int w = scroll.getViewport().getWidth();
            if (w <= 0) {
                return;
            }
            int mode = w >= minWidthForAllColumns
                    ? JTable.AUTO_RESIZE_ALL_COLUMNS
                    : JTable.AUTO_RESIZE_OFF;
            if (table.getAutoResizeMode() != mode) {
                table.setAutoResizeMode(mode);
            }
        };
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                ajuster.run();
            }
        });
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 20;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return Math.max(80, visibleRect.height - 40);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
