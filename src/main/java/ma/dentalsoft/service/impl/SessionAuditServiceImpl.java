package ma.dentalsoft.service.impl;

import java.util.List;
import java.util.Objects;
import ma.dentalsoft.domain.ActiveSession;
import ma.dentalsoft.domain.AuditAction;
import ma.dentalsoft.domain.AuditEvent;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.repository.api.SessionAuditRepository;
import ma.dentalsoft.service.api.SessionAuditService;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.AccesRefuseException;
import ma.dentalsoft.shared.RepositoryException;

public final class SessionAuditServiceImpl implements SessionAuditService {

    private final SessionAuditRepository repository;
    private final SessionManager session;

    public SessionAuditServiceImpl(
            SessionAuditRepository repository, SessionManager session) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.session = Objects.requireNonNull(session, "session");
    }

    @Override
    public long ouvrirSession(Long utilisateurId) {
        return repository.ouvrirSession(utilisateurId);
    }

    @Override
    public void deconnecter(Long idSession, Long utilisateurId, boolean expiree) {
        var action = expiree ? AuditAction.SESSION_EXPIREE : AuditAction.DECONNEXION;
        var etat = expiree ? "EXPIREE" : "FERMEE";
        if (!repository.fermerSession(idSession, utilisateurId, etat, action)) {
            throw new RepositoryException("La session à fermer est introuvable ou déjà terminée.");
        }
    }

    @Override
    public void enregistrerActivite(Long idSession, Long utilisateurId) {
        var utilisateurConnecte = session.getUtilisateur();
        if (utilisateurConnecte == null
                || !utilisateurConnecte.getIdUtilisateur().equals(utilisateurId)) {
            return;
        }
        repository.toucherSession(idSession, utilisateurId);
    }

    @Override
    public List<AuditEvent> historiqueConnexions(Long utilisateurId) {
        session.exiger(Permission.LOGS_CONSULTER);
        exigerAdmin();
        return repository.historiqueConnexions(utilisateurId);
    }

    @Override
    public List<AuditEvent> journalAudit() {
        session.exiger(Permission.LOGS_CONSULTER);
        exigerAdmin();
        return repository.journalAudit();
    }

    @Override
    public List<ActiveSession> sessionsActives() {
        session.exiger(Permission.LOGS_CONSULTER);
        exigerAdmin();
        return repository.sessionsActives();
    }

    @Override
    public void fermerSessionParAdmin(Long idSession) {
        session.exiger(Permission.LOGS_MODIFIER);
        exigerAdmin();
        var administrateurId = session.getUtilisateur().getIdUtilisateur();
        if (!repository.fermerSessionParAdmin(idSession, administrateurId)) {
            throw new RepositoryException("La session à fermer est introuvable ou déjà terminée.");
        }
    }

    private void exigerAdmin() {
        if (!session.aLeRole(Role.ADMIN)) {
            throw new AccesRefuseException("Accès réservé à un administrateur.");
        }
    }
}
