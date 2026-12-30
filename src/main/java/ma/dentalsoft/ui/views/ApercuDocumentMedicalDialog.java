package ma.dentalsoft.ui.views;

import ma.dentalsoft.dto.CertificatMedicalDTO;
import ma.dentalsoft.dto.OrdonnanceDTO;
import ma.dentalsoft.dto.PrescriptionDTO;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.components.PillButton;
import ma.dentalsoft.ui.components.SignaturePadDialog;
import ma.dentalsoft.ui.util.DocumentMedicalPdfExporter;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.function.Supplier;

/**
 * Fenêtre d'aperçu papier d'un certificat médical ou d'une ordonnance
 * avec signature manuscrite intégrée (✍ Signer), export PDF A4 (⬇ PDF) et impression.
 */
public final class ApercuDocumentMedicalDialog extends JDialog {

    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JEditorPane apercu = new JEditorPane("text/html", "");
    private final Supplier<String> htmlSupplier;
    private final String prefixePdf;
    private File fichierSignature;
    private long signatureVersion = System.currentTimeMillis();

    public static void ouvrirCertificat(Window owner, CertificatMedicalDTO cert) {
        new ApercuDocumentMedicalDialog(owner,
                "Aperçu du certificat médical #" + cert.id(),
                "Certificat_Medical_" + cert.id(),
                null, cert).setVisible(true);
    }

    public static void ouvrirOrdonnance(Window owner, OrdonnanceDTO ord) {
        new ApercuDocumentMedicalDialog(owner,
                "Aperçu de l'ordonnance #" + ord.id(),
                "Ordonnance_" + ord.id(),
                ord, null).setVisible(true);
    }

    private ApercuDocumentMedicalDialog(
            Window owner, String titre, String prefixePdf, OrdonnanceDTO ord, CertificatMedicalDTO cert) {
        super(owner, titre, ModalityType.APPLICATION_MODAL);
        this.prefixePdf = prefixePdf;
        this.htmlSupplier = ord != null ? () -> genererHtmlOrdonnance(ord) : () -> genererHtmlCertificat(cert);

        setLayout(new BorderLayout(0, 12));
        getContentPane().setBackground(UiColors.BACKGROUND);
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        JPanel entete = new JPanel(new BorderLayout(8, 0));
        entete.setOpaque(false);
        JLabel lblTitre = new JLabel(titre);
        lblTitre.setFont(UiTypography.sectionTitle());
        lblTitre.setForeground(UiColors.PRIMARY);

        JButton btnSigner = new PillButton("✍ Signer", PillButton.Style.OUTLINED);
        btnSigner.addActionListener(e -> ouvrirSignature());

        JButton btnPdf = new PillButton("⬇ Télécharger PDF", PillButton.Style.NAVY_PRIMARY);
        btnPdf.addActionListener(e -> exporterPdf());

        JButton btnImprimer = new PillButton("Imprimer", PillButton.Style.TEAL_PRIMARY);
        btnImprimer.addActionListener(e -> imprimer());

        JButton btnFermer = new PillButton("Fermer", PillButton.Style.OUTLINED);
        btnFermer.addActionListener(e -> dispose());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        actions.add(btnSigner);
        actions.add(btnPdf);
        actions.add(btnImprimer);
        actions.add(btnFermer);

        entete.add(lblTitre, BorderLayout.WEST);
        entete.add(actions, BorderLayout.EAST);

        apercu.setEditable(false);
        apercu.setBackground(Color.WHITE);
        apercu.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        JScrollPane sp = new JScrollPane(apercu);
        sp.setBorder(BorderFactory.createLineBorder(new Color(0x7DD3FC), 2, true));
        sp.getViewport().setBackground(Color.WHITE);
        sp.setPreferredSize(new Dimension(680, 520));

        add(entete, BorderLayout.NORTH);
        add(sp, BorderLayout.CENTER);

        rafraichirHtml();
        pack();
        setLocationRelativeTo(owner);
    }

    private void rafraichirHtml() {
        apercu.setText(htmlSupplier.get());
        apercu.setCaretPosition(0);
    }

    private void ouvrirSignature() {
        var u = SessionManager.getInstance().getUtilisateur();
        String login = u != null ? u.getLogin() : "praticien";
        SignaturePadDialog dlg = new SignaturePadDialog(this, login);
        dlg.setVisible(true);
        if (dlg.isValidee() && dlg.getFichierSignature() != null) {
            fichierSignature = dlg.getFichierSignature();
            signatureVersion = System.currentTimeMillis();
            rafraichirHtml();
        }
    }

