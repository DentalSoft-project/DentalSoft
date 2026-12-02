package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Sauvegarde;
import java.util.List;

public interface SauvegardeRepository {
    void save(Sauvegarde sauvegarde);
    List<Sauvegarde> findAll();
}