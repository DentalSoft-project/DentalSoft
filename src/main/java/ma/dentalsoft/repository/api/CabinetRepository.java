package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.CabinetMedical;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Contrat d'accès aux cabinets médicaux et aux associations médecin ↔ secrétaires. */
public interface CabinetRepository {

    List<CabinetMedical> listerTous(Connection cn) throws SQLException;

    Optional<CabinetMedical> trouverParId(Connection cn, Long id) throws SQLException;

    CabinetMedical inserer(Connection cn, CabinetMedical cabinet) throws SQLException;

    void modifier(Connection cn, CabinetMedical cabinet) throws SQLException;

    void affecterUtilisateurAuCabinet(Connection cn, Long utilisateurId, Long cabinetId) throws SQLException;

    /** Retourne les IDs de toutes les secrétaires actives affectées à un médecin. */
    List<Long> listerSecretairesDuMedecin(Connection cn, Long medecinId) throws SQLException;

    /** Retourne les IDs des médecins associés à une secrétaire. */
    List<Long> listerMedecinsDeLaSecretaire(Connection cn, Long secretaireId) throws SQLException;

    void associerSecretaire(Connection cn, Long medecinId, Long secretaireId, Long creePar) throws SQLException;

    void dissocierSecretaire(Connection cn, Long medecinId, Long secretaireId) throws SQLException;
}
