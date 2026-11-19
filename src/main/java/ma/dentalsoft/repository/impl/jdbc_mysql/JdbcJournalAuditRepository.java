package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.JournalAudit;
import ma.dentalsoft.repository.api.JournalAuditRepository;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class JdbcJournalAuditRepository implements JournalAuditRepository {

    @Override
    public void save(JournalAudit log) {
        String sql = "INSERT INTO journal_audit (utilisateur_id, action, ressource, detail, date_action) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            JdbcSupport.setNullableLong(ps, 1, log.getUtilisateurId());
            ps.setString(2, log.getAction());
            ps.setString(3, log.getRessource());
            ps.setString(4, log.getDetail());
            LocalDateTime date = log.getDateAction() != null ? log.getDateAction() : LocalDateTime.now();
            ps.setTimestamp(5, Timestamp.valueOf(date));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) log.setId(keys.getLong(1));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Écriture du journal d'audit impossible", e);
        }
    }

    @Override
    public List<JournalAudit> findAll() {
        String sql = "SELECT id, utilisateur_id, action, ressource, detail, date_action "
                + "FROM journal_audit ORDER BY date_action DESC, id DESC LIMIT 1000";
        List<JournalAudit> list = new ArrayList<>();
        try (Connection c = JdbcConnectionFactory.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                JournalAudit j = new JournalAudit();
                j.setId(rs.getLong("id"));
                j.setUtilisateurId(JdbcSupport.getNullableLong(rs, "utilisateur_id"));
                j.setAction(rs.getString("action"));
                j.setRessource(rs.getString("ressource"));
                j.setDetail(rs.getString("detail"));
                j.setDateAction(JdbcSupport.getDateTime(rs, "date_action"));
                list.add(j);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Lecture du journal d'audit impossible", e);
        }
        return list;
    }
}