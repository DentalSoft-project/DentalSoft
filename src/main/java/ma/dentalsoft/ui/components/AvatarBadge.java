package ma.dentalsoft.ui.components;

import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;
import ma.dentalsoft.ui.theme.UserAppearancePrefs;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;

/**
 * Avatar circulaire conforme aux maquettes DentalSoft :
 * affiche la photo de profil personnalisée de l'utilisateur (recadrée en cercle avec bordure douce),
 * ou ses initiales sur la couleur d'avatar choisie, avec pastille optionnelle de présence en ligne.
 */
public final class AvatarBadge extends JComponent {

    private String login;
    private String initiales = "DS";
    private final int diameter;
    private final boolean showOnlineDot;
    private boolean online = true;

    public AvatarBadge(int diameter, boolean showOnlineDot) {
        this.diameter = Math.max(24, diameter);
        this.showOnlineDot = showOnlineDot;
        setOpaque(false);
        Dimension size = new Dimension(this.diameter, this.diameter);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
    }

    public static AvatarBadge fromUtilisateur(Utilisateur utilisateur, int diameter, boolean showOnlineDot) {
        AvatarBadge badge = new AvatarBadge(diameter, showOnlineDot);
        badge.setUtilisateur(utilisateur);
        return badge;
    }

    public void setUtilisateur(Utilisateur utilisateur) {
        if (utilisateur == null) {
            this.login = null;
            this.initiales = "DS";
            this.online = false;
        } else {
            this.login = utilisateur.getLogin();
            this.initiales = calculerInitiales(utilisateur.getPrenom(), utilisateur.getNom());
            this.online = utilisateur.isActif();
        }
        repaint();
    }

    public void setIdentity(String login, String prenom, String nom, boolean online) {
        this.login = login;
        this.initiales = calculerInitiales(prenom, nom);
        this.online = online;
        repaint();
    }

    private static String calculerInitiales(String prenom, String nom) {
        String p = prenom == null || prenom.isBlank() ? "" : prenom.trim().substring(0, 1).toUpperCase();
        String n = nom == null || nom.isBlank() ? "" : nom.trim().substring(0, 1).toUpperCase();
        String res = p + n;
        return res.isEmpty() ? "DS" : res;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int size = Math.min(getWidth(), getHeight()) - 2;
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;
            Ellipse2D.Float cercle = new Ellipse2D.Float(x, y, size, size);

            BufferedImage photo = UserAppearancePrefs.chargerAvatar(login);
            if (photo != null) {
                Graphics2D clipped = (Graphics2D) g2.create();
                try {
                    clipped.setClip(cercle);
                    clipped.drawImage(photo, x, y, size, size, null);
                } finally {
                    clipped.dispose();
                }
            } else {
                Color fond = UserAppearancePrefs.getCouleurAvatar(login).couleur();
                g2.setColor(fond);
                g2.fill(cercle);

                g2.setColor(Color.WHITE);
                int fontSize = Math.max(11, Math.round(size * 0.37f));
                g2.setFont(UiTypography.bold(fontSize));
                FontMetrics fm = g2.getFontMetrics();
                int tx = x + (size - fm.stringWidth(initiales)) / 2;
                int ty = y + ((size - fm.getHeight()) / 2) + fm.getAscent();
                g2.drawString(initiales, tx, ty);
            }

            g2.setColor(new Color(255, 255, 255, 215));
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(cercle);

            if (showOnlineDot) {
                int dotSize = Math.max(8, Math.round(size * 0.25f));
                int dx = x + size - dotSize;
                int dy = y + size - dotSize;
                g2.setColor(Color.WHITE);
                g2.fillOval(dx - 1, dy - 1, dotSize + 2, dotSize + 2);
                g2.setColor(online ? UiColors.ACCENT : UiColors.SECONDARY);
                g2.fillOval(dx, dy, dotSize, dotSize);
            }
        } finally {
            g2.dispose();
        }
    }
}
