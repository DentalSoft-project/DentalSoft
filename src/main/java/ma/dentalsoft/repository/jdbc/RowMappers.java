package ma.dentalsoft.repository.jdbc;

import ma.dentalsoft.domain.Consultation;
import ma.dentalsoft.domain.CertificatMedical;
import ma.dentalsoft.domain.Intervention;
import ma.dentalsoft.domain.Ordonnance;
import ma.dentalsoft.domain.OrdonnanceMedicament;
import ma.dentalsoft.domain.Prescription;
import ma.dentalsoft.domain.StatutDocumentMedical;
import ma.dentalsoft.dto.DossierMedicalDTO;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * Transforme les lignes JDBC en objets du module métier.
 */
public final class RowMappers {

    private RowMappers() {
    }

    public static DossierMedicalDTO toDossierMedical(ResultSet resultSet) throws SQLException {
        return new DossierMedicalDTO(
                resultSet.getLong("id_dossier"),
                resultSet.getLong("id_patient"),
                resultSet.getString("observations_cliniques")
        );
    }

    public static Consultation toConsultation(ResultSet resultSet) throws SQLException {
        var consultation = new Consultation(
                resultSet.getLong("id_dossier"),
                resultSet.getLong("id_medecin"),
                getNullableLong(resultSet, "id_rdv")
        );
        consultation.setId(resultSet.getLong("id_consultation"));
        var dateConsultation = resultSet.getTimestamp("date_consultation");
        consultation.setDateConsultation(
                dateConsultation == null ? null : dateConsultation.toLocalDateTime()
        );
        consultation.setObservation(resultSet.getString("observation"));
        consultation.setStatut(resultSet.getString("statut"));
        return consultation;
    }

    public static Intervention toIntervention(ResultSet resultSet) throws SQLException {
        var intervention = new Intervention(
                resultSet.getLong("id_consultation"),
                resultSet.getLong("id_acte"),
                resultSet.getString("libelle_acte_snapshot"),
                resultSet.getString("dent"),
                resultSet.getInt("quantite"),
                resultSet.getBigDecimal("prix_unitaire")
        );
        intervention.setId(resultSet.getLong("id_intervention"));
        return intervention;
    }

    public static Ordonnance toOrdonnance(ResultSet resultSet) throws SQLException {
        return new Ordonnance(
                resultSet.getLong("id"),
                resultSet.getLong("dossier_id"),
                resultSet.getLong("consultation_id"),
                resultSet.getDate("date_ordonnance").toLocalDate(),
                StatutDocumentMedical.valueOf(resultSet.getString("statut")),
                resultSet.getString("motif_annulation"),
                getNullableLong(resultSet, "cree_par"),
                getNullableLong(resultSet, "modifie_par"),
                List.of()
        );
    }

    public static Prescription toPrescription(ResultSet resultSet) throws SQLException {
        return new Prescription(
                resultSet.getLong("id"),
                resultSet.getLong("medicament_id"),
                resultSet.getString("nom_medicament_snapshot"),
                resultSet.getString("forme_snapshot"),
                resultSet.getString("dosage_snapshot"),
                resultSet.getString("posologie"),
                resultSet.getInt("quantite"),
                resultSet.getInt("duree_jours"),
                resultSet.getString("instructions")
        );
    }

    public static OrdonnanceMedicament toOrdonnanceMedicament(ResultSet resultSet) throws SQLException {
        return new OrdonnanceMedicament(
                resultSet.getLong("id"),
                resultSet.getString("nom"),
                resultSet.getString("forme"),
                resultSet.getString("dosage"),
                resultSet.getString("description"),
                resultSet.getBoolean("actif")
        );
    }

    public static CertificatMedical toCertificatMedical(ResultSet resultSet) throws SQLException {
        return new CertificatMedical(
                resultSet.getLong("id"),
                resultSet.getLong("dossier_id"),
                resultSet.getLong("consultation_id"),
                resultSet.getDate("date_emission").toLocalDate(),
                resultSet.getDate("date_debut").toLocalDate(),
                resultSet.getDate("date_fin").toLocalDate(),
                resultSet.getInt("duree_jours"),
                resultSet.getString("motif"),
                resultSet.getString("note_medecin"),
                StatutDocumentMedical.valueOf(resultSet.getString("statut")),
                resultSet.getString("motif_annulation"),
                getNullableLong(resultSet, "cree_par"),
                getNullableLong(resultSet, "modifie_par")
        );
    }

    private static Long getNullableLong(ResultSet resultSet, String columnName) throws SQLException {
        var value = resultSet.getLong(columnName);
        return resultSet.wasNull() ? null : value;
    }
}
