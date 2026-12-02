package ma.dentalsoft.service.api;

import java.util.List;
import ma.dentalsoft.domain.ActiveSession;
import ma.dentalsoft.domain.AuditEvent;

public interface SessionAuditService {
    long ouvrirSession(Long utilisateurId);
    void deconnecter(Long idSession, Long utilisateurId, boolean expiree);
    void enregistrerActivite(Long idSession, Long utilisateurId);
    List<AuditEvent> historiqueConnexions(Long utilisateurId);
    List<AuditEvent> journalAudit();
    List<ActiveSession> sessionsActives();
    void fermerSessionParAdmin(Long idSession);
}
