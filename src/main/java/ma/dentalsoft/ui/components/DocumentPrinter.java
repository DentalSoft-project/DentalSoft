package ma.dentalsoft.ui.components;

import ma.dentalsoft.config.ApplicationContext;
import ma.dentalsoft.domain.CabinetMedical;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.service.api.CabinetService;
import ma.dentalsoft.session.SessionManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.print.PageFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Utilitaire d'impression A4 / reçu aux couleurs de DentalSoft,
 * adapté dynamiquement au cabinet de l'utilisateur connecté.
 */
public final class DocumentPrinter {

    private static final Logger LOGGER = Logger.getLogger(DocumentPrinter.class.getName());
    private static final DateTimeFormatter FMT_NOW = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static final Color NAVY = new Color(0x0B2C4D);
    public static final Color TEAL = new Color(0x0D8077);
    public static final Color TEAL_SOFT = new Color(0xE6F7F5);
    public static final Color SURFACE_SOFT = new Color(0xF1F6FC);
    public static final Color BORDER = new Color(0xDCE8F4);
    public static final Color TEXT = new Color(0x1E293B);
    public static final Color MUTED = new Color(0x64748B);
    public static final Color ZEBRA = new Color(0xF8FAFC);

    private DocumentPrinter() {
        throw new AssertionError("Utility class");
    }

    /** Charge le cabinet de l'utilisateur connecté (ou null si indisponible). */
    public static CabinetMedical chargerCabinetCourant() {
        try {
            CabinetService service = ApplicationContext.getInstance().getBean(CabinetService.class);
            if (service == null) {
                return null;
            }
            List<CabinetMedical> cabinets = service.listerCabinets();
            if (cabinets == null || cabinets.isEmpty()) {
                return null;
            }
            Utilisateur u = SessionManager.getInstance().getUtilisateur();
            Long cabinetId = u != null ? u.getCabinetId() : null;
            if (cabinetId != null) {
                for (CabinetMedical c : cabinets) {
                    if (cabinetId.equals(c.getId())) {
                        return c;
                    }
                }
            }
            return cabinets.get(0);
        } catch (Exception ex) {
            LOGGER.log(Level.WARNING, "Impossible de charger le cabinet pour l'impression", ex);
            return null;
        }
    }

    public static String nomCabinet(CabinetMedical cabinet) {
        if (cabinet != null && cabinet.getNom() != null && !cabinet.getNom().isBlank()) {
            String nom = cabinet.getNom().trim();
            return nom.toLowerCase(Locale.ROOT).startsWith("cabinet")
                    ? nom.toUpperCase(Locale.ROOT)
                    : "CABINET DENTAIRE " + nom.toUpperCase(Locale.ROOT);
        }
        return "CABINET DENTAIRE";
    }

    public static void activerQualite(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    /**
     * Dessine l'en-tête institutionnel Navy → Teal avec logo dent, nom et coordonnées du cabinet,
     * et retourne la coordonnée Y juste en dessous de l'en-tête.
     */
    public static int dessinerEntete(
            Graphics2D g, PageFormat pf, CabinetMedical cabinet, String badgeTitre, String sousRef) {
        activerQualite(g);
        int width = (int) Math.max(460, pf.getImageableWidth());
        int x = 16;
        int w = width - 32;
        int headerH = 78;

        // Bandeau Navy -> Teal
        g.setPaint(new GradientPaint(x, 12, NAVY, x + w, 12 + headerH, TEAL));
        g.fill(new RoundRectangle2D.Float(x, 12, w, headerH, 12, 12));

        // Badge logo dent blanc translucide
        g.setColor(new Color(255, 255, 255, 34));
        g.fill(new RoundRectangle2D.Float(x + 14, 28, 44, 44, 10, 10));
        dessinerDent(g, x + 23, 37, 26, new Color(0x99F6E4), 2.0f);

        // Nom du cabinet
        int textX = x + 70;
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.drawString(tronquer(g, nomCabinet(cabinet), w - 235), textX, 40);

        // Coordonnées dynamiques du cabinet
        g.setColor(new Color(0xDCEEF8));
        g.setFont(new Font("SansSerif", Font.PLAIN, 9));
        String ligne1 = construireLigneAdresse(cabinet);
        if (!ligne1.isEmpty()) {
            g.drawString(tronquer(g, ligne1, w - 235), textX, 55);
        }
        String ligne2 = construireLigneContact(cabinet);
        if (!ligne2.isEmpty()) {
            g.drawString(tronquer(g, ligne2, w - 235), textX, 68);
        }

        // Badge type de document à droite
        g.setFont(new Font("SansSerif", Font.BOLD, 10));
        FontMetrics fmBadge = g.getFontMetrics();
        int badgeW = Math.max(115, fmBadge.stringWidth(badgeTitre) + 24);
        int badgeX = x + w - badgeW - 14;
        g.setColor(new Color(255, 255, 255, 28));
        g.fill(new RoundRectangle2D.Float(badgeX, 26, badgeW, 24, 12, 12));
        g.setColor(Color.WHITE);
        int tx = badgeX + (badgeW - fmBadge.stringWidth(badgeTitre)) / 2;
        g.drawString(badgeTitre, tx, 42);

        if (sousRef != null && !sousRef.isBlank()) {
            g.setFont(new Font("SansSerif", Font.BOLD, 9));
            g.setColor(new Color(0xCCFBF1));
            FontMetrics fmSub = g.getFontMetrics();
            g.drawString(sousRef, x + w - 14 - fmSub.stringWidth(sousRef), 66);
        }

        return 12 + headerH + 18;
    }

    /** Dessine une ligne de métadonnées dans une carte douce et retourne le Y suivant. */
    public static int dessinerCarteInfos(Graphics2D g, int x, int y, int w, String[][] paires) {
        int lineH = 16;
        int h = 16 + paires.length * lineH;
        g.setColor(SURFACE_SOFT);
        g.fill(new RoundRectangle2D.Float(x, y, w, h, 8, 8));
        g.setColor(BORDER);
        g.setStroke(new BasicStroke(0.8f));
        g.draw(new RoundRectangle2D.Float(x, y, w, h, 8, 8));

        int cy = y + 18;
        for (String[] paire : paires) {
            g.setFont(new Font("SansSerif", Font.BOLD, 10));
            g.setColor(MUTED);
            g.drawString(paire[0], x + 12, cy);

            g.setFont(new Font("SansSerif", Font.BOLD, 10));
            g.setColor(TEXT);
            g.drawString(paire[1] == null ? "—" : paire[1], x + 125, cy);
            cy += lineH;
        }
        return y + h + 16;
    }

    /** Dessine le pied de page discret en bas de page. */
    public static void dessinerPiedDePage(Graphics2D g, PageFormat pf, CabinetMedical cabinet) {
        int width = (int) Math.max(460, pf.getImageableWidth());
        int height = (int) Math.max(300, pf.getImageableHeight());
        int x = 16;
        int w = width - 32;
        int fy = height - 28;

        g.setColor(BORDER);
        g.setStroke(new BasicStroke(0.8f));
        g.drawLine(x, fy - 12, x + w, fy - 12);

        g.setFont(new Font("SansSerif", Font.PLAIN, 8));
        g.setColor(MUTED);
        String gauche = "Document généré par DentalSoft le " + LocalDateTime.now().format(FMT_NOW);
        g.drawString(gauche, x, fy);

        String droite = nomCabinet(cabinet);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(droite, x + w - fm.stringWidth(droite), fy);
    }

    public static void drawRight(Graphics2D g, String text, int rightX, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, rightX - fm.stringWidth(text), y);
    }

