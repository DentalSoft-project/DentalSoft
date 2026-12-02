package ma.dentalsoft.service.api;

import ma.dentalsoft.domain.Assurance;
import ma.dentalsoft.dto.AssuranceDTO;
import ma.dentalsoft.exceptions.DentalSoftException;

import java.util.List;

public interface AssuranceService {
    List<AssuranceDTO> listerAssurances() throws DentalSoftException;

    List<Assurance> lister();

    void ajouter(Assurance assurance, Long userId);

    void modifier(Assurance assurance, Long userId);

    void supprimer(Long id, Long userId);
}
