package ma.dentalsoft.service.api;

import ma.dentalsoft.domain.Antecedent;
import java.util.List;

public interface AntecedentService {
    List<Antecedent> lister();
    void ajouter(Antecedent antecedent, Long userId);
    void modifier(Antecedent antecedent, Long userId);
    void supprimer(Long id, Long userId);
}