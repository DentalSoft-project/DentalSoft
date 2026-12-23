package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Repository JDBC pour la vue Gestion des médecins (DoD §9 : aucun SQL dans l'UI). */
public class JdbcMedecinStatsRepository {

    public List<Object[]> listerMedecinsAvecActivite(String filtre) {
        String q = filtre == null ? "" : filtre.trim().toLowerCase();
        List<Object[]> rows = new ArrayList<>();
        String sql = """
                SELECT u.id_utilisateur, CONCAT('Dr. ', u.prenom, ' ', u.nom) AS nom_complet,
                       u.login, COALESCE(u.specialite, 'Chirurgie dentaire') AS spec,
                       COALESCE(u.telephone, '—') AS tel, COALESCE(u.email, '—') AS email,
                       u.actif,
                       (SELECT COUNT(*) FROM rdv r WHERE r.medecin_id = u.id_utilisateur AND r.statut NOT IN ('ANNULE','ANNULEE')) AS nb_rdv,
                       (SELECT COUNT(*) FROM consultation_module c WHERE c.medecin_id = u.id_utilisateur AND c.statut <> 'ANNULEE') AS nb_cons
                FROM utilisateurs u
                JOIN roles ro ON ro.id_role = u.id_role
                WHERE ro.code = 'MEDECIN'
                ORDER BY u.nom, u.prenom
                """;
        try (Connection cn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String nom = rs.getString("nom_complet");
                String spec = rs.getString("spec");
                if (!q.isEmpty()
                        && !nom.toLowerCase().contains(q)
                        && !spec.toLowerCase().contains(q)) {
                    continue;
                }
                rows.add(new Object[]{
                        rs.getLong("id_utilisateur"),
                        nom,
                        rs.getString("login"),
                        spec,
                        rs.getString("tel"),
                        rs.getString("email"),
                        rs.getInt("nb_rdv"),
                        rs.getInt("nb_cons"),
                        rs.getBoolean("actif") ? "Actif" : "Inactif"
                });
            }
        } catch (SQLException ignored) {
            // Ignore
        }
        return rows;
    }
}
