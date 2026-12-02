package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.CertificatMedical;
import ma.dentalsoft.domain.StatutDocumentMedical;
import ma.dentalsoft.repository.api.CertificatMedicalRepository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcCertificatMedicalRepository implements CertificatMedicalRepository {
    @Override
    public CertificatMedical inserer(Connection connection, CertificatMedical certificat) throws SQLException {
        long id;
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO certificat_medical_module
                    (dossier_id, consultation_id, date_emission, date_debut, date_fin, duree_jours,
                     motif, note_medecin, statut, cree_par)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, certificat.dossierId());
            statement.setLong(2, certificat.consultationId());
            statement.setDate(3, Date.valueOf(certificat.dateEmission()));
            statement.setDate(4, Date.valueOf(certificat.dateDebut()));
            statement.setDate(5, Date.valueOf(certificat.dateFin()));
            statement.setInt(6, certificat.dureeJours());
            statement.setString(7, certificat.motif());
            statement.setString(8, certificat.noteMedecin());
            statement.setString(9, certificat.statut().name());
            setNullableLong(statement, 10, certificat.creePar());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("La base n'a pas retourné l'identifiant du certificat.");
                }
                id = keys.getLong(1);
            }
        }
        return trouverParId(connection, id)
                .orElseThrow(() -> new SQLException("Certificat introuvable après création."));
    }

    @Override
    public Optional<CertificatMedical> trouverParId(Connection connection, long certificatId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, dossier_id, consultation_id, date_emission, date_debut, date_fin, duree_jours,
                       motif, note_medecin, statut, motif_annulation, cree_par, modifie_par
                FROM certificat_medical_module WHERE id = ?
                """)) {
            statement.setLong(1, certificatId);
            try (ResultSet results = statement.executeQuery()) {
                return results.next() ? Optional.of(mapper(results)) : Optional.empty();
            }
        }
    }

    @Override
    public List<CertificatMedical> listerParDossier(Connection connection, long dossierId)
            throws SQLException {
        return lister(connection, "dossier_id", dossierId);
    }

    @Override
    public List<CertificatMedical> listerParConsultation(Connection connection, long consultationId)
            throws SQLException {
        return lister(connection, "consultation_id", consultationId);
    }

    private List<CertificatMedical> lister(Connection connection, String colonne, long valeur)
            throws SQLException {
        List<CertificatMedical> certificats = new ArrayList<>();
        String sql = """
                SELECT id, dossier_id, consultation_id, date_emission, date_debut, date_fin, duree_jours,
                       motif, note_medecin, statut, motif_annulation, cree_par, modifie_par
                FROM certificat_medical_module
                WHERE %s = ?
                ORDER BY date_emission DESC, id DESC
                """.formatted(colonne);
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, valeur);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    certificats.add(mapper(results));
                }
            }
        }
        return List.copyOf(certificats);
    }

    @Override
    public CertificatMedical modifier(Connection connection, CertificatMedical certificat)
            throws SQLException {
        verifierModifiable(connection, certificat.id());
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE certificat_medical_module
                SET date_debut = ?, date_fin = ?, duree_jours = ?, motif = ?, note_medecin = ?,
                    modifie_par = ?, date_derniere_modification = CURRENT_TIMESTAMP
                WHERE id = ? AND statut = 'ACTIF'
                """)) {
            statement.setDate(1, Date.valueOf(certificat.dateDebut()));
            statement.setDate(2, Date.valueOf(certificat.dateFin()));
            statement.setInt(3, certificat.dureeJours());
            statement.setString(4, certificat.motif());
            statement.setString(5, certificat.noteMedecin());
            setNullableLong(statement, 6, certificat.modifiePar());
            statement.setLong(7, certificat.id());
            statement.executeUpdate();
        }
        return trouverParId(connection, certificat.id())
                .orElseThrow(() -> new SQLException("Certificat introuvable : " + certificat.id()));
    }

    @Override
    public CertificatMedical annuler(Connection connection, long certificatId, String motif, Long modifiePar)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                UPDATE certificat_medical_module
                SET statut = 'ANNULE', motif_annulation = ?, modifie_par = ?,
                    date_derniere_modification = CURRENT_TIMESTAMP
                WHERE id = ? AND statut = 'ACTIF'
                """)) {
            statement.setString(1, motif);
            setNullableLong(statement, 2, modifiePar);
            statement.setLong(3, certificatId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Certificat introuvable ou déjà annulé : " + certificatId);
            }
        }
        return trouverParId(connection, certificatId)
                .orElseThrow(() -> new SQLException("Certificat introuvable : " + certificatId));
    }

    private CertificatMedical mapper(ResultSet results) throws SQLException {
        long creePar = results.getLong("cree_par");
        Long auteurCreation = results.wasNull() ? null : creePar;
        long modifiePar = results.getLong("modifie_par");
        Long auteurModification = results.wasNull() ? null : modifiePar;
        return new CertificatMedical(
                results.getLong("id"),
                results.getLong("dossier_id"),
                results.getLong("consultation_id"),
                results.getDate("date_emission").toLocalDate(),
                results.getDate("date_debut").toLocalDate(),
                results.getDate("date_fin").toLocalDate(),
                results.getInt("duree_jours"),
                results.getString("motif"),
                results.getString("note_medecin"),
                StatutDocumentMedical.valueOf(results.getString("statut")),
                results.getString("motif_annulation"),
                auteurCreation,
                auteurModification
        );
    }

    private void verifierModifiable(Connection connection, long certificatId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT statut FROM certificat_medical_module WHERE id = ? FOR UPDATE")) {
            statement.setLong(1, certificatId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next() || !"ACTIF".equals(results.getString(1))) {
                    throw new SQLException("Certificat introuvable ou déjà annulé : " + certificatId);
                }
            }
        }
    }

    private void setNullableLong(PreparedStatement statement, int index, Long value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.BIGINT);
        } else {
            statement.setLong(index, value);
        }
    }
}
