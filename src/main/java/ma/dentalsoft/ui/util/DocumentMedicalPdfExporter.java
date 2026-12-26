package ma.dentalsoft.ui.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.swing.JEditorPane;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Exporte une feuille médicale (Ordonnance ou Certificat médical, incluant sa signature manuscrite)
 * vers un fichier PDF A4 haute résolution via Apache PDFBox.
 */
public final class DocumentMedicalPdfExporter {

    private DocumentMedicalPdfExporter() {}

    /**
     * Rend le contenu HTML de la feuille médicale en haute résolution (2x) et l'enregistre en PDF A4.
     */
    public static void exporterVersPdf(JEditorPane sourcePane, File destinationPdf) throws IOException {
        int renderWidth = 620;
        JEditorPane offscreen = new JEditorPane("text/html", sourcePane.getText());
        offscreen.setEditable(false);
        offscreen.setBackground(Color.WHITE);
        offscreen.setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 24, 20, 24));
        offscreen.setSize(new Dimension(renderWidth, Short.MAX_VALUE));
        int renderHeight = Math.max(760, offscreen.getPreferredSize().height + 24);
        offscreen.setSize(new Dimension(renderWidth, renderHeight));
        offscreen.doLayout();

        double scale = 2.0;
        BufferedImage img = new BufferedImage(
                (int) Math.round(renderWidth * scale),
                (int) Math.round(renderHeight * scale),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = img.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, img.getWidth(), img.getHeight());
            g2.scale(scale, scale);
            offscreen.paint(g2);
        } finally {
            g2.dispose();
        }

        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            PDImageXObject pdImage = LosslessFactory.createFromImage(doc, img);
            float pageW = page.getMediaBox().getWidth();
            float pageH = page.getMediaBox().getHeight();
            float margin = 32f;
            float maxW = pageW - 2 * margin;
            float maxH = pageH - 2 * margin;

            float ratio = Math.min(maxW / img.getWidth(), maxH / img.getHeight());
            float drawW = img.getWidth() * ratio;
            float drawH = img.getHeight() * ratio;
            float x = (pageW - drawW) / 2f;
            float y = pageH - margin - drawH;

            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.drawImage(pdImage, x, y, drawW, drawH);
            }
            doc.save(destinationPdf);
        }
    }
}
