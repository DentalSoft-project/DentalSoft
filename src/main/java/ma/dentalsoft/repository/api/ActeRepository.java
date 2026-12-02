package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Acte;
import java.util.List;
import java.util.Optional;

public interface ActeRepository {
    Optional<Acte> findById(Long id);
    List<Acte> findAll();
    void save(Acte acte);
    void update(Acte acte);
    /** @throws IllegalStateException si l'acte est utilisé par une intervention (clé étrangère). */
    void delete(Long id);
}