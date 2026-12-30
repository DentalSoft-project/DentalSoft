package ma.dentalsoft.ui.views.dashboard;

import ma.dentalsoft.ui.components.CardPanel;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Composants graphiques vectoriels (Graphics2D) alignés sur les maquettes
 * des tableaux de bord Administrateur, Médecin et Secrétaire.
 */
public final class DashboardCharts {

    public static final Color NAVY = new Color(0x143D66);
    public static final Color TEAL = new Color(0x14B8A6);
    public static final Color SKY = new Color(0x93C5FD);
    public static final Color SOFT_BLUE_BG = new Color(0xEAF2FB);
    public static final Color SOFT_TEAL_BG = new Color(0xE6F7F5);
    public static final Color SOFT_GREEN_BG = new Color(0xDCFCE7);
    public static final Color GREEN_TEXT = new Color(0x15803D);
    public static final Color TILE_BG = new Color(0xF1F6FC);
    public static final Color TILE_HOVER = new Color(0xE3EEF9);
    public static final Color PURPLE = new Color(0x7C3AED);

    private DashboardCharts() {}

    public enum IconKind {
        PATIENTS, CALENDAR, DOCTOR, DOCUMENT, CHECK, CLOCK, SHIELD, BOLT,
        USER_PLUS, REPORT, SETTINGS, FOLDER, CHART, TOOTH
    }

    /** Carte KPI inspirée des maquettes : icône circulaire pastel, libellé, chiffre fort adaptatif et badge ↑. */
    public static final class KpiCard extends CardPanel {
        private final JLabel lblValeur;
        private final JLabel lblTrend;

        public KpiCard(IconKind icon, String libelle, String valeurInit, String trendInit) {
            super(new BorderLayout(10, 0), 12, 16);

            JLabel badgeIcone = new JLabel(new CircleIcon(icon, 38, SOFT_BLUE_BG, NAVY));
            badgeIcone.setPreferredSize(new Dimension(40, 40));
            badgeIcone.setVerticalAlignment(SwingConstants.CENTER);
            add(badgeIcone, BorderLayout.WEST);

            JPanel centre = new JPanel();
            centre.setOpaque(false);
            centre.setLayout(new BoxLayout(centre, BoxLayout.Y_AXIS));

            JLabel lblTitre = new JLabel(libelle);
            lblTitre.setFont(UiTypography.caption());
            lblTitre.setForeground(UiColors.SECONDARY);
            lblTitre.setAlignmentX(Component.LEFT_ALIGNMENT);

            String texteInit = valeurInit == null ? "0" : valeurInit;
            lblValeur = new JLabel(texteInit);
            lblValeur.setForeground(NAVY);
            lblValeur.setAlignmentX(Component.LEFT_ALIGNMENT);
            ajusterPoliceValeur(texteInit);

            lblTrend = new JLabel();
            lblTrend.setFont(UiTypography.bold(11));
            lblTrend.setForeground(TEAL);
            lblTrend.setAlignmentX(Component.LEFT_ALIGNMENT);
            appliquerTrend(trendInit);

            centre.add(Box.createVerticalGlue());
            centre.add(lblTitre);
            centre.add(Box.createVerticalStrut(2));
            centre.add(lblValeur);
            centre.add(Box.createVerticalStrut(2));
            centre.add(lblTrend);
            centre.add(Box.createVerticalGlue());
            add(centre, BorderLayout.CENTER);
        }

        private void ajusterPoliceValeur(String texte) {
            int len = texte == null ? 0 : texte.length();
            int size = len >= 11 ? 16 : (len >= 8 ? 18 : 22);
            lblValeur.setFont(new Font(UiTypography.body().getFamily(), Font.BOLD, size));
            lblValeur.setToolTipText(texte);
        }

        private javax.swing.Timer animTimer;
        private long valeurCourante = 0L;

