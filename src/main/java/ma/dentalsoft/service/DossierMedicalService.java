package ma.dentalsoft.service;

import ma.dentalsoft.config.TransactionManager;
import ma.dentalsoft.domain.DossierMedical;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.repository.api.DossierMedicalRepository;
import ma.dentalsoft.session.SessionManager;

import java.sql.SQLException;
import java.util.Optional;

public class DossierMedicalService {
    private final DossierMedicalRepository repository;
    private final TransactionManager transactions;

    public DossierMedicalService(DossierMedicalRepository repository, TransactionManager transactions) {
        this.repository = repository;
        this.transactions = transactions;
    }

    public DossierMedical creer(DossierMedical dossier) throws SQLException {
        SessionManager.getInstance().exiger(Permission.DOSSIER_CLINIQUE_CREER);
        if (dossier == null || dossier.getPatientId() == null) {
            throw new IllegalArgumentException("Le patient du dossier médical est obligatoire.");
        }
        return transactions.execute(connection -> repository.inserer(connection, dossier));
    }

    public DossierMedical enregistrerNotes(long dossierId, long patientId, String notes, Long utilisateurId)
            throws SQLException {
        SessionManager.getInstance().exiger(Permission.DOSSIER_CLINIQUE_MODIFIER);
        if (dossierId <= 0) {
            throw new IllegalArgumentException("Identifiant du dossier invalide.");
        }

        DossierMedical dossier = new DossierMedical(patientId, notes);
        dossier.setId(dossierId);
        dossier.setModifiePar(utilisateurId);
        return transactions.execute(connection -> repository.mettreAJour(connection, dossier));
    }

    public Optional<DossierMedical> trouverParPatient(long patientId) throws SQLException {
        SessionManager.getInstance().exiger(Permission.DOSSIER_CLINIQUE_CONSULTER);
        return transactions.execute(connection -> repository.trouverParPatientId(connection, patientId));
    }

    /**
     * Retourne uniquement l'identifiant du dossier médical d'un patient (sans notes cliniques),
     * afin de permettre à la secrétaire d'afficher les rendez-vous et la situation financière
     * dans le respect de la confidentialité clinique (RG-02).
     */
    public Optional<Long> trouverIdentifiantParPatient(long patientId) throws SQLException {
        SessionManager session = SessionManager.getInstance();
        if (!session.peut(Permission.DOSSIER_CLINIQUE_CONSULTER)
                && !session.peut(Permission.PATIENTS_CONSULTER)
                && !session.peut(Permission.RDV_CONSULTER)
                && !session.peut(Permission.CAISSE_CONSULTER)) {
            session.exiger(Permission.PATIENTS_CONSULTER);
        }
        return transactions.execute(connection -> repository.trouverParPatientId(connection, patientId)
                .map(DossierMedical::getId));
    }

    public Optional<Long> trouverPatientIdParDossier(long dossierId) throws SQLException {
        SessionManager.getInstance().exiger(Permission.DOSSIER_CLINIQUE_CONSULTER);
        return transactions.execute(connection -> repository.trouverPatientIdParDossierId(connection, dossierId));
    }
}
