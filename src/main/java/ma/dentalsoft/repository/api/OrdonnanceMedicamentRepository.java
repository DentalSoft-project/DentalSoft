package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.OrdonnanceMedicament;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface OrdonnanceMedicamentRepository {
    List<OrdonnanceMedicament> lister(Connection connection, boolean actifsSeulement) throws SQLException;

    Optional<OrdonnanceMedicament> trouverParId(Connection connection, long medicamentId) throws SQLException;

    boolean existeEquivalent(
            Connection connection, String nom, String forme, String dosage, Long idExclu
    ) throws SQLException;

    OrdonnanceMedicament inserer(Connection connection, OrdonnanceMedicament medicament) throws SQLException;

    OrdonnanceMedicament modifier(Connection connection, OrdonnanceMedicament medicament) throws SQLException;

    OrdonnanceMedicament changerDisponibilite(Connection connection, long medicamentId, boolean actif)
            throws SQLException;
}
