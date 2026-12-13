package ma.dentalsoft.ui.views;

import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Secretaire;
import ma.dentalsoft.dto.ApercuFactureDTO;
import ma.dentalsoft.dto.ChargeDTO;
import ma.dentalsoft.dto.ConsultationMontantsDTO;
import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.LigneFactureDTO;
import ma.dentalsoft.dto.NotificationDTO;
import ma.dentalsoft.dto.PaiementDTO;
import ma.dentalsoft.dto.SituationFinanciereDTO;
import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.service.api.ChargeService;
import ma.dentalsoft.service.api.FactureService;
import ma.dentalsoft.service.api.NotificationService;
import ma.dentalsoft.service.api.PaiementService;
import ma.dentalsoft.service.api.SituationFinanciereService;
import ma.dentalsoft.service.api.StatistiqueService;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.ui.controllers.CaisseController;
import ma.dentalsoft.ui.controllers.ChargeController;
import ma.dentalsoft.ui.controllers.NotificationController;
import ma.dentalsoft.ui.controllers.SituationFinanciereController;
import ma.dentalsoft.ui.controllers.StatistiqueController;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests Swing M6 sans base de données : construction sur l'EDT et onglets par rôle. */
class M6PanelsSwingTest {

    private final SessionManager session = SessionManager.getInstance();

    @AfterEach
    void fermerSession() {
        session.fermer();
    }

    @Test
    void instancieLesCinqNouveauxEcransM6SurEdt() throws Exception {
        ouvrirSessionMedecin();
        var factureService = creerFactureServiceStub();
        var paiementService = creerPaiementServiceStub();
        var statService = creerStatistiqueServiceStub();
        var caisseController = new CaisseController(factureService, paiementService, statService);
        var sfController = new SituationFinanciereController(creerSfServiceStub());
        var chargeController = new ChargeController(creerChargeServiceStub());
        var statController = new StatistiqueController(statService);
        var notifController = new NotificationController(creerNotificationServiceStub());

        SwingUtilities.invokeAndWait(() -> {
            assertNotNull(new PaiementPanel(caisseController));
            assertNotNull(new SituationFinancierePanel(sfController, session));
            assertNotNull(new CaissePanel(caisseController));
            assertNotNull(new ChargePanel(chargeController));
            assertNotNull(new DashboardPanel(session, statController, notifController));
        });
    }

    @Test
    void mainPanelExposeCinqOngletsCaissePourMedecinEtQuatrePourSecretaire() throws Exception {
        ouvrirSessionMedecin();
        SwingUtilities.invokeAndWait(() -> {
            MainPanel panelMedecin = new MainPanel(session, () -> {}, null, null, null);
            panelMedecin.naviguerVers("CAISSE");
            JTabbedPane ongletsMedecin = trouverTabbedPane(panelMedecin);
            assertNotNull(ongletsMedecin);
            assertEquals(5, ongletsMedecin.getTabCount());
            assertEquals("Charges", ongletsMedecin.getTitleAt(4));
        });

        session.fermer();
        ouvrirSessionSecretaire();
        SwingUtilities.invokeAndWait(() -> {
            MainPanel panelSecretaire = new MainPanel(session, () -> {}, null, null, null);
            panelSecretaire.naviguerVers("CAISSE");
            JTabbedPane ongletsSecretaire = trouverTabbedPane(panelSecretaire);
            assertNotNull(ongletsSecretaire);
            assertEquals(4, ongletsSecretaire.getTabCount());
            assertTrue(ongletsSecretaire.indexOfTab("Charges") < 0);
        });
    }

    private void ouvrirSessionMedecin() {
        Role role = new Role(2L, Role.MEDECIN, "Médecin", Set.of(
                Permission.DASHBOARD_CONSULTER,
                Permission.CAISSE_CONSULTER));
        session.ouvrir(new Medecin(2L, "Alami", "Karim", "dr.alami", "hash", true, role, "Généraliste"));
    }

    private void ouvrirSessionSecretaire() {
        Role role = new Role(3L, Role.SECRETAIRE, "Secrétaire", Set.of(
                Permission.DASHBOARD_CONSULTER,
                Permission.CAISSE_CONSULTER));
        session.ouvrir(new Secretaire(3L, "Bennani", "Salma", "secretaire", "hash", true, role, "CNSS-001", 0.0));
    }

