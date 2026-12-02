package ma.dentalsoft.service;

import ma.dentalsoft.domain.Notification;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.NotificationDTO;
import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcChargeRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcFactureRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcNotificationRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcPaiementRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcStatistiqueRepository;
import ma.dentalsoft.service.impl.ChargeServiceImpl;
import ma.dentalsoft.service.impl.ConsultationServiceImpl;
import ma.dentalsoft.service.impl.FactureServiceImpl;
import ma.dentalsoft.service.impl.NotificationServiceImpl;
import ma.dentalsoft.service.impl.PaiementServiceImpl;
import ma.dentalsoft.service.impl.StatistiqueServiceImpl;
import ma.dentalsoft.session.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Opt-in uniquement, après install.sql et seed/dev_seed.sql sur MySQL jetable.
 * -Ddentalsoft.test.jdbc.url=jdbc:mysql://127.0.0.1:PORT/dentalsoftbd
 * -Ddentalsoft.test.jdbc.disposable=true
 */
class StatistiqueAndNotificationJdbcIntegrationTest {
    private static String url;
    private long medecinId;
    private long secretaireId;
    private long dossierId;
    private long consultationId;

    @BeforeAll
    static void exigerBaseJetable() {
        url = System.getProperty("dentalsoft.test.jdbc.url");
        assumeTrue(url != null, "Test JDBC désactivé : URL jetable explicite requise.");
        assertEquals("true", System.getProperty("dentalsoft.test.jdbc.disposable"));
        assertTrue(url.matches("jdbc:mysql://127\\.0\\.0\\.1:[0-9]+/dentalsoftbd"),
                "Seule une instance locale jetable sur port explicite est autorisée.");
    }

    private static Connection connexion() throws SQLException {
        return DriverManager.getConnection(url, "root", "");
    }

    @BeforeEach
    void preparer() throws Exception {
        try (var cn = connexion()) {
            medecinId = scalaire(cn, "SELECT id_utilisateur FROM utilisateurs WHERE login = 'dr.alami'");
            secretaireId = scalaire(cn, "SELECT id_utilisateur FROM utilisateurs WHERE login = 'secretaire'");
            long patientId = inserer(cn, """
                    INSERT INTO patient (nom, prenom, date_naissance, sexe, telephone)
                    VALUES ('Fictif StatNotif', 'Test', '1995-03-15', 'M', '0600000003')
                    """);
            dossierId = inserer(cn, "INSERT INTO dossier_medical (patient_id) VALUES (?)", patientId);
            consultationId = inserer(cn, """
                    INSERT INTO consultation (dossier_id, medecin_id, statut) VALUES (?, ?, 'TERMINEE')
                    """, dossierId, medecinId);
            long acteId = inserer(cn, """
                    INSERT INTO acte (libelle, categorie, prix_base) VALUES ('Acte stat', 'TEST', 850.00)
                    """);
            inserer(cn, """
                    INSERT INTO intervention
                        (consultation_id, acte_id, libelle_acte_snapshot, quantite, prix_unitaire)
                    VALUES (?, ?, 'Acte 850', 1, 850.00)
                    """, consultationId, acteId);
        }
    }

    @AfterEach
    void fermerSession() {
        SessionManager.getInstance().fermer();
    }

    private void ouvrirSession(long userId, String role, Set<Permission> permissions) {
        var utilisateur = new Utilisateur(userId, "Fictif", "Test", "test", "inutilise", true,
                new Role(1L, role, role, permissions)) { };
        SessionManager.getInstance().ouvrir(utilisateur);
    }

