package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Antecedent;
import java.util.List;
import java.util.Optional;

public interface AntecedentRepository {
    Optional<Antecedent> findById(Long id);
    List<Antecedent> findAll();
    void save(Antecedent antecedent);
    void update(Antecedent antecedent);
    void delete(Long id);
}