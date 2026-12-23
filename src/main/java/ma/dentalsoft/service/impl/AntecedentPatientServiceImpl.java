package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Antecedent;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.service.api.AntecedentPatientService;
import ma.dentalsoft.session.SessionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/** Implémentation JDBC M3 de l'association patient ↔ antécédents médicaux. */
public class AntecedentPatientServiceImpl implements AntecedentPatientService {

    @Override
    public List<Antecedent> listerParPatient(long patientId) throws SQLException {
        SessionManager.getInstance().exiger(Permission.DOSSIER_CLINIQUE_CONSULTER);
        String sql = """
                SELECT a.id, a.nom, a.categorie, a.niveau_risque
                FROM affectation_antecedent aa
                JOIN antecedent a ON a.id = aa.antecedent_id
                WHERE aa.patient_id = ?
                ORDER BY a.nom
                """;
        List<Antecedent> list = new ArrayList<>();
        try (Connection cn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Antecedent ant = new Antecedent();
                    ant.setId(rs.getLong("id"));
                    ant.setNom(rs.getString("nom"));
                    ant.setCategorie(rs.getString("categorie"));
                    ant.setNiveauRisque(rs.getString("niveau_risque"));
                    list.add(ant);
                }
            }
        }
        return list;
    }

    @Override
    public void affecter(long patientId, long antecedentId, Long utilisateurId) throws SQLException {
        SessionManager.getInstance().exiger(Permission.DOSSIER_CLINIQUE_MODIFIER);
        String sql = """
                INSERT IGNORE INTO affectation_antecedent (patient_id, antecedent_id, cree_par)
                VALUES (?, ?, ?)
                """;
        try (Connection cn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            ps.setLong(2, antecedentId);
            if (utilisateurId == null) {
                ps.setNull(3, Types.BIGINT);
            } else {
                ps.setLong(3, utilisateurId);
            }
            ps.executeUpdate();
        }
    }

    @Override
    public void dissocier(long patientId, long antecedentId) throws SQLException {
        SessionManager.getInstance().exiger(Permission.DOSSIER_CLINIQUE_MODIFIER);
        String sql = "DELETE FROM affectation_antecedent WHERE patient_id = ? AND antecedent_id = ?";
        try (Connection cn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, patientId);
            ps.setLong(2, antecedentId);
            ps.executeUpdate();
        }
    }
}
