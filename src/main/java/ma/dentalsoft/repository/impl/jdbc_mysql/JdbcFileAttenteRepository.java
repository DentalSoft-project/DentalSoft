package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.dto.FileAttenteItemDTO;
import ma.dentalsoft.repository.api.FileAttenteRepository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implémentation JDBC/MySQL de la salle d'attente du jour. */
public class JdbcFileAttenteRepository implements FileAttenteRepository {

    private static final String BASE_SELECT = """
            SELECT r.id, r.dossier_id, r.medecin_id,
                   CONCAT(p.prenom, ' ', p.nom) AS patient_nom,
                   CONCAT('Dr. ', m.prenom, ' ', m.nom) AS medecin_nom,
                   r.debut, r.fin, r.motif,
                   CASE
                       WHEN r.statut = 'ATTENTE_PAIEMENT' AND EXISTS (
                           SELECT 1
                           FROM consultation c
                           JOIN facture f ON f.consultation_id = c.id
                           WHERE c.rdv_id = r.id
                             AND f.statut = 'VALIDEE'
                             AND f.total <= COALESCE(
                                 (SELECT SUM(pay.montant) FROM paiement pay WHERE pay.facture_id = f.id), 0)
                       ) THEN 'CLOTURE'
                       WHEN r.statut IN ('EN_CONSULTATION', 'APPELE', 'EN_ATTENTE')
                            AND (
                                EXISTS (
                                    SELECT 1 FROM consultation_module cm
                                    WHERE cm.rdv_id = r.id
                                      AND UPPER(cm.statut) IN ('TERMINEE', 'TERMINE', 'VALIDEE', 'CLOTURE', 'CLOTUREE', 'ANNULEE')
                                )
                                OR EXISTS (
                                    SELECT 1 FROM consultation c2
                                    WHERE c2.rdv_id = r.id
                                      AND UPPER(c2.statut) IN ('TERMINEE', 'TERMINE', 'VALIDEE', 'CLOTURE', 'CLOTUREE', 'ANNULEE')
                                )
                            )
                            AND NOT EXISTS (
                                SELECT 1 FROM consultation_module cm2
                                WHERE cm2.rdv_id = r.id
                                  AND UPPER(cm2.statut) IN ('EN_COURS', 'SUSPENDUE')
                            ) THEN
                           CASE
                               WHEN EXISTS (
                                   SELECT 1
                                   FROM consultation c
                                   JOIN facture f ON f.consultation_id = c.id
                                   WHERE c.rdv_id = r.id
                                     AND f.statut = 'VALIDEE'
                                     AND f.total > COALESCE(
                                         (SELECT SUM(pay.montant) FROM paiement pay WHERE pay.facture_id = f.id), 0)
                               ) THEN 'ATTENTE_PAIEMENT'
                               ELSE 'CLOTURE'
                           END
                       ELSE r.statut
                   END AS statut,
                   r.salle, r.arrivee_at
            FROM rdv r
            JOIN dossier_medical d ON d.id = r.dossier_id
            JOIN patient p ON p.id = d.patient_id
            JOIN utilisateurs m ON m.id_utilisateur = r.medecin_id
            """;

