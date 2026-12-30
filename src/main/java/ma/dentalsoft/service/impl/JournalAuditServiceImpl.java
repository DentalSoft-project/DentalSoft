package ma.dentalsoft.service.impl;

import ma.dentalsoft.domain.JournalAudit;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.repository.api.JournalAuditRepository;
import ma.dentalsoft.service.api.JournalAuditService;
import ma.dentalsoft.session.SessionManager;

import java.time.LocalDateTime;
import java.util.List;

public class JournalAuditServiceImpl implements JournalAuditService {

    private final JournalAuditRepository repo;

    public JournalAuditServiceImpl(JournalAuditRepository repo) {
        this.repo = repo;
    }

    @Override
    public void enregistrer(Long utilisateurId, String action, String ressource, String detail) {
        try {
            JournalAudit log = new JournalAudit();
            log.setUtilisateurId(utilisateurId);
            log.setAction(action);
            log.setRessource(ressource);
            log.setDetail(detail);
            log.setDateAction(LocalDateTime.now());
            repo.save(log);
        } catch (RuntimeException e) {
            // L'audit ne doit jamais bloquer l'opération métier déjà effectuée.
            System.err.println("[AUDIT] Échec d'écriture : " + e.getMessage());
        }
    }

    @Override
    public List<JournalAudit> lister() {
        SessionManager.getInstance().exiger(Permission.LOGS_CONSULTER);
        return repo.findAll();
    }
}