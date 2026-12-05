package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Assurance;
import ma.dentalsoft.dto.AssuranceDTO;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface AssuranceRepository {
    List<AssuranceDTO> listerToutes(Connection connection) throws SQLException;

    Optional<Assurance> findById(Long id);

    List<Assurance> findAll();

    void save(Assurance assurance);

    void update(Assurance assurance);

    void delete(Long id);
}
