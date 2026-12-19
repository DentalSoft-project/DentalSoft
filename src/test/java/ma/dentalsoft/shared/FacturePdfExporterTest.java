package ma.dentalsoft.shared;

import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.LigneFactureDTO;
import ma.dentalsoft.dto.PaiementDTO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FacturePdfExporterTest {

    @Test
    void genereUnFichierPdfValideContenantLeNumeroLesLignesEtLesMontants(@TempDir Path tempDir) throws Exception {
        FactureDTO facture = new FactureDTO(
                12L, 5L, 3L, "FAC-2026-TEST1",
                LocalDateTime.of(2026, 12, 19, 10, 30),
                new BigDecimal("850.00"),
                "VALIDEE",
                null,
                new BigDecimal("400.00"),
                new BigDecimal("450.00"),
                "PARTIELLEMENT_PAYEE"
        );
        List<LigneFactureDTO> lignes = List.of(
                new LigneFactureDTO(1L, 12L, 1, "Detartrage complet", 1, new BigDecimal("450.00")),
                new LigneFactureDTO(2L, 12L, 2, "Soin composite", 1, new BigDecimal("400.00"))
        );
        List<PaiementDTO> paiements = List.of(
                new PaiementDTO(7L, 12L, 2L, "PAY-001",
                        LocalDateTime.of(2026, 12, 19, 11, 0), new BigDecimal("400.00"), "ESPECES")
        );

        Path cible = tempDir.resolve("facture-test.pdf");
        FacturePdfExporter.exporter(facture, lignes, paiements, cible);

        assertTrue(Files.exists(cible));
        assertTrue(Files.size(cible) > 500);

        try (PDDocument doc = PDDocument.load(cible.toFile())) {
            assertEquals(1, doc.getNumberOfPages());
            String texte = new PDFTextStripper().getText(doc);
            assertTrue(texte.contains("FAC-2026-TEST1"));
            assertTrue(texte.contains("Detartrage complet"));
            assertTrue(texte.contains("PAY-001"));
        }
    }
}