    public static String tronquer(Graphics2D g, String text, int maxWidth) {
        if (text == null) {
            return "";
        }
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String s = text;
        while (s.length() > 3 && fm.stringWidth(s + "…") > maxWidth) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "…";
    }

    private static String construireLigneAdresse(CabinetMedical c) {
        if (c == null || c.getAdresse() == null || c.getAdresse().isBlank()) {
            return "";
        }
        return c.getAdresse().trim();
    }

    private static String construireLigneContact(CabinetMedical c) {
        if (c == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (c.getTelephone1() != null && !c.getTelephone1().isBlank()) {
            sb.append("Tél : ").append(c.getTelephone1().trim());
            if (c.getTelephone2() != null && !c.getTelephone2().isBlank()) {
                sb.append(" / ").append(c.getTelephone2().trim());
            }
        }
        if (c.getEmail() != null && !c.getEmail().isBlank()) {
            if (!sb.isEmpty()) sb.append("  •  ");
            sb.append(c.getEmail().trim());
        }
        if (c.getSiteWeb() != null && !c.getSiteWeb().isBlank()) {
            if (!sb.isEmpty()) sb.append("  •  ");
            sb.append(c.getSiteWeb().trim());
        }
        return sb.toString();
    }

    private static void dessinerDent(Graphics2D g2, double x, double y, double size, Color color, float stroke) {
        Path2D p = new Path2D.Double();
        double s = size;
        p.moveTo(x + s * 0.24, y + s * 0.08);
        p.curveTo(x + s * 0.06, y + s * 0.08, x + s * 0.04, y + s * 0.38, x + s * 0.16, y + s * 0.56);
        p.curveTo(x + s * 0.22, y + s * 0.78, x + s * 0.25, y + s * 0.94, x + s * 0.34, y + s * 0.94);
        p.curveTo(x + s * 0.42, y + s * 0.94, x + s * 0.44, y + s * 0.68, x + s * 0.50, y + s * 0.68);
        p.curveTo(x + s * 0.56, y + s * 0.68, x + s * 0.58, y + s * 0.94, x + s * 0.66, y + s * 0.94);
        p.curveTo(x + s * 0.75, y + s * 0.94, x + s * 0.78, y + s * 0.78, x + s * 0.84, y + s * 0.56);
        p.curveTo(x + s * 0.96, y + s * 0.38, x + s * 0.94, y + s * 0.08, x + s * 0.76, y + s * 0.08);
        p.curveTo(x + s * 0.64, y + s * 0.08, x + s * 0.56, y + s * 0.18, x + s * 0.50, y + s * 0.18);
        p.curveTo(x + s * 0.44, y + s * 0.18, x + s * 0.36, y + s * 0.08, x + s * 0.24, y + s * 0.08);
        p.closePath();
        g2.setColor(color);
        g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(p);
    }
}
