package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Medicament;
import java.util.List;
import java.util.Optional;

public interface MedicamentRepository {
    Optional<Medicament> findById(Long id);
    List<Medicament> findAll();
    void save(Medicament medicament);
    void update(Medicament medicament);
    void delete(Long id);
}