package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.repository.impl.jdbc_mysql.JdbcRapportRepository.RapportData;
import ma.dentalsoft.service.impl.RapportServiceImpl;

import java.util.Objects;

/** Contrôleur Swing pour l'écran Rapports & Statistiques. */
public class RapportController {

    private final RapportServiceImpl service;

    public RapportController() {
        this(new RapportServiceImpl());
    }

    public RapportController(RapportServiceImpl service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    public RapportData chargerRapport(int nbMois) {
        return service.chargerRapport(nbMois);
    }
}
