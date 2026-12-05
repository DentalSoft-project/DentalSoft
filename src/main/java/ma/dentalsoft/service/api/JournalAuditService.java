package ma.dentalsoft.service.api;

import ma.dentalsoft.domain.JournalAudit;
import java.util.List;

public interface JournalAuditService {
    /** RG6 : qui a fait quoi, quand. N'interrompt jamais l'opération métier en cas d'échec. */
    void enregistrer(Long utilisateurId, String action, String ressource, String detail);
    List<JournalAudit> lister();
}