    private static JTabbedPane trouverTabbedPane(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JTabbedPane tp) {
                return tp;
            }
            if (c instanceof Container child) {
                JTabbedPane found = trouverTabbedPane(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static FactureService creerFactureServiceStub() {
        FactureDTO sample = new FactureDTO(1L, 10L, 1L, "FAC-2026-001", LocalDateTime.now(),
                new BigDecimal("850.00"), "VALIDEE", null,
                new BigDecimal("300.00"), new BigDecimal("550.00"), "PARTIELLEMENT_PAYEE");
        return new FactureService() {
            @Override public ApercuFactureDTO previsualiserFacture(Long id) { return null; }
            @Override public FactureDTO genererBrouillon(Long id, String num) { return sample; }
            @Override public FactureDTO genererBrouillonDepuisConsultation(ConsultationMontantsDTO c, String n) { return sample; }
            @Override public FactureDTO validerFacture(Long id) { return sample; }
            @Override public FactureDTO annulerFacture(Long id, String motif) { return sample; }
            @Override public FactureDTO obtenirFacture(Long id) { return sample; }
            @Override public FactureDTO obtenirFactureParConsultation(Long id) { return sample; }
            @Override public List<FactureDTO> listerFactures() { return List.of(sample); }
            @Override public List<LigneFactureDTO> listerLignesFacture(Long id) { return List.of(); }
        };
    }

    private static PaiementService creerPaiementServiceStub() {
        PaiementDTO sample = new PaiementDTO(1L, 1L, 2L, "ref-1", LocalDateTime.now(),
                new BigDecimal("300.00"), "ESPECES");
        return new PaiementService() {
            @Override public PaiementDTO enregistrerPaiement(Long f, BigDecimal m, String mode, String ref) { return sample; }
            @Override public PaiementDTO obtenirPaiement(Long id) { return sample; }
            @Override public List<PaiementDTO> listerPaiementsFacture(Long id) { return List.of(sample); }
        };
    }

    private static SituationFinanciereService creerSfServiceStub() {
        SituationFinanciereDTO sample = new SituationFinanciereDTO(1L, 1L,
                new BigDecimal("850.00"), new BigDecimal("300.00"), new BigDecimal("550.00"), "EN_COURS", "NON");
        return new SituationFinanciereService() {
            @Override public SituationFinanciereDTO obtenirParDossier(Long id) { return sample; }
            @Override public List<SituationFinanciereDTO> listerSituationsFinancieres() { return List.of(sample); }
            @Override public SituationFinanciereDTO reinitialiserSituationFinanciere(Long id) { return sample; }
        };
    }

    private static ChargeService creerChargeServiceStub() {
        ChargeDTO sample = new ChargeDTO(1L, 1L, 2L, "Consommables", "Gants",
                new BigDecimal("200.00"), LocalDateTime.now());
        return new ChargeService() {
            @Override public ChargeDTO enregistrerCharge(String t, String d, BigDecimal m, LocalDateTime dt) { return sample; }
            @Override public ChargeDTO obtenirCharge(Long id) { return sample; }
            @Override public List<ChargeDTO> listerToutesCharges() { return List.of(sample); }
            @Override public List<ChargeDTO> listerChargesParPeriode(LocalDate d1, LocalDate d2) { return List.of(sample); }
            @Override public BigDecimal calculerTotalCharges(LocalDate d1, LocalDate d2) { return new BigDecimal("200.00"); }
        };
    }

    private static StatistiqueService creerStatistiqueServiceStub() {
        StatistiqueDTO sample = new StatistiqueDTO(LocalDate.now(), LocalDate.now(),
                new BigDecimal("850.00"), new BigDecimal("200.00"), new BigDecimal("650.00"),
                1L, new BigDecimal("550.00"), 3L, 1L);
        return new StatistiqueService() {
            @Override public StatistiqueDTO obtenirStatistiques(LocalDate d1, LocalDate d2) { return sample; }
            @Override public StatistiqueDTO obtenirTableauDeBordDuJour() { return sample; }
        };
    }

    private static NotificationService creerNotificationServiceStub() {
        NotificationDTO sample = new NotificationDTO(1L, 2L, "Rappel", "Facture à encaisser",
                "FACTURATION", "NORMALE", LocalDateTime.now(), null);
        return new NotificationService() {
            @Override public List<NotificationDTO> listerMesNotifications(boolean nonLues) { return List.of(sample); }
            @Override public NotificationDTO marquerCommeLue(Long id) { return sample; }
        };
    }
}
