package ma.dentalsoft.service.api;

import ma.dentalsoft.domain.Acte;
import java.util.List;

public interface ActeService {
    List<Acte> lister();
    void ajouter(Acte acte, Long userId);
    void modifier(Acte acte, Long userId);
    void supprimer(Long id, Long userId);
}