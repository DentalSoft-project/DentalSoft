package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.OrdonnanceDTO;
import ma.dentalsoft.dto.OrdonnanceDemandeDTO;
import ma.dentalsoft.dto.PrescriptionSaisieDTO;
import ma.dentalsoft.service.OrdonnanceService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M5 : création, consultation, modification et annulation d'ordonnances. */
public class OrdonnanceController {

    private final OrdonnanceService service;

    public OrdonnanceController() {
        this(new OrdonnanceService());
    }

    public OrdonnanceController(OrdonnanceService service) {
        this.service = Objects.requireNonNull(service, "service est obligatoire");
    }

    public OrdonnanceDTO creer(OrdonnanceDemandeDTO demande) throws SQLException {
        return service.creer(demande);
    }

    public OrdonnanceDTO trouverParId(long ordonnanceId) throws SQLException {
        return service.trouverParId(ordonnanceId);
    }

    public List<OrdonnanceDTO> listerParDossier(long dossierId) throws SQLException {
        return service.listerParDossier(dossierId);
    }

    public List<OrdonnanceDTO> listerParConsultation(long consultationId) throws SQLException {
        return service.listerParConsultation(consultationId);
    }

    public OrdonnanceDTO modifier(long ordonnanceId, LocalDate dateOrdonnance, List<PrescriptionSaisieDTO> lignes)
            throws SQLException {
        return service.modifier(ordonnanceId, dateOrdonnance, lignes);
    }

    public OrdonnanceDTO annuler(long ordonnanceId, String motif) throws SQLException {
        return service.annuler(ordonnanceId, motif);
    }
}
