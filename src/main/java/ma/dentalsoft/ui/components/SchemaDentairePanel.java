package ma.dentalsoft.ui.components;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Odontogramme / Schéma dentaire interactif FDI à 32 dents (arcades supérieure & inférieure),
 * fidèle à la maquette « Consultation du patient » :
 * - Clic sur une dent : mise en évidence bleu royal + bulle numéro + callback vers le formulaire.
 * - Dents déjà traitées dans la consultation : teinte turquoise douce.
 */
public class SchemaDentairePanel extends JPanel {

    private static final int[] ARCADE_SUP = {18, 17, 16, 15, 14, 13, 12, 11, 21, 22, 23, 24, 25, 26, 27, 28};
    private static final int[] ARCADE_INF = {48, 47, 46, 45, 44, 43, 42, 41, 31, 32, 33, 34, 35, 36, 37, 38};

    private static final Color TOOTH_FILL = Color.WHITE;
    private static final Color TOOTH_STROKE = new Color(0x64748B);
    private static final Color TOOTH_TREATED_FILL = new Color(0xCCFBF1);
    private static final Color TOOTH_TREATED_STROKE = new Color(0x0D9488);
    private static final Color TOOTH_SELECTED_FILL = new Color(0x1D6FE8);
    private static final Color TOOTH_SELECTED_GLOW = new Color(0x93C5FD);
    private static final Color TOOTH_HOVER_STROKE = new Color(0x0284C7);
    private static final Color TEXT_NUM = new Color(0x0F2942);
    private static final Color WATERMARK_BLUE = new Color(0xD8EAFA);

    private static final Map<Integer, String> NOMS_DENTS = creerNomsDents();

    private final List<ToothHit> hits = new ArrayList<>();
    private final Set<Integer> dentsTraitees = new HashSet<>();
    private final java.util.LinkedHashSet<Integer> dentsSelectionnees = new java.util.LinkedHashSet<>(List.of(16));
    private Integer derniereDentCliquee = 16;
    private Integer dentSurvolee;
    private Consumer<Set<Integer>> onSelectionChanged;

