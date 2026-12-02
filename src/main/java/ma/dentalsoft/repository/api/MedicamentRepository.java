package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Medicament;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface MedicamentRepository {
    List<Medicament> lister(Connection connection, boolean actifsSeulement) throws SQLException;

    Optional<Medicament> trouverParId(Connection connection, long medicamentId) throws SQLException;

    boolean existeEquivalent(
            Connection connection, String nom, String forme, String dosage, Long idExclu
    ) throws SQLException;

    Medicament inserer(Connection connection, Medicament medicament) throws SQLException;

    Medicament modifier(Connection connection, Medicament medicament) throws SQLException;

    Medicament changerDisponibilite(Connection connection, long medicamentId, boolean actif)
            throws SQLException;
}
