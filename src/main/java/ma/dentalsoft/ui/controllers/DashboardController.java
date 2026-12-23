package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.ui.views.dashboard.DashboardDataService;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.AdminDashboardData;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.MedecinDashboardData;
import ma.dentalsoft.ui.views.dashboard.DashboardDataService.SecretaireDashboardData;

import java.util.Objects;

/** Contrôleur Swing des tableaux de bord adaptatifs (Administrateur, Médecin, Secrétaire). */
public class DashboardController {

    private final DashboardDataService dataService;

    public DashboardController() {
        this(new DashboardDataService());
    }

    public DashboardController(DashboardDataService dataService) {
        this.dataService = Objects.requireNonNull(dataService, "dataService est obligatoire");
    }

    public AdminDashboardData chargerDashboardAdmin(int nbMois) {
        return dataService.chargerAdmin(nbMois);
    }

    public MedecinDashboardData chargerDashboardMedecin(Long medecinId) {
        return dataService.chargerMedecin(medecinId);
    }

    public SecretaireDashboardData chargerDashboardSecretaire() {
        return dataService.chargerSecretaire();
    }
}
