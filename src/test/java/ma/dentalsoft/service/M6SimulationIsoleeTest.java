package ma.dentalsoft.service;

import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.SituationFinanciereDTO;
import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcChargeRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcFactureRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcPaiementRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcSituationFinanciereRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcStatistiqueRepository;
import ma.dentalsoft.service.impl.ChargeServiceImpl;
import ma.dentalsoft.service.impl.ConsultationServiceImpl;
import ma.dentalsoft.service.impl.FactureServiceImpl;
import ma.dentalsoft.service.impl.PaiementServiceImpl;
import ma.dentalsoft.service.impl.SituationFinanciereServiceImpl;
import ma.dentalsoft.service.impl.StatistiqueServiceImpl;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.controllers.CaisseController;
import ma.dentalsoft.ui.controllers.ChargeController;
import ma.dentalsoft.ui.controllers.FactureController;
import ma.dentalsoft.ui.controllers.SituationFinanciereController;
import ma.dentalsoft.ui.controllers.StatistiqueController;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class M6SimulationIsoleeTest {

    private static String url;
    private long medecinId;
    private long secretaireId;
    private long adminId;
    private long dossierId;
    private long consultationId;

    @BeforeAll
    static void exigerBaseJetable() {
        url = System.getProperty("dentalsoft.test.jdbc.url");
        assumeTrue(url != null, "Simulation JDBC désactivée : URL jetable explicite requise.");
        assertEquals("true", System.getProperty("dentalsoft.test.jdbc.disposable"));
        assertTrue(url.matches("jdbc:mysql://127\\.0\\.0\\.1:[0-9]+/dentalsoftbd"),
                "Seule une instance locale jetable sur port explicite est autorisée.");
    }

    private static Connection connexion() throws SQLException {
        String user = System.getProperty("dentalsoft.test.jdbc.user", "root");
        String password = System.getProperty("dentalsoft.test.jdbc.password", "");
        return DriverManager.getConnection(url, user, password);
    }

    @BeforeEach
    void preparerDonneesFictives() throws Exception {
        try (var cn = connexion()) {
            medecinId = scalaire(cn, "SELECT id_utilisateur FROM utilisateurs WHERE login = 'dr.alami'");
            secretaireId = scalaire(cn, "SELECT id_utilisateur FROM utilisateurs WHERE login = 'secretaire'");
            adminId = scalaire(cn, "SELECT id_utilisateur FROM utilisateurs WHERE login = 'admin'");

            long patientId = inserer(cn, """
                    INSERT INTO patient (nom, prenom, date_naissance, sexe, telephone)
                    VALUES ('Simu', 'M6', '1998-05-10', 'F', '0600000099')
                    """);
            dossierId = inserer(cn, "INSERT INTO dossier_medical (patient_id) VALUES (?)", patientId);

            long acte1 = inserer(cn, """
                    INSERT INTO acte (libelle, categorie, prix_base)
                    VALUES (?, 'SOIN', 300.00)
                    """, "Détartrage-" + UUID.randomUUID());
            long acte2 = inserer(cn, """
                    INSERT INTO acte (libelle, categorie, prix_base)
                    VALUES (?, 'SOIN', 550.00)
                    """, "Soin carie-" + UUID.randomUUID());

            consultationId = inserer(cn, """
                    INSERT INTO consultation (dossier_id, medecin_id, statut)
                    VALUES (?, ?, 'TERMINEE')
                    """, dossierId, medecinId);

            inserer(cn, """
                    INSERT INTO intervention (consultation_id, acte_id, libelle_acte_snapshot, quantite, prix_unitaire)
                    VALUES (?, ?, 'Détartrage', 1, 300.00)
                    """, consultationId, acte1);
            inserer(cn, """
                    INSERT INTO intervention (consultation_id, acte_id, libelle_acte_snapshot, quantite, prix_unitaire)
                    VALUES (?, ?, 'Soin carie', 1, 550.00)
                    """, consultationId, acte2);
        }
    }

    @AfterEach
    void nettoyerSession() {
        SessionManager.getInstance().fermer();
    }

    @Test
    void scenarioNominalEtCasErreurModuleM6() throws Exception {
        var factureService = new FactureServiceImpl(new ConsultationServiceImpl(), new JdbcFactureRepository()) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException {
                return connexion();
            }
        };
        var paiementService = new PaiementServiceImpl(new JdbcFactureRepository(), new JdbcPaiementRepository()) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException {
                return connexion();
            }
        };
        var chargeService = new ChargeServiceImpl(new JdbcChargeRepository()) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException {
                return connexion();
            }
        };
        var sfService = new SituationFinanciereServiceImpl(new JdbcSituationFinanciereRepository()) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException {
                return connexion();
            }
        };
        var statService = new StatistiqueServiceImpl(new JdbcStatistiqueRepository()) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException {
                return connexion();
            }
        };

        var factureCtrl = new FactureController(factureService);
        var caisseCtrl = new CaisseController(factureService, paiementService, statService);
        var chargeCtrl = new ChargeController(chargeService);
        var sfCtrl = new SituationFinanciereController(sfService);
        var statCtrl = new StatistiqueController(statService);

        // 1. Droits : admin sans GERER_CAISSE refusé
        ouvrirSession(adminId, "ADMIN", Set.of(Permission.GERER_UTILISATEURS));
        assertThrows(SecurityException.class, () -> factureCtrl.genererBrouillon(consultationId, "FAC-SIM-001"));

        // 2. Secrétaire : génération brouillon + validation (850,00 DH)
        ouvrirSession(secretaireId, "SECRETAIRE", Set.of(Permission.GERER_CAISSE));
        String numero = "FAC-SIM-" + UUID.randomUUID().toString().substring(0, 8);
        FactureDTO brouillon = factureCtrl.genererBrouillon(consultationId, numero);
        assertEquals("BROUILLON", brouillon.statut());
        assertEquals(new BigDecimal("850.00"), brouillon.total());
        assertEquals(2, factureCtrl.listerLignesFacture(brouillon.id()).size());

        // Double facturation refusée (RG-09)
        assertThrows(ValidationException.class,
                () -> factureCtrl.genererBrouillon(consultationId, "FAC-DOUBLON-" + UUID.randomUUID()));

        FactureDTO validee = factureCtrl.validerFacture(brouillon.id());
        assertEquals("VALIDEE", validee.statut());
        assertEquals("NON_PAYEE", validee.statutReglement());

        SituationFinanciereDTO sfAvant = sfCtrl.obtenirParDossier(dossierId);
        assertEquals(new BigDecimal("850.00"), sfAvant.totalActes());
        assertEquals(new BigDecimal("850.00"), sfAvant.credit());

        // 3. Paiement 1 : 300,00 DH (reste 550,00 DH)
        String ref1 = UUID.randomUUID().toString();
        caisseCtrl.encaisser(validee.id(), new BigDecimal("300.00"), "ESPECES", ref1);
        FactureDTO apresP1 = factureCtrl.obtenirFacture(validee.id());
        assertEquals(new BigDecimal("300.00"), apresP1.totalPaye());
        assertEquals(new BigDecimal("550.00"), apresP1.reste());
        assertEquals("PARTIELLEMENT_PAYEE", apresP1.statutReglement());

        // Cas d'erreur paiements & annulation (RG-10)
        assertThrows(ValidationException.class,
                () -> caisseCtrl.encaisser(validee.id(), new BigDecimal("300.00"), "ESPECES", ref1)); // idempotence
        assertThrows(ValidationException.class,
                () -> caisseCtrl.encaisser(validee.id(), new BigDecimal("600.00"), "CARTE", UUID.randomUUID().toString())); // trop-perçu
        assertThrows(ValidationException.class,
                () -> caisseCtrl.encaisser(validee.id(), BigDecimal.ZERO, "ESPECES", UUID.randomUUID().toString())); // nul
        assertThrows(ValidationException.class,
                () -> factureCtrl.annulerFacture(validee.id(), "Erreur")); // payée partiellement

        // 4. Paiement 2 : 550,00 DH (facture soldée)
        caisseCtrl.encaisser(validee.id(), new BigDecimal("550.00"), "CARTE", UUID.randomUUID().toString());
        FactureDTO soldee = factureCtrl.obtenirFacture(validee.id());
        assertEquals(new BigDecimal("850.00"), soldee.totalPaye());
        assertEquals(new BigDecimal("0.00"), soldee.reste());
        assertEquals("PAYEE", soldee.statutReglement());

        SituationFinanciereDTO sfSoldee = sfCtrl.obtenirParDossier(dossierId);
        assertEquals(new BigDecimal("0.00"), sfSoldee.credit());

        // 5. Droits secrétaire sur charges, SF reset et stats
        assertThrows(SecurityException.class, () -> chargeCtrl.enregistrerCharge(
                "Consommables", "Gants", new BigDecimal("200.00"), LocalDateTime.now()));
        assertThrows(SecurityException.class, () -> sfCtrl.reinitialiserSituationFinanciere(sfSoldee.id()));
        StatistiqueDTO statsSec = statCtrl.obtenirTableauDeBordDuJour();
        assertNull(statsSec.totalCharges());
        assertNull(statsSec.solde());

        // 6. Médecin : charge de 200,00 DH + statistiques RG-12
        ouvrirSession(medecinId, "MEDECIN", Set.of(Permission.GERER_CAISSE));
        chargeCtrl.enregistrerCharge("Consommables", "Gants", new BigDecimal("200.00"), LocalDateTime.now());
        StatistiqueDTO statsMed = statCtrl.obtenirTableauDeBordDuJour();
        assertTrue(statsMed.totalRecettes().compareTo(new BigDecimal("850.00")) >= 0);
        assertTrue(statsMed.totalCharges().compareTo(new BigDecimal("200.00")) >= 0);
        assertEquals(statsMed.totalRecettes().subtract(statsMed.totalCharges()), statsMed.solde());
    }

    private static void ouvrirSession(long userId, String roleCode, Set<Permission> permissions) {
        var u = new Utilisateur(userId, "Simu", roleCode,
                "sim-" + roleCode.toLowerCase(), "inutilise", true,
                new Role(1L, roleCode, roleCode, permissions)) { };
        SessionManager.getInstance().ouvrir(u);
    }

    private static long inserer(Connection cn, String sql, Object... valeurs) throws SQLException {
        try (var ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < valeurs.length; i++) {
                ps.setObject(i + 1, valeurs[i]);
            }
            ps.executeUpdate();
            try (var keys = ps.getGeneratedKeys()) {
                assertTrue(keys.next());
                return keys.getLong(1);
            }
        }
    }

    private static long scalaire(Connection cn, String sql, Object... valeurs) throws SQLException {
        try (var ps = cn.prepareStatement(sql)) {
            for (int i = 0; i < valeurs.length; i++) {
                ps.setObject(i + 1, valeurs[i]);
            }
            try (var rs = ps.executeQuery()) {
                assertTrue(rs.next());
                return rs.getLong(1);
            }
        }
    }
}
