package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Assurance;
import java.util.List;
import java.util.Optional;

public interface AssuranceRepository {
    Optional<Assurance> findById(Long id);
    List<Assurance> findAll();
    /** @throws IllegalStateException si le libellé existe déjà. */
    void save(Assurance assurance);
    void update(Assurance assurance);
    /** @throws IllegalStateException si l'assurance est référencée ailleurs. */
    void delete(Long id);
}