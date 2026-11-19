package ma.dentalsoft.service.impl;

import ma.dentalsoft.domain.Assurance;
import ma.dentalsoft.repository.api.AssuranceRepository;
import ma.dentalsoft.service.api.AssuranceService;
import ma.dentalsoft.service.api.JournalAuditService;

import java.math.BigDecimal;
import java.util.List;

public class AssuranceServiceImpl implements AssuranceService {

    private static final String RESSOURCE = "Assurance";

    private final AssuranceRepository repo;
    private final JournalAuditService audit;

    public AssuranceServiceImpl(AssuranceRepository repo, JournalAuditService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    @Override
    public List<Assurance> lister() {
        return repo.findAll();
    }

    @Override
    public void ajouter(Assurance a, Long userId) {
        valider(a);
        a.setCreePar(userId);
        repo.save(a);
        audit.enregistrer(userId, "CREATION", RESSOURCE, "Ajout de l'assurance : " + a.getLibelle());
    }

    @Override
    public void modifier(Assurance a, Long userId) {
        if (a.getId() == null) throw new IllegalArgumentException("Assurance sans identifiant.");
        valider(a);
        a.setModifiePar(userId);
        repo.update(a);
        audit.enregistrer(userId, "MODIFICATION", RESSOURCE, "Modification de l'assurance : " + a.getLibelle());
    }

    @Override
    public void supprimer(Long id, Long userId) {
        Assurance a = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Assurance introuvable (id=" + id + ")."));
        repo.delete(id);
        audit.enregistrer(userId, "SUPPRESSION", RESSOURCE, "Suppression de l'assurance : " + a.getLibelle());
    }

    private void valider(Assurance a) {
        if (a.getLibelle() == null || a.getLibelle().isBlank())
            throw new IllegalArgumentException("Le libellé est obligatoire.");
        if (a.getTauxRemboursement() == null
                || a.getTauxRemboursement().compareTo(BigDecimal.ZERO) < 0
                || a.getTauxRemboursement().compareTo(new BigDecimal("100")) > 0)
            throw new IllegalArgumentException("Le taux de remboursement doit être compris entre 0 et 100.");
        a.setLibelle(a.getLibelle().trim());
    }
}