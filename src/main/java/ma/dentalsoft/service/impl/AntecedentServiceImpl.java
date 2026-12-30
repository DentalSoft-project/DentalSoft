package ma.dentalsoft.service.impl;

import ma.dentalsoft.domain.Antecedent;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.repository.api.AntecedentRepository;
import ma.dentalsoft.service.api.AntecedentService;
import ma.dentalsoft.service.api.JournalAuditService;
import ma.dentalsoft.session.SessionManager;

import java.util.List;
import java.util.Set;

public class AntecedentServiceImpl implements AntecedentService {

    private static final String RESSOURCE = "Antecedent";
    private static final Set<String> NIVEAUX = Set.of("FAIBLE", "MOYEN", "ELEVE");

    private final AntecedentRepository repo;
    private final JournalAuditService audit;

    public AntecedentServiceImpl(AntecedentRepository repo, JournalAuditService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    @Override
    public List<Antecedent> lister() {
        SessionManager session = SessionManager.getInstance();
        if (!session.peut(Permission.REFERENTIELS_CONSULTER)
                && !session.peut(Permission.DOSSIER_CLINIQUE_CONSULTER)
                && !session.peut(Permission.PATIENTS_CONSULTER)) {
            session.exiger(Permission.REFERENTIELS_CONSULTER);
        }
        return repo.findAll();
    }

    @Override
    public void ajouter(Antecedent a, Long userId) {
        SessionManager.getInstance().exiger(Permission.REFERENTIELS_CREER);
        valider(a);
        a.setCreePar(userId);
        repo.save(a);
        audit.enregistrer(userId, "CREATION", RESSOURCE, "Ajout de l'antécédent : " + a.getNom());
    }

    @Override
    public void modifier(Antecedent a, Long userId) {
        SessionManager.getInstance().exiger(Permission.REFERENTIELS_MODIFIER);
        if (a.getId() == null) throw new IllegalArgumentException("Antécédent sans identifiant.");
        valider(a);
        a.setModifiePar(userId);
        repo.update(a);
        audit.enregistrer(userId, "MODIFICATION", RESSOURCE, "Modification de l'antécédent : " + a.getNom());
    }

    @Override
    public void supprimer(Long id, Long userId) {
        SessionManager.getInstance().exiger(Permission.REFERENTIELS_SUPPRIMER);
        Antecedent a = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Antécédent introuvable (id=" + id + ")."));
        repo.delete(id);
        audit.enregistrer(userId, "SUPPRESSION", RESSOURCE, "Suppression de l'antécédent : " + a.getNom());
    }

    private void valider(Antecedent a) {
        if (a.getNom() == null || a.getNom().isBlank())
            throw new IllegalArgumentException("Le nom de l'antécédent est obligatoire.");
        if (a.getCategorie() == null || a.getCategorie().isBlank())
            throw new IllegalArgumentException("La catégorie est obligatoire.");
        if (a.getNiveauRisque() == null || !NIVEAUX.contains(a.getNiveauRisque()))
            throw new IllegalArgumentException("Niveau de risque invalide (FAIBLE, MOYEN ou ELEVE).");
        a.setNom(a.getNom().trim());
        a.setCategorie(a.getCategorie().trim());
    }
}