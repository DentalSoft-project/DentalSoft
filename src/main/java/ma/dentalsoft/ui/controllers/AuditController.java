package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.domain.JournalAudit;
import ma.dentalsoft.service.api.JournalAuditService;

import java.util.List;
import java.util.Objects;

/** Contrôleur Swing M2 : consultation et enregistrement du journal d'audit. */
public class AuditController {

    private final JournalAuditService service;

    public AuditController(JournalAuditService service) {
        this.service = Objects.requireNonNull(service, "service est obligatoire");
    }

    public List<JournalAudit> lister() {
        return service.lister();
    }

    public void enregistrer(Long utilisateurId, String action, String ressource, String detail) {
        service.enregistrer(utilisateurId, action, ressource, detail);
    }
}
