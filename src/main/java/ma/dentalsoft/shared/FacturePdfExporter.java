package ma.dentalsoft.shared;

import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.LigneFactureDTO;
import ma.dentalsoft.dto.PaiementDTO;
import ma.dentalsoft.shared.formatting.DisplayFormats;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

import java.awt.Color;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/**
 * Génération PDF d'une facture DentalSoft (cabinet YOU SMILE) avec lignes d'actes figées et récapitulatif des paiements.
 */
public final class FacturePdfExporter {

    private static final DateTimeFormatter FORMAT_DATE_HEURE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");

    private FacturePdfExporter() {
    }

    public static Path exporter(
            FactureDTO facture,
            List<LigneFactureDTO> lignes,
            List<PaiementDTO> paiements,
            Path destination) throws IOException {
        Objects.requireNonNull(facture, "facture");
        Objects.requireNonNull(destination, "destination");
        List<LigneFactureDTO> listeLignes = lignes == null ? List.of() : lignes;
        List<PaiementDTO> listePaiements = paiements == null ? List.of() : paiements;

        if (destination.getParent() != null) {
            Files.createDirectories(destination.getParent());
        }

        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            float margin = 48f;
            float width = page.getMediaBox().getWidth() - 2 * margin;
            float y = page.getMediaBox().getHeight() - margin;

            try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                // Bandeau d'en-tête cabinet
                cs.setNonStrokingColor(new Color(0x1E, 0x4E, 0x79));
                cs.addRect(margin, y - 62f, width, 62f);
                cs.fill();

                cs.setNonStrokingColor(Color.WHITE);
                ecrire(cs, PDType1Font.HELVETICA_BOLD, 18f, margin + 16f, y - 26f,
                        "CABINET DENTAIRE YOU SMILE");
                ecrire(cs, PDType1Font.HELVETICA, 10f, margin + 16f, y - 44f,
                        "DentalSoft - Facture medicale et suivi de reglement");
                ecrire(cs, PDType1Font.HELVETICA_BOLD, 13f, margin + width - 175f, y - 28f,
                        "FACTURE " + nettoyer(facture.numero()));

                y -= 86f;
                cs.setNonStrokingColor(new Color(0x1F, 0x2D, 0x3D));

                String dateStr = facture.dateFacture() == null
                        ? "-"
                        : facture.dateFacture().format(FORMAT_DATE_HEURE);
                ecrire(cs, PDType1Font.HELVETICA_BOLD, 11f, margin, y,
                        "Informations de facturation");
                y -= 16f;
                ecrire(cs, PDType1Font.HELVETICA, 10f, margin, y,
                        "Numero : " + nettoyer(facture.numero())
                                + "    |    Consultation : #" + facture.consultationId()
                                + "    |    Date : " + dateStr);
                y -= 14f;
                ecrire(cs, PDType1Font.HELVETICA, 10f, margin, y,
                        "Statut facture : " + nettoyer(facture.statut())
                                + "    |    Reglement : " + nettoyer(facture.statutReglement()));
                if (facture.motifAnnulation() != null && !facture.motifAnnulation().isBlank()) {
                    y -= 14f;
                    ecrire(cs, PDType1Font.HELVETICA_OBLIQUE, 10f, margin, y,
                            "Motif d'annulation : " + nettoyer(facture.motifAnnulation()));
                }

                // En-tête tableau des actes
                y -= 26f;
                cs.setNonStrokingColor(new Color(0xEA, 0xF1, 0xF8));
                cs.addRect(margin, y - 18f, width, 22f);
                cs.fill();

                cs.setNonStrokingColor(new Color(0x1E, 0x4E, 0x79));
                ecrire(cs, PDType1Font.HELVETICA_BOLD, 10f, margin + 8f, y - 11f, "#");
                ecrire(cs, PDType1Font.HELVETICA_BOLD, 10f, margin + 35f, y - 11f, "Acte / Intervention");
                ecrire(cs, PDType1Font.HELVETICA_BOLD, 10f, margin + 290f, y - 11f, "Qte");
                ecrire(cs, PDType1Font.HELVETICA_BOLD, 10f, margin + 340f, y - 11f, "Prix unitaire");
                ecrire(cs, PDType1Font.HELVETICA_BOLD, 10f, margin + 430f, y - 11f, "Sous-total");

                y -= 34f;
                cs.setNonStrokingColor(new Color(0x1F, 0x2D, 0x3D));
                if (listeLignes.isEmpty()) {
                    ecrire(cs, PDType1Font.HELVETICA_OBLIQUE, 10f, margin + 8f, y,
                            "Aucune ligne d'intervention enregistree.");
                    y -= 18f;
                } else {
                    for (LigneFactureDTO ligne : listeLignes) {
                        if (y < 160f) {
                            break;
                        }
                        String libelle = tronquer(nettoyer(ligne.libelleActeSnapshot()), 44);
                        ecrire(cs, PDType1Font.HELVETICA, 10f, margin + 8f, y,
                                String.valueOf(ligne.position()));
                        ecrire(cs, PDType1Font.HELVETICA, 10f, margin + 35f, y, libelle);
                        ecrire(cs, PDType1Font.HELVETICA, 10f, margin + 292f, y,
                                String.valueOf(ligne.quantite()));
                        ecrire(cs, PDType1Font.HELVETICA, 10f, margin + 340f, y,
                                formaterMontant(ligne.prixUnitaire()));
                        ecrire(cs, PDType1Font.HELVETICA_BOLD, 10f, margin + 430f, y,
                                formaterMontant(ligne.sousTotal()));

                        cs.setStrokingColor(new Color(0xDC, 0xE3, 0xEB));
                        cs.moveTo(margin, y - 6f);
                        cs.lineTo(margin + width, y - 6f);
                        cs.stroke();
                        y -= 20f;
                    }
                }

                // Bloc totaux
                y -= 10f;
                float boxX = margin + width - 220f;
                cs.setNonStrokingColor(new Color(0xF5, 0xF8, 0xFB));
                cs.addRect(boxX, y - 58f, 220f, 66f);
                cs.fill();

                cs.setNonStrokingColor(new Color(0x1F, 0x2D, 0x3D));
                ecrire(cs, PDType1Font.HELVETICA_BOLD, 10f, boxX + 10f, y - 10f,
                        "Total facture : " + formaterMontant(facture.total()));
                ecrire(cs, PDType1Font.HELVETICA, 10f, boxX + 10f, y - 28f,
                        "Total paye    : " + formaterMontant(facture.totalPaye()));
                cs.setNonStrokingColor(new Color(0x1E, 0x4E, 0x79));
                ecrire(cs, PDType1Font.HELVETICA_BOLD, 11f, boxX + 10f, y - 46f,
                        "Reste a payer : " + formaterMontant(facture.reste()));

                y -= 82f;
                cs.setNonStrokingColor(new Color(0x1F, 0x2D, 0x3D));
                if (!listePaiements.isEmpty() && y > 110f) {
                    ecrire(cs, PDType1Font.HELVETICA_BOLD, 10f, margin, y, "Historique des paiements");
                    y -= 16f;
                    for (PaiementDTO p : listePaiements) {
                        if (y < 80f) {
                            break;
                        }
                        String dp = p.datePaiement() == null ? "-" : p.datePaiement().format(FORMAT_DATE_HEURE);
                        ecrire(cs, PDType1Font.HELVETICA, 9.5f, margin + 8f, y,
                                "- " + dp + " | Mode : " + nettoyer(p.mode())
                                        + " | Ref : " + nettoyer(p.reference())
                                        + " | Montant : " + formaterMontant(p.montant()));
                        y -= 14f;
                    }
                }

                // Pied de page
                cs.setNonStrokingColor(new Color(0x7A, 0x8B, 0x9A));
                ecrire(cs, PDType1Font.HELVETICA_OBLIQUE, 8.5f, margin, 36f,
                        "Document genere par DentalSoft - Cabinet Dentaire YOU SMILE.");
            }

