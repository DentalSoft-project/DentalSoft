package ma.dentalsoft.service.impl;

import ma.dentalsoft.domain.Medicament;
import ma.dentalsoft.repository.api.MedicamentRepository;
import ma.dentalsoft.service.api.JournalAuditService;
import ma.dentalsoft.service.api.MedicamentService;

import java.math.BigDecimal;
import java.util.List;

public class MedicamentServiceImpl implements MedicamentService {

    private static final String RESSOURCE = "Medicament";

    private final MedicamentRepository repo;
    private final JournalAuditService audit;

    public MedicamentServiceImpl(MedicamentRepository repo, JournalAuditService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    @Override
    public List<Medicament> lister() {
        return repo.findAll();
    }

    @Override
    public void ajouter(Medicament m, Long userId) {
        valider(m);
        m.setCreePar(userId);
        repo.save(m);
        audit.enregistrer(userId, "CREATION", RESSOURCE, "Ajout du médicament : " + m.getNom());
    }

    @Override
    public void modifier(Medicament m, Long userId) {
        if (m.getId() == null) throw new IllegalArgumentException("Médicament sans identifiant.");
        valider(m);
        m.setModifiePar(userId);
        repo.update(m);
        audit.enregistrer(userId, "MODIFICATION", RESSOURCE, "Modification du médicament : " + m.getNom());
    }

    @Override
    public void supprimer(Long id, Long userId) {
        Medicament m = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Médicament introuvable (id=" + id + ")."));
        repo.delete(id);
        audit.enregistrer(userId, "SUPPRESSION", RESSOURCE, "Suppression du médicament : " + m.getNom());
    }

    private void valider(Medicament m) {
        if (m.getNom() == null || m.getNom().isBlank())
            throw new IllegalArgumentException("Le nom du médicament est obligatoire.");
        if (m.getPrixUnitaire() == null || m.getPrixUnitaire().compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Le prix unitaire doit être positif ou nul.");
        m.setNom(m.getNom().trim());
        if (m.getForme() != null && m.getForme().length() > 30)
            throw new IllegalArgumentException("La forme ne doit pas dépasser 30 caractères.");
    }
}