    private FactureServiceImpl factureService() {
        return new FactureServiceImpl(new ConsultationServiceImpl(), new JdbcFactureRepository()) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException { return connexion(); }
        };
    }

    private PaiementServiceImpl paiementService() {
        return new PaiementServiceImpl(new JdbcFactureRepository(), new JdbcPaiementRepository()) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException { return connexion(); }
        };
    }

    private ChargeServiceImpl chargeService() {
        return new ChargeServiceImpl(new JdbcChargeRepository()) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException { return connexion(); }
        };
    }

    private StatistiqueServiceImpl statService() {
        return new StatistiqueServiceImpl(new JdbcStatistiqueRepository()) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException { return connexion(); }
        };
    }

    private NotificationServiceImpl notifService() {
        return new NotificationServiceImpl(new JdbcNotificationRepository()) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException { return connexion(); }
        };
    }

    @Test
    void calculeRecettesChargesSoldeEtIndicateursSelonRole() throws Exception {
        ouvrirSession(medecinId, "MEDECIN", Set.of(Permission.GERER_CAISSE));
        FactureDTO brouillon = factureService().genererBrouillon(consultationId, "STAT-" + UUID.randomUUID());
        FactureDTO validee = factureService().validerFacture(brouillon.id());
        paiementService().enregistrerPaiement(validee.id(), new BigDecimal("300.00"), "ESPECES", UUID.randomUUID().toString());
        chargeService().enregistrerCharge("Matériel", null, new BigDecimal("200.00"), LocalDateTime.now());

        LocalDateTime debutRdv = LocalDate.now().atTime(10, 0);
        try (var cn = connexion()) {
            inserer(cn, """
                    INSERT INTO rdv (dossier_id, medecin_id, debut, fin, statut, arrivee_at)
                    VALUES (?, ?, ?, ?, 'EN_ATTENTE', ?)
                    """, dossierId, medecinId, Timestamp.valueOf(debutRdv),
                    Timestamp.valueOf(debutRdv.plusMinutes(30)), Timestamp.valueOf(LocalDateTime.now()));
            inserer(cn, """
                    INSERT INTO rdv (dossier_id, medecin_id, debut, fin, statut)
                    VALUES (?, ?, ?, ?, 'ANNULE')
                    """, dossierId, medecinId, Timestamp.valueOf(debutRdv.plusHours(1)),
                    Timestamp.valueOf(debutRdv.plusHours(2)));
        }

        StatistiqueDTO statsMedecin = statService().obtenirTableauDeBordDuJour();
        assertTrue(statsMedecin.totalRecettes().compareTo(new BigDecimal("300.00")) >= 0);
        assertTrue(statsMedecin.totalCharges().compareTo(new BigDecimal("200.00")) >= 0);
        assertEquals(statsMedecin.totalRecettes().subtract(statsMedecin.totalCharges()), statsMedecin.solde());
        assertTrue(statsMedecin.nombreFacturesImpayees() >= 1);
        assertTrue(statsMedecin.montantImpayes().compareTo(new BigDecimal("550.00")) >= 0);
        assertTrue(statsMedecin.rdvDuJour() >= 1);
        assertTrue(statsMedecin.patientsEnAttente() >= 1);

        ouvrirSession(secretaireId, "SECRETAIRE", Set.of(Permission.GERER_CAISSE));
        StatistiqueDTO statsSecretaire = statService().obtenirTableauDeBordDuJour();
        assertNull(statsSecretaire.totalCharges());
        assertNull(statsSecretaire.solde());
        assertEquals(statsMedecin.totalRecettes(), statsSecretaire.totalRecettes());

        assertThrows(ValidationException.class, () -> statService().obtenirStatistiques(
                LocalDate.now(), LocalDate.now().minusDays(1)));
        SessionManager.getInstance().fermer();
        assertThrows(SecurityException.class, () -> statService().obtenirTableauDeBordDuJour());
    }

    @Test
    void listeEtMarqueNotificationsPourLeSeulDestinataire() throws Exception {
        var repo = new JdbcNotificationRepository();
        long notifSecId;
        long notifMedId;
        try (var cn = connexion()) {
            var n1 = new Notification(secretaireId, "Facture", "Facture générée", "INFO", "NORMALE",
                    LocalDateTime.now(), null);
            var n2 = new Notification(medecinId, "Alerte", "Message médecin", "ALERTE", "HAUTE",
                    LocalDateTime.now(), null);
            notifSecId = repo.inserer(cn, n1).getId();
            notifMedId = repo.inserer(cn, n2).getId();
        }

        ouvrirSession(secretaireId, "SECRETAIRE", Set.of(Permission.GERER_CAISSE));
        var nonLues = notifService().listerMesNotifications(true);
        assertTrue(nonLues.stream().anyMatch(n -> n.id().equals(notifSecId)));
        assertFalse(nonLues.stream().anyMatch(n -> n.id().equals(notifMedId)));

        NotificationDTO lue = notifService().marquerCommeLue(notifSecId);
        assertTrue(lue.isLue());
        assertNotNull(lue.dateLecture());

        assertTrue(notifService().listerMesNotifications(true).stream().noneMatch(n -> n.id().equals(notifSecId)));
        assertThrows(SecurityException.class, () -> notifService().marquerCommeLue(notifMedId));
    }

    private static long inserer(Connection cn, String sql, Object... valeurs) throws SQLException {
        try (var ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < valeurs.length; i++) ps.setObject(i + 1, valeurs[i]);
            ps.executeUpdate();
            try (var keys = ps.getGeneratedKeys()) {
                assertTrue(keys.next());
                return keys.getLong(1);
            }
        }
    }

    private static long scalaire(Connection cn, String sql, Object... valeurs) throws SQLException {
        try (var ps = cn.prepareStatement(sql)) {
            for (int i = 0; i < valeurs.length; i++) ps.setObject(i + 1, valeurs[i]);
            try (var rs = ps.executeQuery()) {
                assertTrue(rs.next());
                return rs.getLong(1);
            }
        }
    }
}
