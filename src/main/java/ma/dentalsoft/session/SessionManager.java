package ma.dentalsoft.session;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.shared.AccesRefuseException;

/**
 * Session de l'utilisateur connecté (singleton). Les permissions sont copiées à l'ouverture :
 * un changement de permissions en base ne s'applique donc qu'à la prochaine connexion.
 */
public final class SessionManager {

    private static final SessionManager INSTANCE =
            new SessionManager(dureeInactiviteParDefaut(), Clock.systemDefaultZone());

    private final Duration dureeInactivite;
    private final Clock horloge;
    private Utilisateur utilisateur;
    private Set<Permission> permissions = EnumSet.noneOf(Permission.class);
    private Instant debut;
    private Instant derniereActivite;

    SessionManager(Duration dureeInactivite, Clock horloge) {
        this.dureeInactivite = Objects.requireNonNull(dureeInactivite, "dureeInactivite");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
        if (dureeInactivite.isZero() || dureeInactivite.isNegative()) {
            throw new IllegalArgumentException("La durée d'inactivité doit être positive.");
        }
    }

    private static Duration dureeInactiviteParDefaut() {
        return Duration.ofMinutes(Long.getLong("dentalsoft.session.timeoutMinutes", 15L));
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    public synchronized void ouvrir(Utilisateur utilisateur) {
        Objects.requireNonNull(utilisateur, "utilisateur");
        var copie = EnumSet.noneOf(Permission.class);
        copie.addAll(utilisateur.getRole().getPermissions());
        this.utilisateur = utilisateur;
        this.permissions = copie;
        this.debut = horloge.instant();
        this.derniereActivite = debut;
    }

    /**
     * Remplace les données utilisateur de la session sans recharger les droits ni réinitialiser
     * l'horloge d'inactivité.
     */
    public synchronized void remplacerUtilisateur(Utilisateur utilisateur) {
        Objects.requireNonNull(utilisateur, "utilisateur");
        if (!estValide() || !this.utilisateur.getIdUtilisateur()
                .equals(utilisateur.getIdUtilisateur())) {
            throw new AccesRefuseException("La session utilisateur n'est plus valide.");
        }
        this.utilisateur = utilisateur;
    }

    public synchronized void fermer() {
        this.utilisateur = null;
        this.permissions = EnumSet.noneOf(Permission.class);
        this.debut = null;
        this.derniereActivite = null;
    }

    public synchronized boolean isConnecte() {
        return estValide();
    }

    public synchronized boolean estValide() {
        if (utilisateur == null) {
            return false;
        }
        if (!horloge.instant().isBefore(derniereActivite.plus(dureeInactivite))) {
            fermer();
            return false;
        }
        return true;
    }

    public synchronized void toucher() {
        if (!estValide()) {
            return;
        }
        derniereActivite = horloge.instant();
    }

    public synchronized void exiger(Permission permission) {
        if (permission == null || !estValide() || !permissions.contains(permission)) {
            throw new AccesRefuseException("Accès refusé.");
        }
    }

    public synchronized Utilisateur getUtilisateur() {
        return estValide() ? utilisateur : null;
    }

    public synchronized LocalDateTime getDebut() {
        estValide();
        return debut == null ? null : LocalDateTime.ofInstant(debut, horloge.getZone());
    }

    public synchronized LocalDateTime getDerniereActivite() {
        estValide();
        return derniereActivite == null
                ? null : LocalDateTime.ofInstant(derniereActivite, horloge.getZone());
    }

    public synchronized Set<Permission> getPermissions() {
        estValide();
        return Collections.unmodifiableSet(EnumSet.copyOf(permissions));
    }

    /** Vrai si un utilisateur est connecté ET possède cette permission. */
    public synchronized boolean peut(Permission permission) {
        return permission != null && estValide() && permissions.contains(permission);
    }

    public synchronized boolean aLeRole(String codeRole) {
        return codeRole != null && estValide() && utilisateur.getRole().getCode().equals(codeRole);
    }

    public Duration getDureeInactivite() {
        return dureeInactivite;
    }
}
