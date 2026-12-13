package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.DossierMedical;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.repository.api.DossierMedicalRepository;
import ma.dentalsoft.service.api.DossierMedicalService;
import ma.dentalsoft.session.SessionManager;

import java.sql.Connection;
import java.sql.SQLException;

public class DossierMedicalServiceImpl implements DossierMedicalService {

    private final DossierMedicalRepository repository;

    public DossierMedicalServiceImpl(DossierMedicalRepository repository) {
        this.repository = repository;
    }

    @Override
    public DossierMedical trouverParPatientId(Long patientId) throws DentalSoftException {
        verifierDroitMedecin();
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            return repository.trouverParPatientId(cn, patientId)
                    .orElseThrow(() -> new DentalSoftException("Aucun dossier médical trouvé."));
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors de la lecture du dossier médical.", e);
        }
    }

    @Override
    public void modifierObservations(Long dossierId, String observations) throws DentalSoftException {
        verifierDroitMedecin();
        try (Connection cn = JdbcConnectionFactory.getConnection()) {
            repository.mettreAJourObservations(cn, dossierId, observations);
        } catch (SQLException e) {
            throw new DatabaseException("Erreur lors de la sauvegarde du dossier.", e);
        }
    }

    private void verifierDroitMedecin() throws DentalSoftException {
        if (!SessionManager.getInstance().aLeRole("MEDECIN")) {
            throw new DentalSoftException("Accès refusé : Seul un médecin peut gérer le dossier médical.");
        }
    }
}