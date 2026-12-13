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

    /**
     * Met à jour les informations administratives d'un patient existant.
     * Ne modifie ni l'ID, ni la date de création, ni le statut d'archivage.
     */
    void modifier(Connection cn, Patient patient) throws SQLException;

    /**
     * Archive ou désarchive un patient.
     * @param archive true pour archiver, false pour désarchiver
     */
    void changerStatutArchive(Connection cn, Long patientId, boolean archive) throws SQLException;
    boolean existeParEmail(Connection cn, String email) throws SQLException;

    java.util.Optional<Patient> trouverParId(Connection cn, Long patientId) throws SQLException;
}