    public SchemaDentairePanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(430, 300));
        setMinimumSize(new Dimension(360, 275));

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                Integer found = trouverDent(e.getPoint());
                if (!java.util.Objects.equals(found, dentSurvolee)) {
                    dentSurvolee = found;
                    setCursor(Cursor.getPredefinedCursor(found != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (dentSurvolee != null) {
                    dentSurvolee = null;
                    setCursor(Cursor.getDefaultCursor());
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                Integer found = trouverDent(e.getPoint());
                if (found != null) {
                    if (dentsSelectionnees.contains(found)) {
                        dentsSelectionnees.remove(found);
                        derniereDentCliquee = dentsSelectionnees.isEmpty()
                                ? null
                                : dentsSelectionnees.stream().reduce((a, b) -> b).orElse(null);
                    } else {
                        dentsSelectionnees.add(found);
                        derniereDentCliquee = found;
                    }
                    repaint();
                    notifierSelection();
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    private void notifierSelection() {
        if (onSelectionChanged != null) {
            onSelectionChanged.accept(Collections.unmodifiableSet(new java.util.LinkedHashSet<>(dentsSelectionnees)));
        }
    }

    public void setOnSelectionChanged(Consumer<Set<Integer>> listener) {
        this.onSelectionChanged = listener;
    }

    public void setDentSelectionnee(Integer fdi) {
        dentsSelectionnees.clear();
        if (fdi != null) {
            dentsSelectionnees.add(fdi);
        }
        derniereDentCliquee = fdi;
        repaint();
        notifierSelection();
    }

    public Set<Integer> getDentsSelectionnees() {
        return Collections.unmodifiableSet(new java.util.LinkedHashSet<>(dentsSelectionnees));
    }

    public void selectionnerArcadeSup() {
        dentsSelectionnees.clear();
        for (int fdi : ARCADE_SUP) dentsSelectionnees.add(fdi);
        derniereDentCliquee = 11;
        repaint();
        notifierSelection();
    }

    public void selectionnerArcadeInf() {
        dentsSelectionnees.clear();
        for (int fdi : ARCADE_INF) dentsSelectionnees.add(fdi);
        derniereDentCliquee = 41;
        repaint();
        notifierSelection();
    }

    public void selectionnerTout() {
        dentsSelectionnees.clear();
        for (int fdi : ARCADE_SUP) dentsSelectionnees.add(fdi);
        for (int fdi : ARCADE_INF) dentsSelectionnees.add(fdi);
        derniereDentCliquee = null;
        repaint();
        notifierSelection();
    }

    public void effacerSelection() {
        dentsSelectionnees.clear();
        derniereDentCliquee = null;
        repaint();
        notifierSelection();
    }

    public static String formaterSelection(Set<Integer> selection) {
        if (selection == null || selection.isEmpty()) return "";
        if (selection.size() == 32) return "Toutes (32)";
        if (selection.size() == 16) {
            boolean toutSup = true;
            for (int f : ARCADE_SUP) if (!selection.contains(f)) { toutSup = false; break; }
            if (toutSup) return "Arcade sup.";
            boolean toutInf = true;
            for (int f : ARCADE_INF) if (!selection.contains(f)) { toutInf = false; break; }
            if (toutInf) return "Arcade inf.";
        }
        StringBuilder sb = new StringBuilder();
        for (Integer fdi : selection) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(fdi);
        }
        return sb.toString();
    }

    public static Set<Integer> parserDents(String texte) {
        Set<Integer> res = new HashSet<>();
        if (texte == null || texte.isBlank()) return res;
        String lower = texte.trim().toLowerCase();
        if (lower.contains("toutes")) {
            for (int f : ARCADE_SUP) res.add(f);
            for (int f : ARCADE_INF) res.add(f);
            return res;
        }
        if (lower.contains("sup")) {
            for (int f : ARCADE_SUP) res.add(f);
            return res;
        }
        if (lower.contains("inf")) {
            for (int f : ARCADE_INF) res.add(f);
            return res;
        }
        for (String part : texte.split("[,;/\\s]+")) {
            try {
                int val = Integer.parseInt(part.trim());
                if (NOMS_DENTS.containsKey(val)) res.add(val);
            } catch (NumberFormatException ignored) {}
        }
        return res;
    }

    public void setDentsTraitees(Set<Integer> dents) {
        dentsTraitees.clear();
        if (dents != null) {
            dentsTraitees.addAll(dents);
        }
        repaint();
    }

    public static String libelleAnatomique(Integer fdi) {
        if (fdi == null) return "Aucune dent sélectionnée";
        return NOMS_DENTS.getOrDefault(fdi, "Dent #" + fdi);
    }

    private Integer trouverDent(Point p) {
        for (ToothHit hit : hits) {
            if (hit.shape.contains(p)) {
                return hit.fdi;
            }
        }
        return null;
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
            double cx = w / 2.0;
            double cy = h / 2.0;
            // Grand odontogramme bien rond et ultra-lisible avec marges propres pour les numéros FDI
            double rx = Math.min(w * 0.34, 138);
            double ry = Math.min(h * 0.34, 102);

            // 1. Filigrane dent centrale
            dessinerFiligraneDent(g2, cx, cy, Math.min(rx, ry) * 0.44);

            // 2. Calcul & dessin des 32 dents (16 sup + 16 inf)
            hits.clear();
            dessinerArcade(g2, ARCADE_SUP, cx, cy - 12, rx, ry * 0.88, true);
            dessinerArcade(g2, ARCADE_INF, cx, cy + 12, rx, ry * 0.88, false);

            // 3. Bulle d'appel (callout) sur la dernière dent cliquée
            if (derniereDentCliquee != null && dentsSelectionnees.contains(derniereDentCliquee)) {
                for (ToothHit hit : hits) {
                    if (hit.fdi == derniereDentCliquee) {
                        dessinerCallout(g2, hit, cx);
                        break;
                    }
                }
            }
        } finally {
            g2.dispose();
        }
    }

    private void dessinerArcade(
            Graphics2D g2, int[] fdis, double cx, double cy, double rx, double ry, boolean superieure) {
        int n = fdis.length;
        // Arcade supérieure : de 180° (18) à 0° (28) en passant par le haut (90°)
        // Arcade inférieure : de 180° (48) à 360° (38) en passant par le bas (270°)
        double startDeg = superieure ? 176.0 : 184.0;
        double endDeg = superieure ? 4.0 : 356.0;

        Font numFont = new Font("Segoe UI", Font.BOLD, 11);
        g2.setFont(numFont);
        FontMetrics fm = g2.getFontMetrics();

        for (int i = 0; i < n; i++) {
            double t = i / (double) (n - 1);
            double deg = startDeg + (endDeg - startDeg) * t;
            double rad = Math.toRadians(deg);

            double x = cx + rx * Math.cos(rad);
            double y = cy - ry * Math.sin(rad);

            int fdi = fdis[i];
            int unit = fdi % 10;
            double tw = (unit >= 6) ? 23 : (unit >= 4 ? 20 : 18);
            double th = (unit >= 6) ? 21 : 19;

            Shape toothShape = new RoundRectangle2D.Double(x - tw / 2.0, y - th / 2.0, tw, th, 9, 9);
            hits.add(new ToothHit(fdi, x, y, toothShape));

            boolean selected = dentsSelectionnees.contains(fdi);
            boolean hovered = Integer.valueOf(fdi).equals(dentSurvolee);
            boolean treated = dentsTraitees.contains(fdi);

            if (selected) {
                g2.setColor(new Color(0x93, 0xC5, 0xFD, 125));
                g2.fill(new Ellipse2D.Double(x - tw * 0.76, y - th * 0.76, tw * 1.52, th * 1.52));
                g2.setColor(TOOTH_SELECTED_FILL);
                g2.fill(toothShape);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(toothShape);
            } else {
                // Légère ombre sous la dent pour la faire ressortir clairement
                g2.setColor(new Color(15, 41, 66, 22));
                g2.fill(new RoundRectangle2D.Double(x - tw / 2.0, y - th / 2.0 + 1.5, tw, th, 9, 9));
                g2.setColor(treated ? TOOTH_TREATED_FILL : TOOTH_FILL);
                g2.fill(toothShape);
                g2.setColor(hovered ? TOOTH_HOVER_STROKE : (treated ? TOOTH_TREATED_STROKE : TOOTH_STROKE));
                g2.setStroke(new BasicStroke(hovered || treated ? 2.0f : 1.5f));
                g2.draw(toothShape);
                // Petit relief occlusal (croix douce sur les molaires / prémolaires comme sur la maquette)
                if (unit >= 4) {
                    g2.setColor(new Color(148, 163, 184, 130));
                    g2.setStroke(new BasicStroke(1.0f));
                    g2.drawLine((int) (x - 3), (int) (y - 3), (int) (x + 3), (int) (y + 3));
                    g2.drawLine((int) (x + 3), (int) (y - 3), (int) (x - 3), (int) (y + 3));
                }
            }

            // Numéro FDI à l'extérieur de l'arcade
            double lx = cx + (rx + 23) * Math.cos(rad);
            double ly = cy - (ry + 21) * Math.sin(rad);
            String label = String.valueOf(fdi);
            g2.setColor(selected ? TOOTH_SELECTED_FILL : TEXT_NUM);
            g2.drawString(label, (float) (lx - fm.stringWidth(label) / 2.0), (float) (ly + fm.getAscent() / 2.0 - 1));
        }
    }

    private void dessinerCallout(Graphics2D g2, ToothHit hit, double cx) {
        boolean gauche = hit.x < cx;
        double bx = gauche ? Math.max(10, hit.x - 56) : Math.min(getWidth() - 48, hit.x + 24);
        double by = hit.y - 12;

        g2.setColor(TOOTH_SELECTED_FILL);
        g2.setStroke(new BasicStroke(1.6f));
        g2.drawLine((int) hit.x, (int) hit.y, (int) (bx + 18), (int) (by + 11));

        RoundRectangle2D pill = new RoundRectangle2D.Double(bx, by, 36, 22, 18, 18);
        g2.setColor(TOOTH_SELECTED_FILL);
        g2.fill(pill);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        FontMetrics fm = g2.getFontMetrics();
        String s = String.valueOf(hit.fdi);
        g2.drawString(s, (float) (bx + (36 - fm.stringWidth(s)) / 2.0), (float) (by + 15));
    }

    private void dessinerFiligraneDent(Graphics2D g2, double cx, double cy, double r) {
        Path2D tooth = new Path2D.Double();
        tooth.moveTo(cx - r * 0.55, cy - r * 0.7);
        tooth.curveTo(cx - r * 0.9, cy - r * 0.7, cx - r * 0.95, cy - r * 0.1, cx - r * 0.6, cy + r * 0.35);
        tooth.curveTo(cx - r * 0.45, cy + r * 0.95, cx - r * 0.15, cy + r * 0.95, cx, cy + r * 0.35);
        tooth.curveTo(cx + r * 0.15, cy + r * 0.95, cx + r * 0.45, cy + r * 0.95, cx + r * 0.6, cy + r * 0.35);
        tooth.curveTo(cx + r * 0.95, cy - r * 0.1, cx + r * 0.9, cy - r * 0.7, cx + r * 0.55, cy - r * 0.7);
        tooth.curveTo(cx + r * 0.25, cy - r * 0.7, cx + r * 0.12, cy - r * 0.52, cx, cy - r * 0.52);
        tooth.curveTo(cx - r * 0.12, cy - r * 0.52, cx - r * 0.25, cy - r * 0.7, cx - r * 0.55, cy - r * 0.7);
        tooth.closePath();

        g2.setColor(WATERMARK_BLUE);
        g2.fill(tooth);
    }

    private record ToothHit(int fdi, double x, double y, Shape shape) {}

    private static Map<Integer, String> creerNomsDents() {
        Map<Integer, String> m = new HashMap<>();
        String[] noms = {
                "", "Incisive centrale", "Incisive latérale", "Canine",
                "Première prémolaire", "Deuxième prémolaire",
                "Première molaire", "Deuxième molaire", "Dent de sagesse (3e molaire)"
        };
        for (int q = 1; q <= 4; q++) {
            String quad = switch (q) {
                case 1 -> "supérieure droite";
                case 2 -> "supérieure gauche";
                case 3 -> "inférieure gauche";
                default -> "inférieure droite";
            };
            for (int d = 1; d <= 8; d++) {
                m.put(q * 10 + d, noms[d] + " " + quad);
            }
        }
        return Collections.unmodifiableMap(m);
    }
}
