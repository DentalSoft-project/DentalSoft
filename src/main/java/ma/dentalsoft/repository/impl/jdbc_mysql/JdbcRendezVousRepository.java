package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.repository.api.RendezVousRepository;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class JdbcRendezVousRepository implements RendezVousRepository {

    // --- Requêtes SQL ---

    private static final String SQL_INSERT = """
            INSERT INTO rdv
                (dossier_id, medecin_id, debut, fin, motif, note_medecin, statut, cree_par)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String SQL_CONFLIT = """
            SELECT 1 FROM rdv
            WHERE medecin_id = ?
              AND statut != 'ANNULE'
              AND ((debut < ? AND fin > ?) OR (debut < ? AND fin > ?))
            LIMIT 1
            """;

    private static final String SQL_RECHERCHE_PERIODE = """
            SELECT r.id, r.debut, r.fin, r.motif, r.statut,
                   p.nom AS nom_patient, p.prenom AS prenom_patient,
                   u.nom AS nom_medecin
            FROM rdv r
            JOIN dossier_medical d ON d.id = r.dossier_id
            JOIN patient p ON p.id = d.patient_id
            JOIN utilisateurs u ON u.id_utilisateur = r.medecin_id
            WHERE r.medecin_id = ?
              AND DATE(r.debut) BETWEEN ? AND ?
            ORDER BY r.debut
            """;

    private static final String SQL_RECHERCHE_PATIENT = """
            SELECT r.id, r.debut, r.fin, r.motif, r.statut,
                   p.nom AS nom_patient, p.prenom AS prenom_patient,
                   u.nom AS nom_medecin
            FROM rdv r
            JOIN dossier_medical d ON d.id = r.dossier_id
            JOIN patient p ON p.id = d.patient_id
            JOIN utilisateurs u ON u.id_utilisateur = r.medecin_id
            WHERE r.dossier_id = ?
            ORDER BY r.debut DESC
            """;

    private static final String SQL_UPDATE_STATUT = """
            UPDATE rdv SET statut = ?, date_derniere_modification = CURRENT_TIMESTAMP
            WHERE id = ?
            """;

    private static final String SQL_MARQUER_ARRIVEE = """
            UPDATE rdv SET arrivee_at = ?, date_derniere_modification = CURRENT_TIMESTAMP
            WHERE id = ?
            """;

    private static final String SQL_JOUR_INDISPONIBLE = """
            SELECT 1 FROM jour_indisponible j
            JOIN agenda_mensuel a ON a.id = j.agenda_id
            WHERE a.medecin_id = ? AND j.date_jour = ?
            LIMIT 1
            """;

    private static final String SQL_JOURS_INDISPONIBLES_MOIS = """
            SELECT j.date_jour FROM jour_indisponible j
            JOIN agenda_mensuel a ON a.id = j.agenda_id
            WHERE a.medecin_id = ? AND a.annee = ? AND a.mois = ?
            ORDER BY j.date_jour
            """;

    // --- Implémentation ---

    @Override
    public RendezVous inserer(Connection cn, RendezVous rdv) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, rdv.getDossierId());
            ps.setLong(2, rdv.getMedecinId());
            ps.setTimestamp(3, Timestamp.valueOf(rdv.getDebut()));
            ps.setTimestamp(4, Timestamp.valueOf(rdv.getFin()));
            setNullableString(ps, 5, rdv.getMotif());
            setNullableString(ps, 6, rdv.getNoteMedecin());
            ps.setString(7, rdv.getStatut());
            setNullableLong(ps, 8, rdv.getCreePar());

            int lignes = ps.executeUpdate();
            if (lignes != 1) throw new SQLException("Insertion du RDV : " + lignes + " ligne(s) affectée(s)");

            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) rdv.setId(cles.getLong(1));
            }
        }
        return rdv;
    }

    @Override
    public boolean existeConflit(Connection cn, Long medecinId, LocalDateTime debut, LocalDateTime fin) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_CONFLIT)) {
            ps.setLong(1, medecinId);
            ps.setTimestamp(2, Timestamp.valueOf(fin));
            ps.setTimestamp(3, Timestamp.valueOf(debut));
            ps.setTimestamp(4, Timestamp.valueOf(fin));
            ps.setTimestamp(5, Timestamp.valueOf(debut));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public List<RendezVousRow> rechercherParPeriode(Connection cn, Long medecinId, LocalDate dateDebut, LocalDate dateFin) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_RECHERCHE_PERIODE)) {
            ps.setLong(1, medecinId);
            ps.setDate(2, Date.valueOf(dateDebut));
            ps.setDate(3, Date.valueOf(dateFin));
            try (ResultSet rs = ps.executeQuery()) {
                List<RendezVousRow> lignes = new ArrayList<>();
                while (rs.next()) {
                    lignes.add(mapToRow(rs));
                }
                return lignes;
            }
        }
    }

    @Override
    public List<RendezVousRow> rechercherParPatient(Connection cn, Long dossierId) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_RECHERCHE_PATIENT)) {
            ps.setLong(1, dossierId);
            try (ResultSet rs = ps.executeQuery()) {
                List<RendezVousRow> lignes = new ArrayList<>();
                while (rs.next()) {
                    lignes.add(mapToRow(rs));
                }
                return lignes;
            }
        }
    }

    @Override
    public void mettreAJourStatut(Connection cn, Long rdvId, String nouveauStatut) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_UPDATE_STATUT)) {
            ps.setString(1, nouveauStatut);
            ps.setLong(2, rdvId);
            ps.executeUpdate();
        }
    }

    @Override
    public void marquerArrivee(Connection cn, Long rdvId, LocalDateTime arriveeAt) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_MARQUER_ARRIVEE)) {
            ps.setTimestamp(1, Timestamp.valueOf(arriveeAt));
            ps.setLong(2, rdvId);
            ps.executeUpdate();
        }
    }

    @Override
    public boolean estJourIndisponible(Connection cn, Long medecinId, LocalDate dateJour) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_JOUR_INDISPONIBLE)) {
            ps.setLong(1, medecinId);
            ps.setDate(2, Date.valueOf(dateJour));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public List<LocalDate> getJoursIndisponibles(Connection cn, Long medecinId, int annee, int mois) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_JOURS_INDISPONIBLES_MOIS)) {
            ps.setLong(1, medecinId);
            ps.setInt(2, annee);
            ps.setInt(3, mois);
            try (ResultSet rs = ps.executeQuery()) {
                List<LocalDate> jours = new ArrayList<>();
                while (rs.next()) {
                    jours.add(rs.getDate("date_jour").toLocalDate());
                }
                return jours;
            }
        }
    }

    // --- Méthodes utilitaires ---

    private RendezVousRow mapToRow(ResultSet rs) throws SQLException {
        return new RendezVousRow(
                rs.getLong("id"),
                rs.getString("nom_patient"),
                rs.getString("prenom_patient"),
                rs.getString("nom_medecin"),
                rs.getTimestamp("debut").toLocalDateTime(),
                rs.getTimestamp("fin").toLocalDateTime(),
                rs.getString("motif"),
                rs.getString("statut")
        );
    }

    private static void setNullableString(PreparedStatement ps, int index, String valeur) throws SQLException {
        if (valeur == null || valeur.isBlank()) ps.setNull(index, Types.VARCHAR);
        else ps.setString(index, valeur.trim());
    }

    private static void setNullableLong(PreparedStatement ps, int index, Long valeur) throws SQLException {
        if (valeur == null) ps.setNull(index, Types.BIGINT);
        else ps.setLong(index, valeur);
    }
}