        public void setDonnees(long valeur, String trend) {
            if (animTimer != null && animTimer.isRunning()) {
                animTimer.stop();
            }
            final long depart = valeurCourante;
            final long cible = valeur;
            if (depart == cible || !isShowing()) {
                valeurCourante = cible;
                String s = String.valueOf(cible);
                lblValeur.setText(s);
                ajusterPoliceValeur(s);
            } else {
                final int steps = 14; // ~280 ms à 20 ms par frame (non bloquant sur EDT)
                final int[] frame = {0};
                animTimer = new javax.swing.Timer(20, e -> {
                    frame[0]++;
                    double t = Math.min(1.0, frame[0] / (double) steps);
                    double eased = 1.0 - Math.pow(1.0 - t, 3);
                    long v = Math.round(depart + (cible - depart) * eased);
                    String s = String.valueOf(v);
                    lblValeur.setText(s);
                    ajusterPoliceValeur(s);
                    if (frame[0] >= steps) {
                        valeurCourante = cible;
                        String f = String.valueOf(cible);
                        lblValeur.setText(f);
                        ajusterPoliceValeur(f);
                        ((javax.swing.Timer) e.getSource()).stop();
                    }
                });
                animTimer.start();
            }
            appliquerTrend(trend);
        }

        public void setDonneesTexte(String valeurTexte, String trend) {
            if (animTimer != null && animTimer.isRunning()) {
                animTimer.stop();
            }
            String s = valeurTexte == null ? "0" : valeurTexte;
            lblValeur.setText(s);
            ajusterPoliceValeur(s);
            appliquerTrend(trend);
        }

        private void appliquerTrend(String trend) {
            if (trend == null || trend.isBlank()) {
                lblTrend.setText("");
                lblTrend.setVisible(false);
            } else {
                boolean negatif = trend.startsWith("-");
                lblTrend.setText((negatif ? "↓ " : "↑ ") + trend);
                lblTrend.setForeground(negatif ? UiColors.DANGER : TEAL);
                lblTrend.setVisible(true);
            }
        }
    }

