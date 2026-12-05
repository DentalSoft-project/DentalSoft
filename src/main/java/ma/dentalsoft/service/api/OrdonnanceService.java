package ma.dentalsoft.service.api;

import ma.dentalsoft.dto.OrdonnanceDTO;
import ma.dentalsoft.dto.OrdonnanceDemandeDTO;
import ma.dentalsoft.dto.PrescriptionSaisieDTO;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public interface OrdonnanceService {
    OrdonnanceDTO creer(OrdonnanceDemandeDTO demande) throws SQLException;

    OrdonnanceDTO trouverParId(long ordonnanceId) throws SQLException;

    List<OrdonnanceDTO> listerParDossier(long dossierId) throws SQLException;

    List<OrdonnanceDTO> listerParConsultation(long consultationId) throws SQLException;

    OrdonnanceDTO modifier(long ordonnanceId, LocalDate dateOrdonnance,
                           List<PrescriptionSaisieDTO> lignes) throws SQLException;

    OrdonnanceDTO annuler(long ordonnanceId, String motif) throws SQLException;
}