    @Override
    public List<FileAttenteItemDTO> listerRdvDuJour(Connection cn, LocalDate jour, Long cabinetId, Long medecinId)
            throws SQLException {
        StringBuilder inner = new StringBuilder(BASE_SELECT)
                .append("""
                         WHERE (
                             (r.debut >= ? AND r.debut < ?)
                             OR (
                                 r.statut IN ('EN_ATTENTE', 'APPELE', 'EN_CONSULTATION')
                                 AND NOT EXISTS (
                                     SELECT 1 FROM consultation_module cm
                                     WHERE cm.rdv_id = r.id
                                       AND UPPER(cm.statut) IN ('TERMINEE', 'TERMINE', 'VALIDEE', 'CLOTURE', 'CLOTUREE', 'ANNULEE')
                                 )
                                 AND NOT EXISTS (
                                     SELECT 1 FROM consultation c3
                                     WHERE c3.rdv_id = r.id
                                       AND UPPER(c3.statut) IN ('TERMINEE', 'TERMINE', 'VALIDEE', 'CLOTURE', 'CLOTUREE', 'ANNULEE')
                                 )
                             )
                         )
                         AND r.statut <> 'ANNULE'
                        """);
        if (cabinetId != null) {
            inner.append(" AND (p.cabinet_id = ? OR p.cabinet_id IS NULL) ");
        }
        if (medecinId != null) {
            inner.append(" AND r.medecin_id = ? ");
        }
        String sql = "SELECT * FROM (" + inner + ") q " + """
                ORDER BY CASE q.statut
                    WHEN 'APPELE' THEN 1
                    WHEN 'EN_ATTENTE' THEN 2
                    WHEN 'EN_CONSULTATION' THEN 3
                    WHEN 'PLANIFIE' THEN 4
                    WHEN 'CONFIRME' THEN 4
                    WHEN 'ATTENTE_PAIEMENT' THEN 5
                    WHEN 'CLOTURE' THEN 6
                    WHEN 'TERMINE' THEN 6
                    ELSE 7
                END, COALESCE(q.arrivee_at, q.debut) ASC
                """;

        List<FileAttenteItemDTO> items = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            int idx = 1;
            ps.setTimestamp(idx++, Timestamp.valueOf(jour.atStartOfDay()));
            ps.setTimestamp(idx++, Timestamp.valueOf(jour.plusDays(1).atStartOfDay()));
            if (cabinetId != null) ps.setLong(idx++, cabinetId);
            if (medecinId != null) ps.setLong(idx, medecinId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapper(rs));
                }
            }
        }
        return items;
    }

    @Override
    public Optional<FileAttenteItemDTO> trouverParRdvId(Connection cn, Long rdvId) throws SQLException {
        if (rdvId == null) return Optional.empty();
        try (PreparedStatement ps = cn.prepareStatement(BASE_SELECT + " WHERE r.id = ?")) {
            ps.setLong(1, rdvId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapper(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public void confirmerArrivee(Connection cn, Long rdvId, String salle, LocalDateTime arriveeAt, Long modifiePar)
            throws SQLException {
        String sql = """
                UPDATE rdv
                SET statut = 'EN_ATTENTE',
                    salle = COALESCE(?, salle, 'Salle 1'),
                    arrivee_at = ?,
                    modifie_par = ?,
                    date_derniere_modification = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            if (salle == null || salle.isBlank()) ps.setNull(1, Types.VARCHAR);
            else ps.setString(1, salle.trim());
            ps.setTimestamp(2, Timestamp.valueOf(arriveeAt));
            if (modifiePar == null) ps.setNull(3, Types.BIGINT);
            else ps.setLong(3, modifiePar);
            ps.setLong(4, rdvId);
            ps.executeUpdate();
        }
    }

    @Override
    public void changerStatut(Connection cn, Long rdvId, String nouveauStatut, Long modifiePar)
            throws SQLException {
        String sql = """
                UPDATE rdv
                SET statut = ?,
                    modifie_par = ?,
                    date_derniere_modification = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, nouveauStatut);
            if (modifiePar == null) ps.setNull(2, Types.BIGINT);
            else ps.setLong(2, modifiePar);
            ps.setLong(3, rdvId);
            ps.executeUpdate();
        }
    }

    private static FileAttenteItemDTO mapper(ResultSet rs) throws SQLException {
        Timestamp debut = rs.getTimestamp("debut");
        Timestamp fin = rs.getTimestamp("fin");
        Timestamp arrivee = rs.getTimestamp("arrivee_at");
        return new FileAttenteItemDTO(
                rs.getLong("id"),
                rs.getLong("dossier_id"),
                rs.getLong("medecin_id"),
                rs.getString("patient_nom"),
                rs.getString("medecin_nom"),
                debut != null ? debut.toLocalDateTime() : null,
                fin != null ? fin.toLocalDateTime() : null,
                rs.getString("motif"),
                rs.getString("statut"),
                rs.getString("salle"),
                arrivee != null ? arrivee.toLocalDateTime() : null
        );
    }
}
