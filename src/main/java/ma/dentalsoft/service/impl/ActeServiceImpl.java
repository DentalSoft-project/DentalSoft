package ma.dentalsoft.service.impl;

import ma.dentalsoft.domain.Acte;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.repository.api.ActeRepository;
import ma.dentalsoft.service.api.ActeService;
import ma.dentalsoft.service.api.JournalAuditService;
import ma.dentalsoft.session.SessionManager;

import java.math.BigDecimal;
import java.util.List;

public class ActeServiceImpl implements ActeService {

    private static final String RESSOURCE = "Acte";

    private final ActeRepository repo;
    private final JournalAuditService audit;

    public ActeServiceImpl(ActeRepository repo, JournalAuditService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    @Override
    public List<Acte> lister() {
        SessionManager.getInstance().exiger(Permission.REFERENTIELS_CONSULTER);
        return repo.findAll();
    }

    @Override
    public void ajouter(Acte acte, Long userId) {
        SessionManager.getInstance().exiger(Permission.REFERENTIELS_CREER);
        valider(acte);
        acte.setCreePar(userId);
        repo.save(acte);
        audit.enregistrer(userId, "CREATION", RESSOURCE, "Ajout de l'acte : " + acte.getLibelle());
    }

    @Override
    public void modifier(Acte acte, Long userId) {
        SessionManager.getInstance().exiger(Permission.REFERENTIELS_MODIFIER);
        if (acte.getId() == null) throw new IllegalArgumentException("Acte sans identifiant.");
        valider(acte);
        acte.setModifiePar(userId);
        repo.update(acte);
        audit.enregistrer(userId, "MODIFICATION", RESSOURCE, "Modification de l'acte : " + acte.getLibelle());
    }

    @Override
    public void supprimer(Long id, Long userId) {
        SessionManager.getInstance().exiger(Permission.REFERENTIELS_SUPPRIMER);
        Acte acte = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Acte introuvable (id=" + id + ")."));
        // Un acte référencé par une intervention est protégé par fk_intervention_acte (RESTRICT) :
        // le repository transforme l'erreur SQL en message clair.
        repo.delete(id);
        audit.enregistrer(userId, "SUPPRESSION", RESSOURCE, "Suppression de l'acte : " + acte.getLibelle());
    }

    private void valider(Acte a) {
        if (a.getLibelle() == null || a.getLibelle().isBlank())
            throw new IllegalArgumentException("Le libellé est obligatoire.");
        if (a.getCategorie() == null || a.getCategorie().isBlank())
            throw new IllegalArgumentException("La catégorie est obligatoire.");
        if (a.getPrixBase() == null || a.getPrixBase().compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("Le prix de base doit être positif ou nul.");
        a.setLibelle(a.getLibelle().trim());
        a.setCategorie(a.getCategorie().trim());
    }
}