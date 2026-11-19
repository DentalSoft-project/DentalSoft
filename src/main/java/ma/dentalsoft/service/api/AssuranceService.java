package ma.dentalsoft.service.api;

import ma.dentalsoft.domain.Assurance;
import java.util.List;

public interface AssuranceService {
    List<Assurance> lister();
    void ajouter(Assurance assurance, Long userId);
    void modifier(Assurance assurance, Long userId);
    void supprimer(Long id, Long userId);
}