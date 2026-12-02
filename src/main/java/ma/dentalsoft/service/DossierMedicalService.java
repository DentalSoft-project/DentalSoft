package ma.dentalsoft.service;

import ma.dentalsoft.config.TransactionManager;
import ma.dentalsoft.domain.DossierMedical;
import ma.dentalsoft.repository.api.DossierMedicalRepository;
import ma.dentalsoft.security.SessionManager;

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
        if (!SessionManager.hasAccess("MEDECIN") && !SessionManager.hasAccess("ADMIN")) {
            throw new SecurityException("Seul un médecin ou un administrateur peut créer un dossier.");
        }
        if (dossier == null || dossier.getPatientId() == null) {
            throw new IllegalArgumentException("Le patient du dossier médical est obligatoire.");
        }
        return transactions.execute(connection -> repository.inserer(connection, dossier));
    }

    public DossierMedical enregistrerNotes(long dossierId, long patientId, String notes, Long utilisateurId)
            throws SQLException {
        if (!SessionManager.hasAccess("MEDECIN")) {
            throw new SecurityException("Seules les notes confidentielles du médecin peuvent être modifiées.");
        }
        if (dossierId <= 0) {
            throw new IllegalArgumentException("Identifiant du dossier invalide.");
        }

        DossierMedical dossier = new DossierMedical(patientId, notes);
        dossier.setId(dossierId);
        dossier.setModifiePar(utilisateurId);
        return transactions.execute(connection -> repository.mettreAJour(connection, dossier));
    }

    public Optional<DossierMedical> trouverParPatient(long patientId) throws SQLException {
        if (!SessionManager.hasAccess("MEDECIN")) {
            throw new SecurityException("Accès refusé : le dossier médical est réservé au médecin.");
        }
        return transactions.execute(connection -> repository.trouverParPatientId(connection, patientId));
    }
}