            document.save(destination.toFile());
        }
        return destination;
    }

    private static void ecrire(
            PDPageContentStream cs, PDType1Font police, float taille, float x, float y, String texte)
            throws IOException {
        cs.beginText();
        cs.setFont(police, taille);
        cs.newLineAtOffset(x, y);
        cs.showText(nettoyer(texte));
        cs.endText();
    }

    private static String formaterMontant(BigDecimal montant) {
        return nettoyer(DisplayFormats.formatAmount(montant == null ? BigDecimal.ZERO : montant));
    }

    private static String tronquer(String texte, int max) {
        if (texte.length() <= max) {
            return texte;
        }
        return texte.substring(0, max - 3) + "...";
    }

    /** Convertit les caractères hors WinAnsi/ISO-8859-1 (ex: espace insécable de formatAmount) pour Helvetica Type1. */
    private static String nettoyer(String texte) {
        if (texte == null) {
            return "";
        }
        String normalise = texte
                .replace('\u00A0', ' ')
                .replace('\u202F', ' ')
                .replace('\u2014', '-')
                .replace('\u2013', '-')
                .replace('\u2019', '\'');
        StringBuilder sb = new StringBuilder(normalise.length());
        for (int i = 0; i < normalise.length(); i++) {
            char c = normalise.charAt(i);
            if (c >= 32 && c <= 255) {
                sb.append(c);
            } else {
                sb.append(' ');
            }
        }
        return sb.toString();
    }
}
