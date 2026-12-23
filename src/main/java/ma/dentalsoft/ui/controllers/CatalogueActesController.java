package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.service.CatalogueActesService;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M5 : gestion du catalogue des actes cliniques. */
public class CatalogueActesController {

    private final CatalogueActesService service;

    public CatalogueActesController() {
        this(new CatalogueActesService());
    }

    public CatalogueActesController(CatalogueActesService service) {
        this.service = Objects.requireNonNull(service, "service est obligatoire");
    }

    public CatalogueActesService getService() {
        return service;
    }

    public List<Acte> listerTous() throws SQLException {
        return service.listerTous();
    }

    public List<Acte> listerActifs() throws SQLException {
        return service.listerActifs();
    }

    public Acte ajouter(String libelle, String categorie, String description, BigDecimal prix) throws SQLException {
        return service.ajouter(libelle, categorie, description, prix);
    }

    public Acte modifier(long acteId, String libelle, String categorie, String description, BigDecimal prix)
            throws SQLException {
        return service.modifier(acteId, libelle, categorie, description, prix);
    }

    public Acte changerDisponibilite(long acteId, boolean actif) throws SQLException {
        return service.changerDisponibilite(acteId, actif);
    }
}
