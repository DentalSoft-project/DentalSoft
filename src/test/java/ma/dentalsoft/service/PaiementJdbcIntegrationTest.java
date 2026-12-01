package ma.dentalsoft.service;

import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Revenu;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.PaiementDTO;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcFactureRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcPaiementRepository;
import ma.dentalsoft.service.impl.ConsultationServiceImpl;
import ma.dentalsoft.service.impl.FactureServiceImpl;
import ma.dentalsoft.service.impl.PaiementServiceImpl;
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
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Opt-in uniquement, après install.sql et seed/dev_seed.sql sur MySQL jetable.
 * -Ddentalsoft.test.jdbc.url=jdbc:mysql://127.0.0.1:PORT/dentalsoftbd
 * -Ddentalsoft.test.jdbc.disposable=true
 */
class PaiementJdbcIntegrationTest {
    private static String url;
    private long dossierId;
    private long consultationId;
    private long acteId;
    private long medecinId;
    private long auteurId;
    private FactureDTO factureValidee;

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
            auteurId = scalaire(cn, "SELECT id_utilisateur FROM utilisateurs WHERE login = 'secretaire'");
            long patientId = inserer(cn, """
                    INSERT INTO patient (nom, prenom, date_naissance, sexe, telephone)
                    VALUES ('Fictif Paiement', 'Test', '2000-01-01', 'M', '0600000001')
                    """);
            dossierId = inserer(cn, "INSERT INTO dossier_medical (patient_id) VALUES (?)", patientId);
            consultationId = inserer(cn, """
                    INSERT INTO consultation (dossier_id, medecin_id, statut) VALUES (?, ?, 'TERMINEE')
                    """, dossierId, medecinId);
            acteId = inserer(cn, """
                    INSERT INTO acte (libelle, categorie, prix_base) VALUES ('Acte paiement', 'TEST', 850.00)
                    """);
            inserer(cn, """
                    INSERT INTO intervention
                        (consultation_id, acte_id, libelle_acte_snapshot, quantite, prix_unitaire)
                    VALUES (?, ?, 'Acte 850', 1, 850.00)
                    """, consultationId, acteId);
        }
        ouvrirSession("SECRETAIRE", Set.of(Permission.GERER_CAISSE));
        var brouillon = factureService().genererBrouillon(consultationId, "FAC-" + UUID.randomUUID());
        factureValidee = factureService().validerFacture(brouillon.id());
    }

    private void ouvrirSession(String role, Set<Permission> permissions) {
        var utilisateur = new Utilisateur(auteurId, "Fictif", "Finance", "test", "inutilise", true,
                new Role(1L, role, role, permissions)) { };
        SessionManager.getInstance().ouvrir(utilisateur);
    }

    @AfterEach
    void fermerSession() {
        SessionManager.getInstance().fermer();
    }

    private FactureServiceImpl factureService() {
        return new FactureServiceImpl(new ConsultationServiceImpl(), new JdbcFactureRepository()) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException {
                return connexion();
            }
        };
    }

    private PaiementServiceImpl paiementService(JdbcPaiementRepository repository) {
        return new PaiementServiceImpl(new JdbcFactureRepository(), repository) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException {
                return connexion();
            }
        };
    }

    private PaiementServiceImpl paiementService() {
        return paiementService(new JdbcPaiementRepository());
    }

    private String ref() {
        return UUID.randomUUID().toString();
    }

    @Test
    void enregistrePaiementsPartielPuisTotalEtMetAJourSfEtRevenu() throws Exception {
        PaiementDTO p1 = paiementService().enregistrerPaiement(
                factureValidee.id(), new BigDecimal("300.00"), "ESPECES", ref());
        assertNotNull(p1.id());
        assertEquals(new BigDecimal("300.00"), p1.montant());

        FactureDTO apresP1 = factureService().obtenirFacture(factureValidee.id());
        assertEquals(new BigDecimal("300.00"), apresP1.totalPaye());
        assertEquals(new BigDecimal("550.00"), apresP1.reste());
        assertEquals("PARTIELLEMENT_PAYEE", apresP1.statutReglement());

        PaiementDTO p2 = paiementService().enregistrerPaiement(
                factureValidee.id(), new BigDecimal("550.00"), "carte", ref());
        assertEquals("CARTE", p2.mode());

        FactureDTO apresP2 = factureService().obtenirFacture(factureValidee.id());
        assertEquals(new BigDecimal("850.00"), apresP2.totalPaye());
        assertEquals(new BigDecimal("0.00"), apresP2.reste());
        assertEquals("PAYEE", apresP2.statutReglement());

        try (var cn = connexion()) {
            assertEquals(850, scalaire(cn,
                    "SELECT total_paye FROM situation_financiere WHERE id = ?", factureValidee.situationFinanciereId()));
            assertEquals(0, scalaire(cn,
                    "SELECT credit FROM situation_financiere WHERE id = ?", factureValidee.situationFinanciereId()));
            assertEquals(2, scalaire(cn,
                    "SELECT COUNT(*) FROM revenu WHERE paiement_id IN (?, ?)", p1.id(), p2.id()));
        }

        var liste = paiementService().listerPaiementsFacture(factureValidee.id());
        assertEquals(2, liste.size());
        assertEquals(p1.id(), paiementService().obtenirPaiement(p1.id()).id());
    }

    @Test
    void refuseTropPercuMontantInvalideEtDoublonReference() throws Exception {
        String reference = ref();
        paiementService().enregistrerPaiement(factureValidee.id(), new BigDecimal("300.00"), "VIREMENT", reference);

        // Doublon de référence (idempotence / rejet sans double encaissement).
        assertThrows(ValidationException.class, () -> paiementService().enregistrerPaiement(
                factureValidee.id(), new BigDecimal("100.00"), "VIREMENT", reference));

        // Trop-perçu (550.01 > 550.00).
        assertThrows(ValidationException.class, () -> paiementService().enregistrerPaiement(
                factureValidee.id(), new BigDecimal("550.01"), "ESPECES", ref()));

        // Montants invalides, mode inconnu, référence vide.
        assertThrows(ValidationException.class, () -> paiementService().enregistrerPaiement(
                factureValidee.id(), BigDecimal.ZERO, "ESPECES", ref()));
        assertThrows(ValidationException.class, () -> paiementService().enregistrerPaiement(
                factureValidee.id(), new BigDecimal("-10.00"), "ESPECES", ref()));
        assertThrows(ValidationException.class, () -> paiementService().enregistrerPaiement(
                factureValidee.id(), new BigDecimal("10.001"), "ESPECES", ref()));
        assertThrows(ValidationException.class, () -> paiementService().enregistrerPaiement(
                factureValidee.id(), new BigDecimal("10.00"), "CRYPTO", ref()));
        assertThrows(ValidationException.class, () -> paiementService().enregistrerPaiement(
                factureValidee.id(), new BigDecimal("10.00"), "ESPECES", "  "));

        try (var cn = connexion()) {
            assertEquals(1, scalaire(cn, "SELECT COUNT(*) FROM paiement WHERE facture_id = ?", factureValidee.id()));
            assertEquals(300, scalaire(cn,
                    "SELECT total_paye FROM situation_financiere WHERE id = ?", factureValidee.situationFinanciereId()));
        }
    }

    @Test
    void refuseFactureNonValideeOuAbsente() throws Exception {
        assertThrows(ValidationException.class, () -> paiementService().enregistrerPaiement(
                Long.MAX_VALUE, new BigDecimal("10.00"), "ESPECES", ref()));

        factureService().annulerFacture(factureValidee.id(), "Annulation test");
        assertThrows(ValidationException.class, () -> paiementService().enregistrerPaiement(
                factureValidee.id(), new BigDecimal("10.00"), "ESPECES", ref()));
    }

    @Test
    void rollbackCompletSiErreurApresInsertionPaiement() throws Exception {
        var repoEnEchec = new JdbcPaiementRepository() {
            @Override
            public void insererRevenu(Connection cn, Revenu revenu) throws SQLException {
                throw new SQLException("Erreur simulée lors de l'insertion du revenu");
            }
        };

        assertThrows(DatabaseException.class, () -> paiementService(repoEnEchec).enregistrerPaiement(
                factureValidee.id(), new BigDecimal("200.00"), "CHEQUE", ref()));

        try (var cn = connexion()) {
            assertEquals(0, scalaire(cn, "SELECT COUNT(*) FROM paiement WHERE facture_id = ?", factureValidee.id()));
            assertEquals(0, scalaire(cn,
                    "SELECT total_paye FROM situation_financiere WHERE id = ?", factureValidee.situationFinanciereId()));
            assertEquals(850, scalaire(cn,
                    "SELECT credit FROM situation_financiere WHERE id = ?", factureValidee.situationFinanciereId()));
        }
    }

    @Test
    void refuseAccesSansSessionOuSansPermission() {
        SessionManager.getInstance().fermer();
        assertThrows(SecurityException.class, () -> paiementService().enregistrerPaiement(
                factureValidee.id(), new BigDecimal("10.00"), "ESPECES", ref()));

        ouvrirSession("SECRETAIRE", Set.of());
        assertThrows(SecurityException.class, () -> paiementService().enregistrerPaiement(
                factureValidee.id(), new BigDecimal("10.00"), "ESPECES", ref()));

        ouvrirSession("ADMIN", Set.of(Permission.GERER_CAISSE));
        assertThrows(SecurityException.class, () -> paiementService().enregistrerPaiement(
                factureValidee.id(), new BigDecimal("10.00"), "ESPECES", ref()));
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
