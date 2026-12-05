package ma.dentalsoft.service.api;

import ma.dentalsoft.domain.Medicament;
import java.util.List;

public interface MedicamentService {
    List<Medicament> lister();
    void ajouter(Medicament medicament, Long userId);
    void modifier(Medicament medicament, Long userId);
    void supprimer(Long id, Long userId);
}