    /** En-tête de section avec icône, titre et lien optionnel « Voir tout → ». */
    public static JPanel sectionHeader(IconKind icon, String titre, String texteLien, Runnable actionLien) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);

        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        gauche.setOpaque(false);
        gauche.add(new JLabel(new GlyphIcon(icon, 18, NAVY)));
        JLabel lbl = new JLabel(titre);
        lbl.setFont(new Font(UiTypography.sectionTitle().getFamily(), Font.BOLD, 15));
        lbl.setForeground(NAVY);
        gauche.add(lbl);
        p.add(gauche, BorderLayout.WEST);

        if (texteLien != null && actionLien != null) {
            JButton lien = new JButton(texteLien + " →");
            lien.setFont(UiTypography.bold(12));
            lien.setForeground(ma.dentalsoft.ui.theme.UiTheme.isDarkMode()
                    ? new Color(0x60A5FA) : new Color(0x1D4ED8));
            lien.setBorderPainted(false);
            lien.setContentAreaFilled(false);
            lien.setFocusPainted(false);
            lien.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            lien.addActionListener(e -> actionLien.run());
            p.add(lien, BorderLayout.EAST);
        }
        return p;
    }

    /** Badge pilule arrondi (ex. « En ligne », « 09:30 », « Dernière visite : Aujourd'hui »). */
    public static JLabel pill(String texte, Color bg, Color fg) {
        JLabel lbl = new JLabel(texte) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(bg);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        lbl.setOpaque(false);
        lbl.putClientProperty(ma.dentalsoft.ui.theme.UiTheme.KEY_THEME_SKIP, Boolean.TRUE);
        lbl.setForeground(fg);
        lbl.setFont(UiTypography.bold(11));
        lbl.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        lbl.setHorizontalAlignment(SwingConstants.CENTER);
        return lbl;
    }

    /** Tuile d'action rapide (grille 2×2 Admin ou 1×4 Secrétaire). */
    public static JButton quickActionTile(IconKind icon, String texte, Runnable onClick) {
        JButton btn = new JButton("<html><center>" + texte + "</center></html>") {
            private boolean hover;

            {
                setOpaque(false);
                setContentAreaFilled(false);
                setBorderPainted(false);
                setFocusPainted(false);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setVerticalTextPosition(SwingConstants.BOTTOM);
                setHorizontalTextPosition(SwingConstants.CENTER);
                setIcon(new GlyphIcon(icon, 22, NAVY));
                setIconTextGap(8);
                setFont(UiTypography.bold(12));
                setForeground(NAVY);
                setBorder(BorderFactory.createEmptyBorder(14, 10, 14, 10));
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hover = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        hover = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    boolean dark = ma.dentalsoft.ui.theme.UiTheme.isDarkMode();
                    g2.setColor(dark
                            ? (hover ? new Color(0x253349) : new Color(0x1C2536))
                            : (hover ? TILE_HOVER : TILE_BG));
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        btn.addActionListener(e -> {
            if (onClick != null) {
                onClick.run();
            }
        });
        return btn;
    }

    public record Series(String label, Color color, List<Integer> values, boolean fillArea) {}

    /** Graphique en courbes / aires avec grille horizontale, points et légende. */
    public static final class LineChartPanel extends JPanel {
        private List<String> xLabels = List.of();
        private List<Series> series = List.of();
        private boolean showLegend = true;

        public LineChartPanel(boolean showLegend) {
            this.showLegend = showLegend;
            setOpaque(false);
            setPreferredSize(new Dimension(420, 220));
            setMinimumSize(new Dimension(260, 180));
        }

        public void setData(List<String> xLabels, List<Series> series) {
            this.xLabels = xLabels == null ? List.of() : List.copyOf(xLabels);
            this.series = series == null ? List.of() : List.copyOf(series);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();
                int topPad = showLegend && !series.isEmpty() ? 30 : 14;
                int leftPad = 38;
                int rightPad = 18;
                int bottomPad = 26;
                int chartW = Math.max(40, w - leftPad - rightPad);
                int chartH = Math.max(40, h - topPad - bottomPad);

                boolean dark = ma.dentalsoft.ui.theme.UiTheme.isDarkMode();
                Color txtLegend = dark ? ma.dentalsoft.ui.theme.UiTheme.DARK_TEXT : UiColors.TEXT;
                Color txtAxis = dark ? ma.dentalsoft.ui.theme.UiTheme.DARK_TEXT_MUTED : UiColors.SECONDARY;
                Color gridLine = dark ? ma.dentalsoft.ui.theme.UiTheme.DARK_BORDER : new Color(0xE8EEF5);

                // Légende en haut à droite
                if (showLegend && !series.isEmpty()) {
                    g2.setFont(UiTypography.caption());
                    FontMetrics fm = g2.getFontMetrics();
                    int totalW = 0;
                    for (Series s : series) {
                        totalW += 16 + fm.stringWidth(s.label()) + 16;
                    }
                    int lx = Math.max(leftPad, w - rightPad - totalW + 16);
                    int ly = 14;
                    for (Series s : series) {
                        g2.setColor(s.color());
                        g2.fillOval(lx, ly - 8, 9, 9);
                        g2.setColor(txtLegend);
                        g2.drawString(s.label(), lx + 13, ly);
                        lx += 16 + fm.stringWidth(s.label()) + 16;
                    }
                }

                int maxVal = 4;
                for (Series s : series) {
                    for (int v : s.values()) {
                        if (v > maxVal) {
                            maxVal = v;
                        }
                    }
                }
                int niceMax = roundUpAxis(maxVal);

                // Grille horizontale + graduations Y
                g2.setFont(UiTypography.caption());
                int steps = 4;
                for (int i = 0; i <= steps; i++) {
                    int y = topPad + (int) Math.round((chartH * i) / (double) steps);
                    int val = niceMax - (int) Math.round((niceMax * i) / (double) steps);
                    g2.setColor(gridLine);
                    g2.setStroke(new BasicStroke(1f));
                    g2.drawLine(leftPad, y, leftPad + chartW, y);
                    g2.setColor(txtAxis);
                    String txt = String.valueOf(val);
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(txt, leftPad - fm.stringWidth(txt) - 8, y + 4);
                }

                // Labels X
                int n = xLabels.size();
                if (n > 0) {
                    FontMetrics fm = g2.getFontMetrics();
                    g2.setColor(txtAxis);
                    for (int i = 0; i < n; i++) {
                        double x = n == 1 ? leftPad + chartW / 2.0 : leftPad + (chartW * i) / (double) (n - 1);
                        String lbl = xLabels.get(i);
                        g2.drawString(lbl, (int) Math.round(x - fm.stringWidth(lbl) / 2.0), topPad + chartH + 18);
                    }
                }

                // Courbes + aires
                for (Series s : series) {
                    List<Integer> vals = s.values();
                    if (vals.isEmpty()) {
                        continue;
                    }
                    int count = vals.size();
                    double[] xs = new double[count];
                    double[] ys = new double[count];
                    for (int i = 0; i < count; i++) {
                        xs[i] = count == 1 ? leftPad + chartW / 2.0 : leftPad + (chartW * i) / (double) (count - 1);
                        double ratio = vals.get(i) / (double) niceMax;
                        ys[i] = topPad + chartH - ratio * chartH;
                    }

                    GeneralPath line = buildSmoothPath(xs, ys);
                    if (s.fillArea()) {
                        GeneralPath area = (GeneralPath) line.clone();
                        area.lineTo(xs[count - 1], topPad + chartH);
                        area.lineTo(xs[0], topPad + chartH);
                        area.closePath();
                        Color c = s.color();
                        g2.setPaint(new GradientPaint(
                                0, topPad, new Color(c.getRed(), c.getGreen(), c.getBlue(), 60),
                                0, topPad + chartH, new Color(c.getRed(), c.getGreen(), c.getBlue(), 6)));
                        g2.fill(area);
                    }

                    g2.setColor(s.color());
                    g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(line);

                    for (int i = 0; i < count; i++) {
                        g2.setColor(Color.WHITE);
                        g2.fillOval((int) Math.round(xs[i] - 4.5), (int) Math.round(ys[i] - 4.5), 9, 9);
                        g2.setColor(s.color());
                        g2.fillOval((int) Math.round(xs[i] - 3), (int) Math.round(ys[i] - 3), 6, 6);
                    }
                }
            } finally {
                g2.dispose();
            }
        }

        private static GeneralPath buildSmoothPath(double[] xs, double[] ys) {
            GeneralPath path = new GeneralPath();
            path.moveTo(xs[0], ys[0]);
            if (xs.length == 1) {
                return path;
            }
            for (int i = 0; i < xs.length - 1; i++) {
                double midX = (xs[i] + xs[i + 1]) / 2.0;
                path.curveTo(midX, ys[i], midX, ys[i + 1], xs[i + 1], ys[i + 1]);
            }
            return path;
        }

        private static int roundUpAxis(int max) {
            if (max <= 4) {
                return 4;
            }
            if (max <= 20) {
                return ((max + 3) / 4) * 4;
            }
            int step = (int) Math.pow(10, Math.floor(Math.log10(max))) / 2;
            step = Math.max(5, step);
            return ((max + step - 1) / step) * step;
        }
    }

    public record DonutSlice(String label, int value, Color color) {}

    /** Graphique Donut avec total centré et légende à droite. */
    public static final class DonutChartPanel extends JPanel {
        private final String centerSubtitle;
        private List<DonutSlice> slices = List.of();
        private final JPanel legendPanel = new JPanel();
        private final DonutCanvas canvas = new DonutCanvas();

        public DonutChartPanel(String centerSubtitle) {
            this.centerSubtitle = centerSubtitle;
            setOpaque(false);
            setLayout(new BorderLayout(16, 0));
            canvas.setPreferredSize(new Dimension(132, 132));
            add(canvas, BorderLayout.WEST);

            legendPanel.setOpaque(false);
            legendPanel.setLayout(new BoxLayout(legendPanel, BoxLayout.Y_AXIS));
            JPanel wrapLegend = new JPanel(new GridBagLayout());
            wrapLegend.setOpaque(false);
            wrapLegend.add(legendPanel);
            add(wrapLegend, BorderLayout.CENTER);
        }

        public void setSlices(List<DonutSlice> slices) {
            this.slices = slices == null ? List.of() : List.copyOf(slices);
            int total = this.slices.stream().mapToInt(DonutSlice::value).sum();
            canvas.setData(this.slices, total, centerSubtitle);

            legendPanel.removeAll();
            for (DonutSlice s : this.slices) {
                int pct = total == 0 ? 0 : (int) Math.round((s.value() * 100.0) / total);
                JPanel row = new JPanel(new BorderLayout(12, 0));
                row.setOpaque(false);
                row.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));

                JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
                left.setOpaque(false);
                left.add(new JLabel(new DotIcon(s.color(), 9)));
                JLabel lbl = new JLabel(s.label());
                lbl.setFont(UiTypography.caption());
                lbl.setForeground(UiColors.TEXT);
                left.add(lbl);

                JLabel val = new JLabel(s.value() + " (" + pct + "%)");
                val.setFont(UiTypography.bold(12));
                val.setForeground(NAVY);

                row.add(left, BorderLayout.WEST);
                row.add(val, BorderLayout.EAST);
                legendPanel.add(row);
            }
            if (this.slices.isEmpty()) {
                JLabel vide = new JLabel("Aucune donnée enregistrée");
                vide.setFont(UiTypography.caption());
                vide.setForeground(UiColors.SECONDARY);
                legendPanel.add(vide);
            }
            revalidate();
            repaint();
        }

        private static final class DonutCanvas extends JPanel {
            private List<DonutSlice> slices = List.of();
            private int total;
            private String subtitle = "";

            DonutCanvas() {
                setOpaque(false);
            }

            void setData(List<DonutSlice> slices, int total, String subtitle) {
                this.slices = slices;
                this.total = total;
                this.subtitle = subtitle;
                repaint();
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int size = Math.min(getWidth(), getHeight()) - 14;
                    int x = (getWidth() - size) / 2;
                    int y = (getHeight() - size) / 2;
                    float stroke = 17f;
                    g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));

                    if (total <= 0) {
                        g2.setColor(new Color(0xE2E8F0));
                        g2.draw(new Arc2D.Double(x + stroke / 2, y + stroke / 2, size - stroke, size - stroke, 0, 360, Arc2D.OPEN));
                    } else {
                        double start = 90.0;
                        for (DonutSlice s : slices) {
                            if (s.value() <= 0) {
                                continue;
                            }
                            double angle = -(s.value() * 360.0) / total;
                            g2.setColor(s.color());
                            g2.draw(new Arc2D.Double(
                                    x + stroke / 2, y + stroke / 2,
                                    size - stroke, size - stroke,
                                    start, angle + 1.5, Arc2D.OPEN));
                            start += angle;
                        }
                    }

                    // Texte au centre
                    boolean dark = ma.dentalsoft.ui.theme.UiTheme.isDarkMode();
                    String totalStr = String.valueOf(total);
                    g2.setFont(new Font(UiTypography.body().getFamily(), Font.BOLD, 20));
                    g2.setColor(dark ? ma.dentalsoft.ui.theme.UiTheme.DARK_TEXT : NAVY);
                    FontMetrics fm1 = g2.getFontMetrics();
                    g2.drawString(totalStr, (getWidth() - fm1.stringWidth(totalStr)) / 2, getHeight() / 2 + 2);

                    g2.setFont(UiTypography.caption());
                    g2.setColor(dark ? ma.dentalsoft.ui.theme.UiTheme.DARK_TEXT_MUTED : UiColors.SECONDARY);
                    FontMetrics fm2 = g2.getFontMetrics();
                    g2.drawString(subtitle, (getWidth() - fm2.stringWidth(subtitle)) / 2, getHeight() / 2 + 18);
                } finally {
                    g2.dispose();
                }
            }
        }
    }

    /** Mini-calendrier hebdomadaire pour le tableau de bord Secrétaire. */
    public static final class WeeklyMiniCalendarPanel extends JPanel {
        private static final String[] JOURS = {"Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim"};
        private static final int[] HEURES = {9, 10, 11, 12, 13, 14, 15, 16};
        private static final DateTimeFormatter FMT_JM = DateTimeFormatter.ofPattern("dd/MM");
        private final Runnable onOpenAgenda;

        public WeeklyMiniCalendarPanel(Runnable onOpenAgenda) {
            this.onOpenAgenda = onOpenAgenda;
            setOpaque(false);
            setLayout(new BorderLayout());
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (onOpenAgenda != null) {
                        onOpenAgenda.run();
                    }
                }
            });
        }

        public void setDonnees(LocalDate debutSemaine, List<DashboardDataService.RdvItem> rdvs) {
            removeAll();
            LocalDate lundi = debutSemaine == null ? LocalDate.now().with(DayOfWeek.MONDAY) : debutSemaine;
            LocalDate today = LocalDate.now();

            JPanel grille = new JPanel(new GridBagLayout());
            grille.setOpaque(false);
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.fill = GridBagConstraints.BOTH;
            gbc.insets = new Insets(2, 2, 2, 2);

            // En-têtes jours
            gbc.gridy = 0;
            gbc.gridx = 0;
            gbc.weightx = 0.0;
            grille.add(new JLabel(""), gbc);

            for (int d = 0; d < 7; d++) {
                LocalDate date = lundi.plusDays(d);
                boolean estAuj = date.equals(today);
                JLabel head = new JLabel("<html><center>" + JOURS[d] + "<br><b>" + date.format(FMT_JM) + "</b></center></html>", SwingConstants.CENTER);
                head.setFont(UiTypography.caption());
                head.setOpaque(estAuj);
                if (estAuj) {
                    head.setBackground(NAVY);
                    head.setForeground(Color.WHITE);
                } else {
                    head.setForeground(UiColors.SECONDARY);
                }
                head.setBorder(BorderFactory.createEmptyBorder(5, 4, 5, 4));
                gbc.gridx = d + 1;
                gbc.weightx = 1.0;
                grille.add(head, gbc);
            }

            // Créneaux 09:00..16:00 (on affiche 5 lignes compactes 09..13 par défaut, ou plus si RDV après 13h)
            int maxHeure = 13;
            if (rdvs != null) {
                for (var r : rdvs) {
                    if (r.debut() != null && r.debut().getHour() > maxHeure) {
                        maxHeure = Math.min(17, r.debut().getHour());
                    }
                }
            }
            List<Integer> heuresVisibles = new ArrayList<>();
            for (int h : HEURES) {
                if (h <= maxHeure) {
                    heuresVisibles.add(h);
                }
            }

            for (int rIdx = 0; rIdx < heuresVisibles.size(); rIdx++) {
                int heure = heuresVisibles.get(rIdx);
                gbc.gridy = rIdx + 1;
                gbc.gridx = 0;
                gbc.weightx = 0.0;
                gbc.weighty = 1.0;
                JLabel lblH = new JLabel(String.format("%02d:00", heure));
                lblH.setFont(UiTypography.caption());
                lblH.setForeground(UiColors.SECONDARY);
                lblH.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
                grille.add(lblH, gbc);

                for (int d = 0; d < 7; d++) {
                    LocalDate date = lundi.plusDays(d);
                    DashboardDataService.RdvItem match = trouverRdv(rdvs, date, heure);
                    JPanel cell = new JPanel(new BorderLayout());
                    cell.setPreferredSize(new Dimension(92, 46));
                    if (match != null) {
                        boolean teal = (d % 2 == 1);
                        cell.setBackground(teal ? SOFT_TEAL_BG : SOFT_BLUE_BG);
                        cell.setBorder(BorderFactory.createLineBorder(teal ? new Color(0x99F6E4) : new Color(0xBFDBFE), 1, true));
                        String motifCourt = match.motif() == null ? "" : match.motif();
                        if (motifCourt.length() > 16) {
                            motifCourt = motifCourt.substring(0, 15) + "…";
                        }
                        JLabel chip = new JLabel(
                                "<html><center><b>" + match.heure() + " · " + match.nomPatient()
                                        + "</b><br><span style='color:#475569;font-size:9px'>"
                                        + motifCourt + "</span></center></html>",
                                SwingConstants.CENTER);
                        chip.setFont(new Font(UiTypography.caption().getFamily(), Font.PLAIN, 10));
                        chip.setForeground(NAVY);
                        chip.setToolTipText(match.heure() + " · " + match.nomPatient()
                                + " — " + match.motif() + " (" + match.statut() + ")");
                        cell.add(chip, BorderLayout.CENTER);
                    } else {
                        cell.setBackground(Color.WHITE);
                        cell.setBorder(BorderFactory.createLineBorder(new Color(0xF1F5F9), 1));
                    }
                    gbc.gridx = d + 1;
                    gbc.weightx = 1.0;
                    grille.add(cell, gbc);
                }
            }

            add(grille, BorderLayout.CENTER);
            revalidate();
            repaint();
        }

        private DashboardDataService.RdvItem trouverRdv(
                List<DashboardDataService.RdvItem> rdvs, LocalDate date, int heure) {
            if (rdvs == null) {
                return null;
            }
            for (var r : rdvs) {
                if (r.debut() != null
                        && r.debut().toLocalDate().equals(date)
                        && r.debut().getHour() == heure) {
                    return r;
                }
            }
            return null;
        }
    }

    /** Petite pastille colorée ronde. */
    public static final class DotIcon implements Icon {
        private final Color color;
        private final int size;

        public DotIcon(Color color, int size) {
            this.color = color;
            this.size = size;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(x, y, size, size);
            } finally {
                g2.dispose();
            }
        }
    }

    /** Icône vectorielle dans un cercle pastel. */
    public static final class CircleIcon implements Icon {
        private final IconKind kind;
        private final int size;
        private final Color bg;
        private final Color fg;

        public CircleIcon(IconKind kind, int size, Color bg, Color fg) {
            this.kind = kind;
            this.size = size;
            this.bg = bg;
            this.fg = fg;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fillOval(x, y, size, size);
                int inner = Math.max(14, size / 2);
                new GlyphIcon(kind, inner, fg).paintIcon(c, g2, x + (size - inner) / 2, y + (size - inner) / 2);
            } finally {
                g2.dispose();
            }
        }
    }

    /** Icône vectorielle légère (pas de dépendance externe). */
    public static final class GlyphIcon implements Icon {
        private final IconKind kind;
        private final int size;
        private final Color color;

        public GlyphIcon(IconKind kind, int size, Color color) {
            this.kind = kind;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int s = size;
                switch (kind) {
                    case PATIENTS, DOCTOR, USER_PLUS -> {
                        g2.drawOval(x + s / 3, y + 2, s / 3, s / 3);
                        g2.drawArc(x + 2, y + s / 2, s - 4, s / 2, 0, 180);
                    }
                    case CALENDAR -> {
                        g2.drawRoundRect(x + 2, y + 4, s - 4, s - 6, 4, 4);
                        g2.drawLine(x + 2, y + 8, x + s - 2, y + 8);
                        g2.drawLine(x + s / 3, y + 2, x + s / 3, y + 6);
                        g2.drawLine(x + (2 * s) / 3, y + 2, x + (2 * s) / 3, y + 6);
                    }
                    case DOCUMENT -> {
                        g2.drawRoundRect(x + 3, y + 2, s - 6, s - 4, 3, 3);
                        g2.drawLine(x + 6, y + s / 2 - 2, x + s - 6, y + s / 2 - 2);
                        g2.drawLine(x + 6, y + s / 2 + 2, x + s - 6, y + s / 2 + 2);
                    }
                    case CHECK -> {
                        g2.drawOval(x + 2, y + 2, s - 4, s - 4);
                        g2.drawLine(x + 5, y + s / 2, x + s / 2 - 1, y + s - 6);
                        g2.drawLine(x + s / 2 - 1, y + s - 6, x + s - 5, y + 6);
                    }
                    case CLOCK -> {
                        g2.drawOval(x + 2, y + 2, s - 4, s - 4);
                        g2.drawLine(x + s / 2, y + s / 2, x + s / 2, y + 5);
                        g2.drawLine(x + s / 2, y + s / 2, x + s - 6, y + s / 2 + 2);
                    }
                    case SHIELD -> {
                        int[] px = {x + s / 2, x + s - 3, x + s - 4, x + s / 2, x + 4, x + 3};
                        int[] py = {y + 2, y + 5, y + (2 * s) / 3, y + s - 2, y + (2 * s) / 3, y + 5};
                        g2.drawPolygon(px, py, 6);
                    }
                    case BOLT -> {
                        int[] px = {x + s / 2 + 2, x + 4, x + s / 2, x + s / 2 - 2, x + s - 4, x + s / 2};
                        int[] py = {y + 2, y + s / 2 + 1, y + s / 2 + 1, y + s - 2, y + s / 2 - 1, y + s / 2 - 1};
                        g2.fillPolygon(px, py, 6);
                    }
                    case CHART, REPORT -> {
                        g2.fillRoundRect(x + 3, y + s / 2, 3, s / 2 - 2, 2, 2);
                        g2.fillRoundRect(x + s / 2 - 1, y + 4, 3, s - 6, 2, 2);
                        g2.fillRoundRect(x + s - 6, y + s / 3, 3, (2 * s) / 3 - 2, 2, 2);
                    }
                    case FOLDER -> {
                        g2.drawRoundRect(x + 2, y + 5, s - 4, s - 7, 3, 3);
                        g2.drawLine(x + 2, y + 7, x + s / 2, y + 7);
                    }
                    case TOOTH -> {
                        g2.drawRoundRect(x + 4, y + 3, s - 8, s - 6, 7, 7);
                        g2.drawLine(x + s / 2, y + s - 7, x + s / 2, y + s - 3);
                    }
                    default -> {
                        g2.drawOval(x + 3, y + 3, s - 6, s - 6);
                        g2.drawOval(x + s / 3, y + s / 3, s / 3, s / 3);
                    }
                }
            } finally {
                g2.dispose();
            }
        }
    }
}
