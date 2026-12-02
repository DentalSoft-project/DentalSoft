package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Acte;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface ActeCatalogueRepository {
    List<Acte> listerTous() throws SQLException;

    List<Acte> listerActifs() throws SQLException;

    Optional<Acte> trouverParId(long acteId) throws SQLException;

    Acte inserer(Acte acte) throws SQLException;

    Acte modifier(Acte acte) throws SQLException;

    Acte changerDisponibilite(long acteId, boolean actif) throws SQLException;
}
