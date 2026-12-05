package ma.dentalsoft.repository.jdbc;

import junit.framework.TestCase;
import ma.dentalsoft.domain.CertificatMedical;
import ma.dentalsoft.domain.Ordonnance;
import ma.dentalsoft.domain.OrdonnanceMedicament;
import ma.dentalsoft.domain.Prescription;
import ma.dentalsoft.domain.StatutDocumentMedical;

import javax.sql.rowset.CachedRowSet;
import javax.sql.rowset.RowSetMetaDataImpl;
import javax.sql.rowset.RowSetProvider;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.Types;
import java.time.LocalDate;

public class RowMappersDocumentMedicalTest extends TestCase {
    public void testMappeEnteteOrdonnanceEtSesAuditNullable() throws Exception {
        try (ResultSet row = ligne(
                new String[]{"id", "dossier_id", "consultation_id", "date_ordonnance", "statut",
                        "motif_annulation", "cree_par", "modifie_par"},
                new int[]{Types.BIGINT, Types.BIGINT, Types.BIGINT, Types.DATE, Types.VARCHAR,
                        Types.VARCHAR, Types.BIGINT, Types.BIGINT},
                12L, 3L, 8L, Date.valueOf("2026-12-01"), "ACTIF", null, 2L, null)) {
            Ordonnance ordonnance = RowMappers.toOrdonnance(row);

            assertEquals(Long.valueOf(12), ordonnance.id());
            assertEquals(Long.valueOf(3), ordonnance.dossierId());
            assertEquals(LocalDate.of(2026, 12, 1), ordonnance.dateOrdonnance());
            assertEquals(StatutDocumentMedical.ACTIF, ordonnance.statut());
            assertEquals(Long.valueOf(2), ordonnance.creePar());
            assertNull(ordonnance.modifiePar());
            assertTrue(ordonnance.prescriptions().isEmpty());
        }
    }

    public void testMappePrescriptionAvecInstantaneDuMedicament() throws Exception {
        try (ResultSet row = ligne(
                new String[]{"id", "medicament_id", "nom_medicament_snapshot", "forme_snapshot",
                        "dosage_snapshot", "posologie", "quantite", "duree_jours", "instructions"},
                new int[]{Types.BIGINT, Types.BIGINT, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR,
                        Types.VARCHAR, Types.INTEGER, Types.INTEGER, Types.VARCHAR},
                6L, 4L, "Paracétamol", "Comprimé", "500 mg", "1 le soir", 10, 5, "Après le repas")) {
            Prescription prescription = RowMappers.toPrescription(row);

            assertEquals(Long.valueOf(4), prescription.medicamentId());
            assertEquals("Paracétamol", prescription.nomMedicament());
            assertEquals("500 mg", prescription.dosage());
            assertEquals(10, prescription.quantite());
            assertEquals(5, prescription.dureeJours());
        }
    }

    public void testMappeCertificatEtMedicamentDuCatalogue() throws Exception {
        try (ResultSet row = ligne(
                new String[]{"id", "dossier_id", "consultation_id", "date_emission", "date_debut",
                        "date_fin", "duree_jours", "motif", "note_medecin", "statut",
                        "motif_annulation", "cree_par", "modifie_par"},
                new int[]{Types.BIGINT, Types.BIGINT, Types.BIGINT, Types.DATE, Types.DATE, Types.DATE,
                        Types.INTEGER, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR,
                        Types.BIGINT, Types.BIGINT},
                15L, 3L, 8L, Date.valueOf("2026-12-01"), Date.valueOf("2026-12-02"),
                Date.valueOf("2026-12-04"), 3, "Repos médical", null, "ACTIF", null, null, null)) {
            CertificatMedical certificat = RowMappers.toCertificatMedical(row);
            assertEquals(3, certificat.dureeJours());
            assertEquals(LocalDate.of(2026, 12, 4), certificat.dateFin());
            assertNull(certificat.creePar());
            assertEquals(StatutDocumentMedical.ACTIF, certificat.statut());
        }

        try (ResultSet row = ligne(
                new String[]{"id", "nom", "forme", "dosage", "description", "actif"},
                new int[]{Types.BIGINT, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR,
                        Types.VARCHAR, Types.BOOLEAN},
                4L, "Paracétamol", "Comprimé", "500 mg", "", true)) {
            OrdonnanceMedicament medicament = RowMappers.toOrdonnanceMedicament(row);
            assertEquals(Long.valueOf(4), medicament.id());
            assertTrue(medicament.actif());
        }
    }

    private ResultSet ligne(String[] noms, int[] types, Object... valeurs) throws Exception {
        CachedRowSet row = RowSetProvider.newFactory().createCachedRowSet();
        RowSetMetaDataImpl metadata = new RowSetMetaDataImpl();
        metadata.setColumnCount(noms.length);
        for (int index = 0; index < noms.length; index++) {
            metadata.setColumnName(index + 1, noms[index]);
            metadata.setColumnType(index + 1, types[index]);
        }
        row.setMetaData(metadata);
        row.moveToInsertRow();
        for (int index = 0; index < valeurs.length; index++) {
            row.updateObject(index + 1, valeurs[index]);
        }
        row.insertRow();
        row.moveToCurrentRow();
        row.beforeFirst();
        assertTrue(row.next());
        return row;
    }
}
