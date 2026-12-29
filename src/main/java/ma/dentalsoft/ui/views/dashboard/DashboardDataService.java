package ma.dentalsoft.ui.views.dashboard;

import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcDashboardRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Modèles de présentation et façade sans SQL pour les 3 tableaux de bord.
 * Toutes les requêtes JDBC sont isolées dans {@link JdbcDashboardRepository} (DoD §9).
 */
public final class DashboardDataService {

    private final JdbcDashboardRepository repository;

    public DashboardDataService() {
        this(new JdbcDashboardRepository());
    }

    public DashboardDataService(JdbcDashboardRepository repository) {
        this.repository = repository;
    }

    public record ActiviteItem(String titre, String sousTitre, String tempsRelatif, String categorie) {}

    public record RdvItem(
            long id,
            String heure,
            LocalDateTime debut,
            String nomPatient,
            String motif,
            String statut
    ) {}

    public record PatientRecentItem(
            long id,
            String nomComplet,
            int age,
            String derniereVisite,
            String tag
    ) {}

    public record CabinetStatsItem(
            long id,
            String nom,
            long sessionsActives,
            long nbSecretaires,
            long nbMedecins,
            long nbPatients,
            java.math.BigDecimal chiffreAffaires
    ) {}

    public record AdminDashboardData(
            long patientsInscrits,
            long rdvCeMois,
            long medecinsActifs,
            long consultationsCeMois,
            String trendPatients,
            String trendRdv,
            String trendMedecins,
            String trendConsultations,
            List<String> moisLabels,
            List<Integer> seriePatients,
            List<Integer> serieRdv,
            List<Integer> serieConsultations,
            List<ActiviteItem> activitesRecentes,
            long nbAdmins,
            long nbMedecins,
            long nbSecretaires,
            boolean dbEnLigne,
            String derniereSauvegarde,
            List<CabinetStatsItem> statsParCabinet
    ) {}

    public record MedecinDashboardData(
            long patientsEnregistres,
            long consultationsAujourdhui,
            long rdvAVenir,
            long ordonnancesEmises,
            String trendPatients,
            String trendConsultations,
            String trendRdv,
            String trendOrdonnances,
            List<String> joursLabels,
            List<Integer> activiteMois,
            List<RdvItem> prochainsRdv,
            List<PatientRecentItem> patientsRecents,
            Map<String, Integer> repartitionConsultations,
            long patientsEnAttente,
            long actesRealises,
            java.math.BigDecimal recetteJour,
            java.math.BigDecimal recetteSemaine,
            java.math.BigDecimal recetteMois
    ) {}

    public record SecretaireDashboardData(
            long rdvAujourdhui,
            long patientsEnregistres,
            long consultationsDuJour,
            long ordonnancesAPreparer,
            String trendRdv,
            String trendPatients,
            String trendConsultations,
            LocalDate debutSemaine,
            List<RdvItem> rdvSemaine,
            List<RdvItem> prochainsRdv,
            List<PatientRecentItem> derniersPatients,
            long patientsEnAttente,
            long facturesImprimees,
            long rdvCrees,
            long consultationsCloturees,
            String heuresTravail
    ) {}

    public AdminDashboardData chargerAdmin(int nbMois) {
        return repository.chargerAdmin(nbMois);
    }

    public MedecinDashboardData chargerMedecin(Long medecinId) {
        return repository.chargerMedecin(medecinId);
    }

    public SecretaireDashboardData chargerSecretaire() {
        return repository.chargerSecretaire();
    }
}
