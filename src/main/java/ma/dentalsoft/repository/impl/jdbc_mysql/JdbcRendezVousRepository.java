package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.dto.JourIndisponibleDTO;
import ma.dentalsoft.dto.MedecinOptionDTO;
import ma.dentalsoft.dto.PatientDossierDTO;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.repository.api.RendezVousRepository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcRendezVousRepository implements RendezVousRepository {

    private static final String SQL_INSERT = """
            INSERT INTO rdv
                (dossier_id, medecin_id, debut, fin, motif, note_medecin, statut, cree_par)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String SQL_FIND_BY_ID = """
            SELECT id, dossier_id, medecin_id, debut, fin, motif, note_medecin, statut, arrivee_at
            FROM rdv
            WHERE id = ?
            """;

    private static final String SQL_CONFLIT = """
            SELECT 1 FROM rdv
            WHERE medecin_id = ?
              AND statut != 'ANNULE'
              AND debut < ?
              AND fin > ?
            LIMIT 1
            """;

    private static final String SQL_CONFLIT_EXCLUANT = """
            SELECT 1 FROM rdv
            WHERE medecin_id = ?
              AND id <> ?
              AND statut != 'ANNULE'
              AND debut < ?
              AND fin > ?
            LIMIT 1
            """;

    private static final String SQL_RECHERCHE_PERIODE = """
            SELECT r.id, r.dossier_id, r.medecin_id, r.debut, r.fin, r.motif, r.statut,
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
            SELECT r.id, r.dossier_id, r.medecin_id, r.debut, r.fin, r.motif, r.statut,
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

    private static final String SQL_DEPLACER = """
            UPDATE rdv
            SET debut = ?, fin = ?, modifie_par = ?, date_derniere_modification = CURRENT_TIMESTAMP
            WHERE id = ?
            """;

    private static final String SQL_MARQUER_ARRIVEE = """
            UPDATE rdv SET arrivee_at = ?, statut = 'EN_ATTENTE', date_derniere_modification = CURRENT_TIMESTAMP
            WHERE id = ?
            """;

    private static final String SQL_JOUR_INDISPONIBLE = """
            SELECT 1 FROM jour_indisponible j
            JOIN agenda_mensuel a ON a.id = j.agenda_id
            WHERE a.medecin_id = ? AND j.date_jour = ?
            LIMIT 1
            """;

    private static final String SQL_JOURS_INDISPONIBLES_MOIS = """
            SELECT j.id, j.agenda_id, j.date_jour, j.motif
            FROM jour_indisponible j
            JOIN agenda_mensuel a ON a.id = j.agenda_id
            WHERE a.medecin_id = ? AND a.annee = ? AND a.mois = ?
            ORDER BY j.date_jour
            """;

    private static final String SQL_SELECT_AGENDA = """
            SELECT id FROM agenda_mensuel
            WHERE medecin_id = ? AND annee = ? AND mois = ?
            LIMIT 1
            """;

    private static final String SQL_INSERT_AGENDA = """
            INSERT INTO agenda_mensuel (medecin_id, annee, mois, cree_par)
            VALUES (?, ?, ?, ?)
            """;

    private static final String SQL_INSERT_JOUR_INDISP = """
            INSERT INTO jour_indisponible (agenda_id, date_jour, motif, cree_par)
            VALUES (?, ?, ?, ?)
            """;

    private static final String SQL_DELETE_JOUR_INDISP = """
            DELETE FROM jour_indisponible WHERE id = ?
            """;

    private static final String SQL_LISTER_MEDECINS = """
            SELECT u.id_utilisateur, u.nom, u.prenom, u.specialite
            FROM utilisateurs u
            JOIN roles r ON r.id_role = u.id_role
            WHERE r.code = 'MEDECIN' AND u.actif = TRUE
            ORDER BY u.nom, u.prenom
            """;

    private static final String SQL_LISTER_PATIENTS_DOSSIERS = """
            SELECT p.id AS patient_id, d.id AS dossier_id, p.nom, p.prenom, p.cin, p.telephone
            FROM patient p
            JOIN dossier_medical d ON d.patient_id = p.id
            WHERE p.archive = FALSE
            ORDER BY p.nom, p.prenom
            """;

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
            if (lignes != 1) {
                throw new SQLException("Insertion du RDV : " + lignes + " ligne(s) affectée(s)");
            }

            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    rdv.setId(cles.getLong(1));
                }
            }
        }
        return rdv;
    }

    @Override
    public Optional<RendezVous> trouverParId(Connection cn, Long rdvId) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, rdvId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                RendezVous rdv = new RendezVous();
                rdv.setId(rs.getLong("id"));
                rdv.setDossierId(rs.getLong("dossier_id"));
                rdv.setMedecinId(rs.getLong("medecin_id"));
                rdv.setDebut(rs.getTimestamp("debut").toLocalDateTime());
                rdv.setFin(rs.getTimestamp("fin").toLocalDateTime());
                rdv.setMotif(rs.getString("motif"));
                rdv.setNoteMedecin(rs.getString("note_medecin"));
                rdv.setStatut(rs.getString("statut"));
                Timestamp arrivee = rs.getTimestamp("arrivee_at");
                if (arrivee != null) {
                    rdv.setArriveeAt(arrivee.toLocalDateTime());
                }
                return Optional.of(rdv);
            }
        }
    }

    @Override
    public boolean existeConflit(Connection cn, Long medecinId, LocalDateTime debut, LocalDateTime fin)
            throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_CONFLIT)) {
            ps.setLong(1, medecinId);
            ps.setTimestamp(2, Timestamp.valueOf(fin));
            ps.setTimestamp(3, Timestamp.valueOf(debut));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public boolean existeConflitExcluantRdv(
            Connection cn, Long medecinId, LocalDateTime debut, LocalDateTime fin, Long rdvExcluId)
            throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_CONFLIT_EXCLUANT)) {
            ps.setLong(1, medecinId);
            ps.setLong(2, rdvExcluId);
            ps.setTimestamp(3, Timestamp.valueOf(fin));
            ps.setTimestamp(4, Timestamp.valueOf(debut));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    @Override
    public List<RendezVousRow> rechercherParPeriode(
            Connection cn, Long medecinId, LocalDate dateDebut, LocalDate dateFin) throws SQLException {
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
            if (ps.executeUpdate() != 1) {
                throw new SQLException("RDV introuvable : " + rdvId);
            }
        }
    }

    @Override
    public void deplacer(
            Connection cn, Long rdvId, LocalDateTime nouveauDebut, LocalDateTime nouvelleFin, Long modifiePar)
            throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_DEPLACER)) {
            ps.setTimestamp(1, Timestamp.valueOf(nouveauDebut));
            ps.setTimestamp(2, Timestamp.valueOf(nouvelleFin));
            setNullableLong(ps, 3, modifiePar);
            ps.setLong(4, rdvId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("RDV introuvable : " + rdvId);
            }
        }
    }

    @Override
    public void marquerArrivee(Connection cn, Long rdvId, LocalDateTime arriveeAt) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_MARQUER_ARRIVEE)) {
            ps.setTimestamp(1, Timestamp.valueOf(arriveeAt));
            ps.setLong(2, rdvId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("RDV introuvable : " + rdvId);
            }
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
    public List<LocalDate> getJoursIndisponibles(Connection cn, Long medecinId, int annee, int mois)
            throws SQLException {
        List<LocalDate> jours = new ArrayList<>();
        for (JourIndisponibleDTO dto : getJoursIndisponiblesDetails(cn, medecinId, annee, mois)) {
            jours.add(dto.getDateJour());
        }
        return jours;
    }

    @Override
    public List<JourIndisponibleDTO> getJoursIndisponiblesDetails(
            Connection cn, Long medecinId, int annee, int mois) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_JOURS_INDISPONIBLES_MOIS)) {
            ps.setLong(1, medecinId);
            ps.setInt(2, annee);
            ps.setInt(3, mois);
            try (ResultSet rs = ps.executeQuery()) {
                List<JourIndisponibleDTO> jours = new ArrayList<>();
                while (rs.next()) {
                    jours.add(new JourIndisponibleDTO(
                            rs.getLong("id"),
                            rs.getLong("agenda_id"),
                            rs.getDate("date_jour").toLocalDate(),
                            rs.getString("motif")
                    ));
                }
                return jours;
            }
        }
    }

    @Override
    public long assurerAgendaMensuel(
            Connection cn, Long medecinId, int annee, int mois, Long utilisateurId) throws SQLException {
        try (PreparedStatement select = cn.prepareStatement(SQL_SELECT_AGENDA)) {
            select.setLong(1, medecinId);
            select.setInt(2, annee);
            select.setInt(3, mois);
            try (ResultSet rs = select.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("id");
                }
            }
        }

        try (PreparedStatement insert = cn.prepareStatement(SQL_INSERT_AGENDA, Statement.RETURN_GENERATED_KEYS)) {
            insert.setLong(1, medecinId);
            insert.setInt(2, annee);
            insert.setInt(3, mois);
            setNullableLong(insert, 4, utilisateurId);
            insert.executeUpdate();
            try (ResultSet cles = insert.getGeneratedKeys()) {
                if (cles.next()) {
                    return cles.getLong(1);
                }
            }
        }
        throw new SQLException("Impossible de créer l'agenda mensuel.");
    }

    @Override
    public void insererJourIndisponible(
            Connection cn, long agendaId, LocalDate dateJour, String motif, Long utilisateurId) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_INSERT_JOUR_INDISP)) {
            ps.setLong(1, agendaId);
            ps.setDate(2, Date.valueOf(dateJour));
            setNullableString(ps, 3, motif);
            setNullableLong(ps, 4, utilisateurId);
            ps.executeUpdate();
        }
    }

    @Override
    public void supprimerJourIndisponible(Connection cn, Long jourIndisponibleId) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_DELETE_JOUR_INDISP)) {
            ps.setLong(1, jourIndisponibleId);
            ps.executeUpdate();
        }
    }

    @Override
    public List<MedecinOptionDTO> listerMedecinsActifs(Connection cn) throws SQLException {
        return listerMedecinsActifs(cn, null);
    }

    @Override
    public List<MedecinOptionDTO> listerMedecinsActifs(Connection cn, Long cabinetId) throws SQLException {
        String sql = cabinetId == null
                ? SQL_LISTER_MEDECINS
                : """
                  SELECT u.id_utilisateur, u.nom, u.prenom, u.specialite
                  FROM utilisateurs u
                  JOIN roles r ON r.id_role = u.id_role
                  WHERE r.code = 'MEDECIN' AND u.actif = TRUE
                    AND COALESCE(u.cabinet_id, 1) = ?
                  ORDER BY u.nom, u.prenom
                  """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            if (cabinetId != null) {
                ps.setLong(1, cabinetId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<MedecinOptionDTO> medecins = new ArrayList<>();
                while (rs.next()) {
                    medecins.add(new MedecinOptionDTO(
                            rs.getLong("id_utilisateur"),
                            rs.getString("nom"),
                            rs.getString("prenom"),
                            rs.getString("specialite")
                    ));
                }
                return medecins;
            }
        }
    }

    @Override
    public List<PatientDossierDTO> listerPatientsAvecDossier(Connection cn) throws SQLException {
        return listerPatientsAvecDossier(cn, null);
    }

    @Override
    public List<PatientDossierDTO> listerPatientsAvecDossier(Connection cn, Long cabinetId) throws SQLException {
        String sql = cabinetId == null
                ? SQL_LISTER_PATIENTS_DOSSIERS
                : """
                  SELECT p.id AS patient_id, d.id AS dossier_id, p.nom, p.prenom, p.cin, p.telephone
                  FROM patient p
                  JOIN dossier_medical d ON d.patient_id = p.id
                  WHERE p.archive = FALSE
                    AND COALESCE(p.cabinet_id, 1) = ?
                  ORDER BY p.nom, p.prenom
                  """;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            if (cabinetId != null) {
                ps.setLong(1, cabinetId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<PatientDossierDTO> patients = new ArrayList<>();
                while (rs.next()) {
                    patients.add(new PatientDossierDTO(
                            rs.getLong("patient_id"),
                            rs.getLong("dossier_id"),
                            rs.getString("nom"),
                            rs.getString("prenom"),
                            rs.getString("cin"),
                            rs.getString("telephone")
                    ));
                }
                return patients;
            }
        }
    }

    private RendezVousRow mapToRow(ResultSet rs) throws SQLException {
        return new RendezVousRow(
                rs.getLong("id"),
                rs.getLong("dossier_id"),
                rs.getLong("medecin_id"),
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
        if (valeur == null || valeur.isBlank()) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, valeur.trim());
        }
    }

    private static void setNullableLong(PreparedStatement ps, int index, Long valeur) throws SQLException {
        if (valeur == null) {
            ps.setNull(index, Types.BIGINT);
        } else {
            ps.setLong(index, valeur);
        }
    }
}
