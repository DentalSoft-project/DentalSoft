package ma.dentalsoft.repository.api;

import java.util.List;
import ma.dentalsoft.domain.ActiveSession;
import ma.dentalsoft.domain.AuditAction;
import ma.dentalsoft.domain.AuditEvent;

public interface SessionAuditRepository {
    long ouvrirSession(Long utilisateurId);
    boolean fermerSession(
            Long idSession, Long utilisateurId, String etat, AuditAction action);
    void toucherSession(Long idSession, Long utilisateurId);
    boolean fermerSessionParAdmin(Long idSession, Long administrateurId);
    List<AuditEvent> historiqueConnexions(Long utilisateurId);
    List<AuditEvent> journalAudit();
    List<ActiveSession> sessionsActives();
    void enregistrerAudit(Long utilisateurId, AuditAction action);
}
