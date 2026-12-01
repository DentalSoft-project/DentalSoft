package ma.dentalsoft.service;

import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.dto.ChargeDTO;
import ma.dentalsoft.dto.SituationFinanciereDTO;
import ma.dentalsoft.exceptions.ValidationException;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcChargeRepository;
import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcSituationFinanciereRepository;
import ma.dentalsoft.service.impl.ChargeServiceImpl;
import ma.dentalsoft.service.impl.SituationFinanciereServiceImpl;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Opt-in uniquement, après install.sql et seed/dev_seed.sql sur MySQL jetable.
 * -Ddentalsoft.test.jdbc.url=jdbc:mysql://127.0.0.1:PORT/dentalsoftbd
 * -Ddentalsoft.test.jdbc.disposable=true
 */
class ChargeAndSituationFinanciereJdbcIntegrationTest {
    private static String url;
    private long medecinId;
    private long secretaireId;
    private long dossierId;
    private long sfId;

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
                    VALUES ('Fictif ChargeSF', 'Test', '1999-05-10', 'F', '0600000002')
                    """);
            dossierId = inserer(cn, "INSERT INTO dossier_medical (patient_id) VALUES (?)", patientId);
            sfId = inserer(cn, """
                    INSERT INTO situation_financiere (id_dossier, total_actes, total_paye, credit)
                    VALUES (?, 850.00, 300.00, 550.00)
                    """, dossierId);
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

    private ChargeServiceImpl chargeService() {
        return new ChargeServiceImpl(new JdbcChargeRepository()) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException {
                return connexion();
            }
        };
    }

    private SituationFinanciereServiceImpl sfService() {
        return new SituationFinanciereServiceImpl(new JdbcSituationFinanciereRepository()) {
            @Override
            protected Connection ouvrirConnexion() throws SQLException {
                return connexion();
            }
        };
    }

    @Test
    void medecinEnregistreEtLitChargesParPeriodeSansToucherSf() throws Exception {
        ouvrirSession(medecinId, "MEDECIN", Set.of(Permission.GERER_CAISSE));

        LocalDateTime hier = LocalDateTime.now().minusDays(1);
        LocalDateTime aujourdhui = LocalDateTime.now();

        ChargeDTO c1 = chargeService().enregistrerCharge(
                "Consommables", "Gants et masques", new BigDecimal("200.00"), aujourdhui);
        ChargeDTO c2 = chargeService().enregistrerCharge(
                "Loyer", null, new BigDecimal("150.50"), hier);

        assertNotNull(c1.id());
        assertEquals(new BigDecimal("200.00"), c1.montant());
        assertEquals(c1.id(), chargeService().obtenirCharge(c1.id()).id());
        assertTrue(chargeService().listerToutesCharges().size() >= 2);

        LocalDate today = LocalDate.now();
        var chargesAujourdhui = chargeService().listerChargesParPeriode(today, today);
        assertTrue(chargesAujourdhui.stream().anyMatch(c -> c.id().equals(c1.id())));
        assertFalse(chargesAujourdhui.stream().anyMatch(c -> c.id().equals(c2.id())));

        BigDecimal totalAujourdhui = chargeService().calculerTotalCharges(today, today);
        assertTrue(totalAujourdhui.compareTo(new BigDecimal("200.00")) >= 0);

        // BF-32 : les charges ne modifient ni les factures ni la situation financière.
        SituationFinanciereDTO sf = sfService().obtenirParDossier(dossierId);
        assertEquals(new BigDecimal("550.00"), sf.credit());
    }

    @Test
    void refuseChargesPourSecretaireAdminOuParametresInvalides() {
        SessionManager.getInstance().fermer();
        assertThrows(SecurityException.class, () -> chargeService().enregistrerCharge(
                "Test", null, new BigDecimal("100.00"), null));

        ouvrirSession(secretaireId, "SECRETAIRE", Set.of(Permission.GERER_CAISSE));
        assertThrows(SecurityException.class, () -> chargeService().enregistrerCharge(
                "Test", null, new BigDecimal("100.00"), null));
        assertThrows(SecurityException.class, () -> chargeService().listerToutesCharges());

        ouvrirSession(medecinId, "MEDECIN", Set.of(Permission.GERER_CAISSE));
        assertThrows(ValidationException.class, () -> chargeService().enregistrerCharge(
                "   ", null, new BigDecimal("100.00"), null));
        assertThrows(ValidationException.class, () -> chargeService().enregistrerCharge(
                "Valide", null, BigDecimal.ZERO, null));
        assertThrows(ValidationException.class, () -> chargeService().enregistrerCharge(
                "Valide", null, new BigDecimal("10.001"), null));
        assertThrows(ValidationException.class, () -> chargeService().listerChargesParPeriode(
                LocalDate.now(), LocalDate.now().minusDays(1)));
    }

    @Test
    void secretaireLitSfMaisSeulMedecinReinitialiseSf() throws Exception {
        ouvrirSession(secretaireId, "SECRETAIRE", Set.of(Permission.GERER_CAISSE));
        SituationFinanciereDTO sf = sfService().obtenirParDossier(dossierId);
        assertEquals(new BigDecimal("850.00"), sf.totalActes());
        assertEquals(new BigDecimal("300.00"), sf.totalPaye());
        assertEquals(new BigDecimal("550.00"), sf.credit());
        assertFalse(sfService().listerSituationsFinancieres().isEmpty());

        assertThrows(SecurityException.class, () -> sfService().reinitialiserSituationFinanciere(sfId));

        ouvrirSession(medecinId, "MEDECIN", Set.of(Permission.GERER_CAISSE));
        SituationFinanciereDTO reset = sfService().reinitialiserSituationFinanciere(sfId);
        assertEquals(new BigDecimal("0.00"), reset.totalActes());
        assertEquals(new BigDecimal("0.00"), reset.totalPaye());
        assertEquals(new BigDecimal("0.00"), reset.credit());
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
