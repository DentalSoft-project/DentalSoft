package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Sauvegarde;
import ma.dentalsoft.repository.api.SauvegardeRepository;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class JdbcSauvegardeRepository implements SauvegardeRepository {

    @Override
    public void save(Sauvegarde s) {
        String sql = "INSERT INTO sauvegarde (nom_fichier, chemin_acces, taille_ko, date_creation, cree_par) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.getNomFichier());
            ps.setString(2, s.getCheminAcces());
            ps.setLong(3, s.getTailleKo());
            LocalDateTime date = s.getDateCreation() != null ? s.getDateCreation() : LocalDateTime.now();
            ps.setTimestamp(4, Timestamp.valueOf(date));
            JdbcSupport.setNullableLong(ps, 5, s.getCreePar());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) s.setId(keys.getLong(1));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Enregistrement de la sauvegarde impossible", e);
        }
    }

    @Override
    public List<Sauvegarde> findAll() {
        String sql = "SELECT id, nom_fichier, chemin_acces, taille_ko, date_creation, cree_par "
                + "FROM sauvegarde ORDER BY date_creation DESC, id DESC";
        List<Sauvegarde> list = new ArrayList<>();
        try (Connection c = JdbcConnectionFactory.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Sauvegarde s = new Sauvegarde();
                s.setId(rs.getLong("id"));
                s.setNomFichier(rs.getString("nom_fichier"));
                s.setCheminAcces(rs.getString("chemin_acces"));
                s.setTailleKo(rs.getLong("taille_ko"));
                s.setDateCreation(JdbcSupport.getDateTime(rs, "date_creation"));
                s.setCreePar(JdbcSupport.getNullableLong(rs, "cree_par"));
                list.add(s);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Lecture des sauvegardes impossible", e);
        }
        return list;
    }
}