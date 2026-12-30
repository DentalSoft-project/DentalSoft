package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.config.JdbcConnectionFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Repository JDBC pour les paramètres du cabinet et paramètres système (DoD §9). */
public class JdbcParametresRepository {

    public record ParametresCabinetDTO(
            String nomCabinet,
            String adresse,
            String telephone,
            String email,
            String horaires,
            String dureeRdvMin,
            String devise,
            String rappelHeures,
            boolean backupAuto
    ) {}

    public ParametresCabinetDTO charger() throws SQLException {
        String nom = "";
        String adresse = "";
        String tel = "";
        String email = "";
        Map<String, String> params = new LinkedHashMap<>();

        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT nom, adresse, telephone1, email FROM cabinet_medical ORDER BY id ASC LIMIT 1");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    nom = nonNull(rs.getString("nom"));
                    adresse = nonNull(rs.getString("adresse"));
                    tel = nonNull(rs.getString("telephone1"));
                    email = nonNull(rs.getString("email"));
                }
            }
            try (PreparedStatement ps = cn.prepareStatement("SELECT cle, valeur FROM parametres_systeme");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    params.put(rs.getString(1), rs.getString(2));
                }
            }
        }
        return new ParametresCabinetDTO(
                nom, adresse, tel, email,
                params.getOrDefault("cabinet.horaires", "Lun - Sam : 09:00 - 18:00"),
                params.getOrDefault("rdv.duree_defaut_min", "30"),
                params.getOrDefault("facturation.devise", "MAD"),
                params.getOrDefault("notifications.rappel_rdv_heures", "24"),
                Boolean.parseBoolean(params.getOrDefault("sauvegarde.auto_active", "true"))
        );
    }

    public void enregistrer(ParametresCabinetDTO dto) throws SQLException {
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            if (dto.nomCabinet() != null && !dto.nomCabinet().isBlank()) {
                try (PreparedStatement ps = cn.prepareStatement("""
                        UPDATE cabinet_medical
                        SET nom = ?, adresse = ?, telephone1 = ?, email = ?, date_derniere_modification = NOW()
                        ORDER BY id ASC LIMIT 1
                        """)) {
                    ps.setString(1, dto.nomCabinet());
                    ps.setString(2, dto.adresse());
                    ps.setString(3, dto.telephone());
                    ps.setString(4, dto.email());
                    ps.executeUpdate();
                }
            }
            upsertParam(cn, "cabinet.horaires", dto.horaires());
            upsertParam(cn, "rdv.duree_defaut_min", dto.dureeRdvMin());
            upsertParam(cn, "facturation.devise", dto.devise());
            upsertParam(cn, "notifications.rappel_rdv_heures", dto.rappelHeures());
            upsertParam(cn, "sauvegarde.auto_active", String.valueOf(dto.backupAuto()));
        }
    }

    private void upsertParam(Connection cn, String cle, String valeur) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("""
                INSERT INTO parametres_systeme (cle, valeur) VALUES (?, ?)
                ON DUPLICATE KEY UPDATE valeur = VALUES(valeur)
                """)) {
            ps.setString(1, cle);
            ps.setString(2, valeur);
            ps.executeUpdate();
        }
    }

    private static String nonNull(String s) {
        return s == null ? "" : s;
    }
}
