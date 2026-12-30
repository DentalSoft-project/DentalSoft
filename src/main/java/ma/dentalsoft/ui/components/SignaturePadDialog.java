package ma.dentalsoft.ui.components;

import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Dialogue de dessin de signature manuscrite pour ordonnances et certificats médicaux.
 * Enregistre la signature PNG par praticien dans ~/.dentalsoft/signatures/ afin qu'elle
 * s'applique automatiquement aux documents suivants.
 */
public class SignaturePadDialog extends JDialog {

    private final List<Path2D> traits = new ArrayList<>();
    private Path2D traitCourant;
    private final JPanel zoneDessin;
    private File fichierSignature;
    private boolean validee;

    public SignaturePadDialog(Window owner, String clePraticien) {
        super(owner, "Dessiner votre signature", ModalityType.APPLICATION_MODAL);
        setLayout(new BorderLayout(0, 12));
        getContentPane().setBackground(new Color(0xF8FAFC));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel titre = new JLabel("Dessinez votre signature manuscrite ci-dessous");
        titre.setFont(UiTypography.bold(15));
        titre.setForeground(UiColors.PRIMARY);
        JLabel sous = new JLabel("Elle sera ajoutée automatiquement à vos ordonnances, certificats médicaux et exports PDF.");
        sous.setFont(UiTypography.caption());
        sous.setForeground(UiColors.SECONDARY);
        JPanel entete = new JPanel(new BorderLayout(0, 4));
        entete.setOpaque(false);
        entete.add(titre, BorderLayout.NORTH);
        entete.add(sous, BorderLayout.SOUTH);

        zoneDessin = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    // Ligne de base discrète pour guider la signature
                    g2.setColor(new Color(0xE2E8F0));
                    g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                            10f, new float[]{5f, 5f}, 0f));
                    int baseY = (int) (getHeight() * 0.74);
                    g2.drawLine(24, baseY, getWidth() - 24, baseY);

                    if (traits.isEmpty()) {
                        g2.setColor(new Color(0x94A3B8));
                        g2.setFont(UiTypography.caption());
                        g2.drawString("Signez ici avec la souris ou le stylet...", 26, baseY - 12);
                    }

                    g2.setColor(new Color(0x0F2942));
                    g2.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    for (Path2D path : traits) {
                        g2.draw(path);
                    }
                } finally {
                    g2.dispose();
                }
            }
        };
        zoneDessin.setBackground(Color.WHITE);
        zoneDessin.setPreferredSize(new Dimension(480, 190));
        zoneDessin.setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        zoneDessin.setBorder(BorderFactory.createLineBorder(new Color(0x7DD3FC), 2, true));

        MouseAdapter drawListener = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                traitCourant = new Path2D.Double();
                Point p = e.getPoint();
                traitCourant.moveTo(p.x, p.y);
                traitCourant.lineTo(p.x + 0.1, p.y + 0.1);
                traits.add(traitCourant);
                zoneDessin.repaint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (traitCourant != null) {
                    Point p = e.getPoint();
                    traitCourant.lineTo(p.x, p.y);
                    zoneDessin.repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                traitCourant = null;
            }
        };
        zoneDessin.addMouseListener(drawListener);
        zoneDessin.addMouseMotionListener(drawListener);

        JButton btnEffacer = new PillButton("Effacer", PillButton.Style.OUTLINED);
        btnEffacer.addActionListener(e -> {
            traits.clear();
            zoneDessin.repaint();
        });

        JButton btnAnnuler = new PillButton("Annuler", PillButton.Style.DANGER_SOFT);
        btnAnnuler.addActionListener(e -> dispose());

        JButton btnValider = new PillButton("✓ Appliquer la signature", PillButton.Style.TEAL_PRIMARY);
        btnValider.addActionListener(e -> {
            try {
                fichierSignature = enregistrerImage(clePraticien);
                validee = true;
                dispose();
            } catch (IOException ex) {
                javax.swing.JOptionPane.showMessageDialog(this,
                        "Impossible d'enregistrer la signature : " + ex.getMessage(),
                        "Signature", javax.swing.JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        boutons.setOpaque(false);
        boutons.add(btnEffacer);
        boutons.add(btnAnnuler);
        boutons.add(btnValider);

        add(entete, BorderLayout.NORTH);
        add(zoneDessin, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(owner);
    }

    private File enregistrerImage(String clePraticien) throws IOException {
        String safe = normaliserCle(clePraticien);
        Path dir = Path.of(System.getProperty("user.home"), ".dentalsoft", "signatures");
        Files.createDirectories(dir);

        // Supprime les anciennes versions pour éviter d'accumuler les fichiers tout en contournant le cache JEditorPane
        File[] anciens = dir.toFile().listFiles((d, name) ->
                name.equals("sig_" + safe + ".png") || (name.startsWith("sig_" + safe + "_") && name.endsWith(".png")));
        if (anciens != null) {
            for (File f : anciens) {
                f.delete();
            }
        }

        File cible = dir.resolve("sig_" + safe + "_" + System.currentTimeMillis() + ".png").toFile();

        int w = Math.max(480, zoneDessin.getWidth());
        int h = Math.max(190, zoneDessin.getHeight());
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0x0F2942));
            g2.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (Path2D path : traits) {
                g2.draw(path);
            }
        } finally {
            g2.dispose();
        }
        ImageIO.write(img, "png", cible);
        return cible;
    }

    private static String normaliserCle(String clePraticien) {
        return (clePraticien == null || clePraticien.isBlank())
                ? "praticien"
                : clePraticien.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    public static File fichierParDefaut(String clePraticien) {
        String safe = normaliserCle(clePraticien);
        File dir = Path.of(System.getProperty("user.home"), ".dentalsoft", "signatures").toFile();
        if (dir.isDirectory()) {
            File[] candidats = dir.listFiles((d, name) ->
                    name.equals("sig_" + safe + ".png") || (name.startsWith("sig_" + safe + "_") && name.endsWith(".png")));
            if (candidats != null && candidats.length > 0) {
                File latest = candidats[0];
                for (File f : candidats) {
                    if (f.lastModified() > latest.lastModified()) {
                        latest = f;
                    }
                }
                return latest;
            }
        }
        return new File(dir, "sig_" + safe + ".png");
    }

    public boolean isValidee() {
        return validee;
    }

    public File getFichierSignature() {
        return fichierSignature;
    }
}