    private String blocSignatureHtml() {
        File sig = fichierSignature;
        if (sig == null || !sig.exists()) {
            var u = SessionManager.getInstance().getUtilisateur();
            String login = u != null ? u.getLogin() : "praticien";
            File def = SignaturePadDialog.fichierParDefaut(login);
            if (def.exists()) {
                sig = def;
                fichierSignature = def;
            }
        }
        if (sig != null && sig.exists()) {
            try {
                return "<img src='" + sig.toURI().toURL().toExternalForm() + "' width='160' height='60'/><br>";
            } catch (Exception ignored) {
                return "<img src='" + sig.toURI() + "' width='160' height='60'/><br>";
            }
        }
        return "<div style='height:32px;color:#94A3B8;font-size:10px;font-style:italic;'>(Cliquez sur « ✍ Signer » pour apposer votre signature)</div>";
    }

    private String logoHtml() {
        try {
            File logoFile = new File(System.getProperty("user.home") + "/.dentalsoft/logo_dentalsoft.png");
            if (!logoFile.exists()) {
                logoFile.getParentFile().mkdirs();
                java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(84, 84, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                java.awt.Graphics2D g2 = img.createGraphics();
                try {
                    g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setPaint(new java.awt.GradientPaint(0, 0, new Color(0x0B2C4D), 84, 84, new Color(0x0D9488)));
                    g2.fillRoundRect(2, 2, 80, 80, 22, 22);
                    java.awt.geom.Path2D p = new java.awt.geom.Path2D.Double();
                    double x = 18, y = 16, s = 48;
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
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new java.awt.BasicStroke(4.2f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                    g2.draw(p);
                } finally {
                    g2.dispose();
                }
                javax.imageio.ImageIO.write(img, "png", logoFile);
            }
            return "<img src='" + logoFile.toURI() + "' width='42' height='42'/>";
        } catch (Exception ignored) {
            return "";
        }
    }

    private String genererHtmlCertificat(CertificatMedicalDTO cert) {
        var u = SessionManager.getInstance().getUtilisateur();
        String medecin = u != null ? esc(u.getNomComplet()) : "Dr. Médecin";
        String dateEm = cert.dateEmission() != null ? cert.dateEmission().format(FMT_DATE) : LocalDate.now().format(FMT_DATE);
        String du = cert.dateDebut() != null ? cert.dateDebut().format(FMT_DATE) : "—";
        String au = cert.dateFin() != null ? cert.dateFin().format(FMT_DATE) : "—";

        return "<html><body style='font-family:Segoe UI,sans-serif;font-size:12px;color:#0F172A;'>"
                + "<div style='border-bottom:2px solid #0D9488;padding-bottom:8px;margin-bottom:12px;'>"
                + "<table width='100%'><tr>"
                + "<td width='50'>" + logoHtml() + "</td>"
                + "<td><b style='font-size:18px;color:#0F3559;'>DentalSoft</b><br>"
                + "<span style='font-size:10px;color:#64748B;'>" + esc(ma.dentalsoft.ui.util.CabinetCourantHelper.sousTitreCabinet()) + "</span></td>"
                + "<td align='right'><span style='font-size:11px;color:#64748B;'>Le " + dateEm + "</span></td>"
                + "</tr></table></div>"
                + "<div style='text-align:center;margin:10px 0 14px 0;'>"
                + "<b style='font-size:16px;color:#0F3559;letter-spacing:1px;'>CERTIFICAT MÉDICAL</b>"
                + "</div>"
                + "<p style='line-height:1.6;'>Je soussigné(e), <b>Dr. " + medecin
                + "</b>, chirurgien-dentiste, certifie que le/la patient(e) (Dossier #" + cert.dossierId()
                + ") a bénéficié de soins dentaires nécessitant un repos médical :</p>"
                + "<div style='background:#E0F7FA;padding:10px 14px;margin:12px 0;text-align:center;'>"
                + "<b style='color:#0E7490;font-size:13px;'>Du " + du + " au " + au
                + " (" + cert.dureeJours() + " jour" + (cert.dureeJours() > 1 ? "s" : "") + ")</b>"
                + "</div>"
                + "<p><b>Motif :</b> " + esc(cert.motif()) + "</p>"
                + (cert.noteMedecin() != null && !cert.noteMedecin().isBlank()
                        ? "<p><b>Observations :</b> " + esc(cert.noteMedecin()) + "</p>" : "")
                + "<p style='color:#475569;font-size:10px;margin-top:10px;'>Certificat délivré en main propre à l'intéressé(e) pour faire valoir ce que de droit.</p>"
                + "<div style='margin-top:20px;text-align:right;'>"
                + "<span style='color:#64748B;font-size:10px;'>Signature &amp; cachet du médecin</span><br>"
                + blocSignatureHtml()
                + "<b style='color:#0F3559;font-size:12px;'>Dr. " + medecin + "</b>"
                + "</div></body></html>";
    }

    private String genererHtmlOrdonnance(OrdonnanceDTO ord) {
        var u = SessionManager.getInstance().getUtilisateur();
        String medecin = u != null ? esc(u.getNomComplet()) : "Dr. Médecin";
        String date = ord.dateOrdonnance() != null ? ord.dateOrdonnance().format(FMT_DATE) : LocalDate.now().format(FMT_DATE);

        StringBuilder meds = new StringBuilder("<ul style='margin:8px 0 12px 18px;padding:0;'>");
        for (PrescriptionDTO p : ord.prescriptions()) {
            meds.append("<li style='margin-bottom:8px;'><b>")
                    .append(esc(p.nomMedicament())).append(" ")
                    .append(esc(p.dosage() != null ? p.dosage() : "")).append("</b>")
                    .append(p.forme() != null && !p.forme().isBlank() ? " (" + esc(p.forme()) + ")" : "")
                    .append("<br><span style='color:#334155;'>")
                    .append(esc(p.posologie() != null ? p.posologie() : "Selon prescription"))
                    .append(" · ").append(p.dureeJours()).append(" jours · Qté : ").append(p.quantite())
                    .append("</span>");
            if (p.instructions() != null && !p.instructions().isBlank()) {
                meds.append("<br><span style='color:#0E7490;font-size:10px;'>").append(esc(p.instructions())).append("</span>");
            }
            meds.append("</li>");
        }
        meds.append("</ul>");

        return "<html><body style='font-family:Segoe UI,sans-serif;font-size:12px;color:#0F172A;'>"
                + "<div style='border-bottom:2px solid #0D9488;padding-bottom:8px;margin-bottom:12px;'>"
                + "<table width='100%'><tr>"
                + "<td width='50'>" + logoHtml() + "</td>"
                + "<td><b style='font-size:18px;color:#0F3559;'>DentalSoft</b><br>"
                + "<span style='font-size:10px;color:#64748B;'>" + esc(ma.dentalsoft.ui.util.CabinetCourantHelper.sousTitreCabinet()) + "</span></td>"
                + "<td align='right'><b style='color:#0D9488;font-size:13px;'>ORDONNANCE MÉDICALE</b><br>"
                + "<span style='font-size:10px;color:#64748B;'>Date : " + date + " · Dossier #" + ord.dossierId() + "</span></td>"
                + "</tr></table></div>"
                + "<b style='color:#0F3559;'>Médicaments prescrits :</b>"
                + meds
                + "<div style='margin-top:20px;text-align:right;'>"
                + "<span style='color:#64748B;font-size:10px;'>Signature &amp; cachet du praticien</span><br>"
                + blocSignatureHtml()
                + "<b style='color:#0F3559;font-size:12px;'>Dr. " + medecin + "</b>"
                + "</div></body></html>";
    }

    private void exporterPdf() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Enregistrer en PDF");
        chooser.setSelectedFile(new File(prefixePdf + "_" + LocalDate.now() + ".pdf"));
        chooser.setFileFilter(new FileNameExtensionFilter("Fichier PDF (*.pdf)", "pdf"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File cible = chooser.getSelectedFile();
        if (!cible.getName().toLowerCase().endsWith(".pdf")) {
            cible = new File(cible.getAbsolutePath() + ".pdf");
        }
        try {
            DocumentMedicalPdfExporter.exporterVersPdf(apercu, cible);
            int choix = JOptionPane.showConfirmDialog(this,
                    "PDF enregistré :\n" + cible.getAbsolutePath() + "\n\nVoulez-vous l'ouvrir maintenant ?",
                    "Export PDF", JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE);
            if (choix == JOptionPane.YES_OPTION && Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(cible);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur PDF : " + ex.getMessage(), "Export PDF", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void imprimer() {
        try {
            apercu.print();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur d'impression : " + ex.getMessage(), "Impression", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
