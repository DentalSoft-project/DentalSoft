package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.Patient;
import ma.dentalsoft.dto.PatientRow;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Contrat d'accès aux patients, indépendant du SGBD.
 * La connexion est fournie par le service : le DAO ne l'ouvre pas
 * et ne fait jamais de commit (la transaction appartient au service).
 */
public interface PatientRepository {

    Patient inserer(Connection cn, Patient patient) throws SQLException;

    boolean existeParCin(Connection cn, String cin) throws SQLException;

    boolean existeParIdentite(Connection cn, String nom, String prenom,
                              LocalDate dateNaissance) throws SQLException;

    List<PatientRow> rechercher(Connection cn, String motCle) throws SQLException;

    /**
     * Recherche paginée.
     */
    List<PatientRow> rechercherPaginer(Connection cn, String motCle, int limite, int offset) throws SQLException;

    /**
     * Compte le nombre total de résultats pour la pagination.
     */
    int compter(Connection cn, String motCle) throws SQLException;

    default List<PatientRow> rechercherParCabinet(Connection cn, String motCle, Long cabinetId) throws SQLException {
        return rechercher(cn, motCle);
    }

    default List<PatientRow> rechercherPaginerParCabinet(Connection cn, String motCle, Long cabinetId,
                                                         int limite, int offset) throws SQLException {
        return rechercherPaginer(cn, motCle, limite, offset);
    }

    default int compterParCabinet(Connection cn, String motCle, Long cabinetId) throws SQLException {
        return compter(cn, motCle);
    }
}