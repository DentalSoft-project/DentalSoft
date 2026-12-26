package ma.dentalsoft.ui.components;

import javax.imageio.ImageIO;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Aperçu de radiographie panoramique dentaire (fidèle à la maquette
 * « Interface de dossier dentaire moderne »).
 * Affiche un rendu panoramique réaliste par défaut et permet de charger
 * une radiographie patient (PNG/JPG) par simple clic.
 */
public class RadioPanoramiquePanel extends JPanel {

    private BufferedImage customImage;
    private String legende = "Radio panoramique · Cliquer pour importer";
    private boolean hovered;

    public RadioPanoramiquePanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(250, 128));
        setMinimumSize(new Dimension(210, 108));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("Cliquer pour charger une radiographie panoramique du patient");

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                choisirImage();
            }
        };
        addMouseListener(mouse);
    }

    private void choisirImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Importer une radiographie panoramique");
        chooser.setFileFilter(new FileNameExtensionFilter("Images (PNG, JPG, JPEG)", "png", "jpg", "jpeg"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            try {
                BufferedImage img = ImageIO.read(file);
                if (img != null) {
                    customImage = img;
                    legende = file.getName();
                    repaint();
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                        "Impossible de lire l'image : " + ex.getMessage(),
                        "Imagerie", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D clip = new RoundRectangle2D.Double(1, 1, w - 2, h - 2, 16, 16);
            g2.setClip(clip);

            if (customImage != null) {
                Image scaled = customImage.getScaledInstance(w, h, Image.SCALE_SMOOTH);
                g2.drawImage(scaled, 0, 0, w, h, null);
            } else {
                dessinerPanoramiqueSynthetique(g2, w, h);
            }

            // Bandeau discret en bas
            g2.setColor(new Color(10, 22, 36, hovered ? 185 : 135));
            g2.fillRect(0, h - 24, w, 24);
            g2.setColor(new Color(0xE2F1F8));
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            g2.drawString(legende, 10, h - 8);

            // Bordure arrondie
            g2.setClip(null);
            g2.setColor(hovered ? new Color(0x14B8A6) : new Color(0x94A3B8));
            g2.setStroke(new BasicStroke(hovered ? 1.8f : 1.0f));
            g2.draw(clip);
        } finally {
            g2.dispose();
        }
    }

    /** Rendu radiographique panoramique stylisé (maxillaire + mandibule + 16 dents/arcade). */
    private void dessinerPanoramiqueSynthetique(Graphics2D g2, int w, int h) {
        // Fond radiographique sombre avec halo central
        g2.setPaint(new GradientPaint(0, 0, new Color(0x1E252D), w, h, new Color(0x2B3440)));
        g2.fillRect(0, 0, w, h);

        // Halo osseux maxillaire / mandibulaire
        g2.setColor(new Color(220, 232, 245, 28));
        g2.fill(new Ellipse2D.Double(w * 0.06, h * 0.06, w * 0.88, h * 0.78));
        g2.setColor(new Color(180, 198, 215, 24));
        g2.fill(new Ellipse2D.Double(w * 0.14, h * 0.12, w * 0.72, h * 0.66));

        // Ligne inter-occlusale sombre (espace entre les deux arcades)
        int midY = (int) (h * 0.44);
        g2.setColor(new Color(18, 24, 30, 165));
        g2.setStroke(new BasicStroke(3.2f));
        g2.drawArc((int) (w * 0.08), midY - 14, (int) (w * 0.84), 26, 185, 170);

        // Dessin des 14 dents visibles sur l'arcade supérieure et inférieure (couronne + racine)
        int nb = 14;
        double startX = w * 0.11;
        double spanX = w * 0.78;
        double step = spanX / (nb - 1);

        for (int i = 0; i < nb; i++) {
            double norm = (i - (nb - 1) / 2.0) / ((nb - 1) / 2.0); // -1 .. 1
            double curve = 7.0 * (1.0 - norm * norm);
            double x = startX + i * step;
            boolean molaire = Math.abs(norm) > 0.52;
            double tw = molaire ? step * 0.78 : step * 0.66;

            // Racine supérieure (plus pâle)
            double supBaseY = midY - 2 + curve * 0.5;
            g2.setColor(new Color(210, 224, 236, 95));
            g2.fill(new RoundRectangle2D.Double(x - tw * 0.34, supBaseY - 30, tw * 0.68, 20, 5, 5));
            // Couronne supérieure (émail brillant)
            g2.setColor(new Color(242, 248, 255, 195));
            g2.fill(new RoundRectangle2D.Double(x - tw / 2.0, supBaseY - 14, tw, 13, 4, 4));

            // Racine inférieure
            double infBaseY = midY + 5 + curve * 0.5;
            g2.setColor(new Color(205, 220, 232, 85));
            g2.fill(new RoundRectangle2D.Double(x - tw * 0.32, infBaseY + 11, tw * 0.64, 22, 5, 5));
            // Couronne inférieure
            g2.setColor(new Color(236, 244, 252, 185));
            g2.fill(new RoundRectangle2D.Double(x - tw / 2.0, infBaseY, tw, 12, 4, 4));
        }

        // Badge discret "PANORAMIQUE"
        g2.setColor(new Color(20, 184, 166, 175));
        g2.fillRoundRect(w - 78, 8, 70, 16, 8, 8);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
        g2.drawString("RADIO 2D", w - 66, 19);
    }
}
