package ma.dentalsoft.ui.views;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import javax.swing.SwingUtilities;
import ma.dentalsoft.domain.Assurance;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Patient;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.RendezVous;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.dto.ApercuFactureDTO;
import ma.dentalsoft.dto.AssuranceDTO;
import ma.dentalsoft.dto.ConsultationMontantsDTO;
import ma.dentalsoft.dto.CreneauDisponibleDTO;
import ma.dentalsoft.dto.FactureDTO;
import ma.dentalsoft.dto.JourIndisponibleDTO;
import ma.dentalsoft.dto.LigneFactureDTO;
import ma.dentalsoft.dto.MedecinOptionDTO;
import ma.dentalsoft.dto.NotificationDTO;
import ma.dentalsoft.dto.PageResultatDTO;
import ma.dentalsoft.dto.PaiementDTO;
import ma.dentalsoft.dto.PatientDossierDTO;
import ma.dentalsoft.dto.PatientRow;
import ma.dentalsoft.dto.RendezVousRow;
import ma.dentalsoft.dto.StatistiqueDTO;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.service.api.AssuranceService;
import ma.dentalsoft.service.api.FactureService;
import ma.dentalsoft.service.api.NotificationService;
import ma.dentalsoft.service.api.PaiementService;
import ma.dentalsoft.service.api.PatientService;
import ma.dentalsoft.service.api.RendezVousService;
import ma.dentalsoft.service.api.StatistiqueService;
import ma.dentalsoft.ui.controllers.AgendaController;
import ma.dentalsoft.ui.controllers.CaisseController;
import ma.dentalsoft.ui.controllers.FactureController;
import ma.dentalsoft.ui.controllers.IndisponibiliteController;
import ma.dentalsoft.ui.controllers.NotificationController;
import ma.dentalsoft.ui.controllers.PatientController;
import ma.dentalsoft.ui.controllers.RendezVousController;
import ma.dentalsoft.ui.controllers.StatistiqueController;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MainPanelTest {

    private final SessionManager session = SessionManager.getInstance();

    @AfterEach
    void fermerSession() {
        session.fermer();
    }

    @Test
    void construitLeMenuDuMedecinEtNavigueVersUneEntreeAutorisee() throws Exception {
        Role role = new Role(2L, Role.MEDECIN, "Médecin", Set.of(
                Permission.DASHBOARD_CONSULTER,
                Permission.PATIENTS_CONSULTER,
                Permission.RDV_CONSULTER,
                Permission.AGENDA_CONSULTER,
                Permission.CAISSE_CONSULTER,
                Permission.DOSSIER_CLINIQUE_CONSULTER,
                Permission.CONSULTATIONS_CONSULTER,
                Permission.ORDONNANCES_CONSULTER,
                Permission.CERTIFICATS_CONSULTER));
        session.ouvrir(new Medecin(
                2L, "Test", "Médecin", "medecin-test", "hash", true, role, "Orthodontie"));
        PatientController patientController = creerPatientController();
        RendezVousService rdvService = creerRendezVousService();
        RendezVousController rdvController = new RendezVousController(rdvService);
        AgendaController agendaController = new AgendaController(rdvService);
        IndisponibiliteController indispoController = new IndisponibiliteController(rdvService);
        FactureService factureService = creerFactureService();
        PaiementService paiementService = creerPaiementService();
        StatistiqueService statistiqueService = creerStatistiqueService();
        NotificationService notificationService = creerNotificationService();
        FactureController factureController = new FactureController(factureService);
        CaisseController caisseController = new CaisseController(
                factureService, paiementService, statistiqueService);
        StatistiqueController statistiqueController = new StatistiqueController(statistiqueService);
        NotificationController notificationController = new NotificationController(notificationService);

        SwingUtilities.invokeAndWait(() -> {
            MainPanel panel = new MainPanel(
                    session, () -> { }, null, null, null,
                    patientController, rdvController, agendaController, indispoController,
                    factureController, caisseController, statistiqueController, notificationController);
            // Agenda est désormais la page de départ (§2)
            assertEquals("AGENDA", panel.getPageCourante());

            panel.naviguerVers("PATIENTS");
            assertEquals("PATIENTS", panel.getPageCourante());

            panel.naviguerVers("FILE_ATTENTE");
            assertEquals("FILE_ATTENTE", panel.getPageCourante());

            panel.naviguerVers("SITUATION_FINANCIERE");
            assertEquals("SITUATION_FINANCIERE", panel.getPageCourante());

            panel.naviguerVers("CAISSE");
            assertEquals("CAISSE", panel.getPageCourante());

            panel.naviguerVers("ACCUEIL");
            assertEquals("ACCUEIL", panel.getPageCourante());

            panel.naviguerVers("DOSSIER_CLINIQUE");
            assertEquals("DOSSIER_CLINIQUE", panel.getPageCourante());

            // CONSULTATIONS n'est plus dans la barre latérale (§2 : dans le dossier médical)
            panel.naviguerVers("CONSULTATIONS");
            assertEquals("DOSSIER_CLINIQUE", panel.getPageCourante());

            panel.naviguerVers("APROPOS");
            assertEquals("APROPOS", panel.getPageCourante());
        });
    }

    private PatientController creerPatientController() {
        PatientService patientService = new PatientService() {
            @Override
            public Patient creerPatient(Patient patient, Long utilisateurId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public List<PatientRow> rechercher(String motCle) {
                return List.of();
            }

            @Override
            public PageResultatDTO<PatientRow> rechercherPaginer(
                    String motCle, int page, int taillePage) {
                return new PageResultatDTO<>(List.of(), 0, page, taillePage);
            }
        };
        AssuranceService assuranceService = new AssuranceService() {
            @Override
            public List<AssuranceDTO> listerAssurances() {
                return List.of();
            }

            @Override
            public List<Assurance> lister() {
                return List.of();
            }

            @Override
            public void ajouter(Assurance assurance, Long userId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void modifier(Assurance assurance, Long userId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void supprimer(Long id, Long userId) {
                throw new UnsupportedOperationException();
            }
        };
        return new PatientController(patientService, assuranceService, session);
    }

    private RendezVousService creerRendezVousService() {
        return new RendezVousService() {
            @Override
            public RendezVous planifier(RendezVous rdv, Long utilisateurId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public List<RendezVousRow> getRendezVousParPeriode(
                    Long medecinId, LocalDate dateDebut, LocalDate dateFin) {
                return List.of();
            }

            @Override
            public List<RendezVousRow> getRendezVousParPatient(Long dossierId) {
                return List.of();
            }

            @Override
            public void changerStatut(Long rdvId, String nouveauStatut) {
            }

            @Override
            public void marquerArrivee(Long rdvId) {
            }

            @Override
            public boolean estJourIndisponible(Long medecinId, LocalDate dateJour) {
                return false;
            }

            @Override
            public List<LocalDate> getJoursIndisponibles(Long medecinId, int annee, int mois) {
                return List.of();
            }

            @Override
            public List<JourIndisponibleDTO> getJoursIndisponiblesDetails(
                    Long medecinId, int annee, int mois) {
                return List.of();
            }

            @Override
            public RendezVous deplacerRendezVous(
                    Long rdvId, LocalDateTime nouveauDebut, LocalDateTime nouvelleFin) {
                throw new UnsupportedOperationException();
            }

            @Override
            public List<CreneauDisponibleDTO> getCreneauxDisponibles(Long medecinId, LocalDate date) {
                return List.of();
            }

            @Override
            public void ajouterJourIndisponible(Long medecinId, LocalDate dateJour, String motif) {
            }

            @Override
            public void supprimerJourIndisponible(Long jourIndisponibleId) {
            }

            @Override
            public List<MedecinOptionDTO> listerMedecinsActifs() {
                return List.of();
            }

            @Override
            public List<PatientDossierDTO> listerPatientsAvecDossier() {
                return List.of();
            }
        };
    }

    private FactureService creerFactureService() {
        return new FactureService() {
            @Override
            public ApercuFactureDTO previsualiserFacture(Long consultationId) {
                return new ApercuFactureDTO(consultationId, BigDecimal.ZERO);
            }

            @Override
            public FactureDTO genererBrouillon(Long consultationId, String numero) {
                throw new UnsupportedOperationException();
            }

            @Override
            public FactureDTO genererBrouillonDepuisConsultation(
                    ConsultationMontantsDTO consultation, String numero) {
                throw new UnsupportedOperationException();
            }

            @Override
            public FactureDTO validerFacture(Long factureId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public FactureDTO annulerFacture(Long factureId, String motifAnnulation) {
                throw new UnsupportedOperationException();
            }

            @Override
            public FactureDTO obtenirFacture(Long factureId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public FactureDTO obtenirFactureParConsultation(Long consultationId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public List<FactureDTO> listerFactures() {
                return List.of();
            }

            @Override
            public List<LigneFactureDTO> listerLignesFacture(Long factureId) {
                return List.of();
            }
        };
    }

    private PaiementService creerPaiementService() {
        return new PaiementService() {
            @Override
            public PaiementDTO enregistrerPaiement(
                    Long factureId, BigDecimal montant, String mode, String reference) {
                throw new UnsupportedOperationException();
            }

            @Override
            public PaiementDTO obtenirPaiement(Long paiementId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public List<PaiementDTO> listerPaiementsFacture(Long factureId) {
                return List.of();
            }
        };
    }

    private StatistiqueService creerStatistiqueService() {
        return new StatistiqueService() {
            @Override
            public StatistiqueDTO obtenirStatistiques(LocalDate dateDebut, LocalDate dateFin) {
                return new StatistiqueDTO(
                        dateDebut, dateFin,
                        BigDecimal.ZERO,
                        0L, BigDecimal.ZERO, 0L, 0L);
            }

            @Override
            public StatistiqueDTO obtenirTableauDeBordDuJour() {
                LocalDate today = LocalDate.now();
                return obtenirStatistiques(today, today);
            }
        };
    }

    private NotificationService creerNotificationService() {
        return new NotificationService() {
            @Override
            public List<NotificationDTO> listerMesNotifications(boolean nonLuesSeulement) {
                return List.of();
            }

            @Override
            public NotificationDTO marquerCommeLue(Long notificationId) {
                throw new UnsupportedOperationException();
            }
        };
    }
}
