package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.OrdonnanceDTO;
import ma.dentalsoft.dto.OrdonnanceDemandeDTO;
import ma.dentalsoft.dto.PrescriptionSaisieDTO;
import ma.dentalsoft.service.OrdonnanceService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M5 : gestion des prescriptions médicamenteuses d'une ordonnance. */
public class PrescriptionController {

    private final OrdonnanceService ordonnanceService;

    public PrescriptionController() {
        this(new OrdonnanceService());
    }

    public PrescriptionController(OrdonnanceService ordonnanceService) {
        this.ordonnanceService = Objects.requireNonNull(ordonnanceService, "ordonnanceService est obligatoire");
    }

    public OrdonnanceDTO prescrire(OrdonnanceDemandeDTO demande) throws SQLException {
        return ordonnanceService.creer(demande);
    }

    public OrdonnanceDTO mettreAJourPrescriptions(
            long ordonnanceId, LocalDate dateOrdonnance, List<PrescriptionSaisieDTO> lignes) throws SQLException {
        return ordonnanceService.modifier(ordonnanceId, dateOrdonnance, lignes);
    }

    public OrdonnanceDTO consulterOrdonnance(long ordonnanceId) throws SQLException {
        return ordonnanceService.trouverParId(ordonnanceId);
    }
}
