package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Assurance;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.dto.AssuranceDTO;
import ma.dentalsoft.exceptions.DatabaseException;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.repository.api.AssuranceRepository;
import ma.dentalsoft.service.api.AssuranceService;
import ma.dentalsoft.service.api.JournalAuditService;
import ma.dentalsoft.session.SessionManager;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class AssuranceServiceImpl implements AssuranceService {
    private static final String RESSOURCE = "Assurance";

    private final AssuranceRepository repository;
    private final JournalAuditService audit;

    public AssuranceServiceImpl(AssuranceRepository repository) {
        this(repository, null);
    }

    public AssuranceServiceImpl(AssuranceRepository repository, JournalAuditService audit) {
        this.repository = repository;
        this.audit = audit;
    }

    @Override
    public List<AssuranceDTO> listerAssurances() throws DentalSoftException {
        if (!SessionManager.getInstance().peut(Permission.PATIENTS_CONSULTER)) {
            throw new DentalSoftException("Cette action n'est pas autorisée pour votre rôle.");
        }
        try (Connection connection = JdbcConnectionFactory.getConnection()) {
            return repository.listerToutes(connection);
        } catch (SQLException ex) {
            throw new DatabaseException("Lecture des assurances impossible.", ex);
        }
    }

    @Override
    public List<Assurance> lister() {
        return repository.findAll();
    }

    @Override
    public void ajouter(Assurance assurance, Long userId) {
        valider(assurance);
        assurance.setCreePar(userId);
        repository.save(assurance);
        journaliser(userId, "CREATION", "Ajout de l'assurance : " + assurance.getLibelle());
    }

    @Override
    public void modifier(Assurance assurance, Long userId) {
        if (assurance.getId() == null) {
            throw new IllegalArgumentException("Assurance sans identifiant.");
        }
        valider(assurance);
        assurance.setModifiePar(userId);
        repository.update(assurance);
        journaliser(userId, "MODIFICATION", "Modification de l'assurance : " + assurance.getLibelle());
    }

    @Override
    public void supprimer(Long id, Long userId) {
        Assurance assurance = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Assurance introuvable (id=" + id + ")."));
        repository.delete(id);
        journaliser(userId, "SUPPRESSION", "Suppression de l'assurance : " + assurance.getLibelle());
    }

    private void journaliser(Long userId, String action, String detail) {
        if (audit == null) {
            throw new IllegalStateException("Le service d'audit est requis pour modifier les assurances.");
        }
        audit.enregistrer(userId, action, RESSOURCE, detail);
    }

    private void valider(Assurance assurance) {
        if (assurance.getLibelle() == null || assurance.getLibelle().isBlank()) {
            throw new IllegalArgumentException("Le libellé est obligatoire.");
        }
        if (assurance.getTauxRemboursement() == null
                || assurance.getTauxRemboursement().compareTo(BigDecimal.ZERO) < 0
                || assurance.getTauxRemboursement().compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException(
                    "Le taux de remboursement doit être compris entre 0 et 100.");
        }
        assurance.setLibelle(assurance.getLibelle().trim());
    }
}
