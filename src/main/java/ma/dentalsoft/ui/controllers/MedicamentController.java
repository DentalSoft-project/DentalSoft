package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.MedicamentDTO;
import ma.dentalsoft.dto.MedicamentSaisieDTO;
import ma.dentalsoft.service.MedicamentService;

import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M5 : gestion du catalogue des médicaments de prescription. */
public class MedicamentController {

    private final MedicamentService service;

    public MedicamentController() {
        this(new MedicamentService());
    }

    public MedicamentController(MedicamentService service) {
        this.service = Objects.requireNonNull(service, "service est obligatoire");
    }

    public List<MedicamentDTO> listerTous() throws SQLException {
        return service.listerTous();
    }

    public List<MedicamentDTO> listerActifs() throws SQLException {
        return service.listerActifs();
    }

    public MedicamentDTO trouverParId(long medicamentId) throws SQLException {
        return service.trouverParId(medicamentId);
    }

    public MedicamentDTO ajouter(MedicamentSaisieDTO saisie) throws SQLException {
        return service.ajouter(saisie);
    }

    public MedicamentDTO modifier(long medicamentId, MedicamentSaisieDTO saisie) throws SQLException {
        return service.modifier(medicamentId, saisie);
    }

    public MedicamentDTO changerDisponibilite(long medicamentId, boolean actif) throws SQLException {
        return service.changerDisponibilite(medicamentId, actif);
    }
}
