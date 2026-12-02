package ma.dentalsoft.service.impl;

import java.util.List;
import java.util.Objects;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;
import ma.dentalsoft.domain.Admin;
import ma.dentalsoft.domain.Medecin;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Secretaire;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.repository.api.RoleRepo;
import ma.dentalsoft.repository.api.UtilisateurRepo;
import ma.dentalsoft.service.api.UtilisateurService;
import ma.dentalsoft.service.dto.UtilisateurDonnees;
import ma.dentalsoft.service.dto.ProfilDonnees;
import ma.dentalsoft.session.SessionManager;
import ma.dentalsoft.shared.AuthentificationException;
import ma.dentalsoft.shared.PasswordHasher;
import ma.dentalsoft.shared.RepositoryException;

public final class UtilisateurServiceImpl implements UtilisateurService {
    private static final Logger LOGGER =
            Logger.getLogger(UtilisateurServiceImpl.class.getName());

    private final UtilisateurRepo utilisateurRepo;
    private final RoleRepo roleRepo;
    private final SessionManager session;

    public UtilisateurServiceImpl(
            UtilisateurRepo utilisateurRepo, RoleRepo roleRepo, SessionManager session) {
        this.utilisateurRepo = Objects.requireNonNull(utilisateurRepo, "utilisateurRepo");
        this.roleRepo = Objects.requireNonNull(roleRepo, "roleRepo");
        this.session = Objects.requireNonNull(session, "session");
    }

    @Override
    public List<Utilisateur> rechercher(String codeRole, String texte) {
        session.exiger(Permission.UTILISATEURS_CONSULTER);
        return utilisateurRepo.search(codeRole, texte);
    }

    @Override
    public List<Role> listerRoles() {
        session.exiger(Permission.UTILISATEURS_CONSULTER);
        return roleRepo.findAll();
    }

    @Override
    public Utilisateur creer(UtilisateurDonnees donnees) {
        session.exiger(Permission.UTILISATEURS_CREER);
        valider(donnees, true);
        var role = trouverRole(donnees.idRole());
        verifierUnicite(donnees, null);
        var utilisateur = construire(null, donnees, role,
                PasswordHasher.hash(donnees.motDePasseInitial()), true);
        var creePar = session.getUtilisateur().getIdUtilisateur();
        return utilisateurRepo.create(utilisateur, creePar);
    }

    @Override
    public boolean modifier(Long idUtilisateur, UtilisateurDonnees donnees) {
        session.exiger(Permission.UTILISATEURS_MODIFIER);
        valider(donnees, false);
        var existant = trouverUtilisateur(idUtilisateur);
        var role = trouverRole(donnees.idRole());
        verifierUnicite(donnees, idUtilisateur);
        var modifie = construire(idUtilisateur, donnees, role,
                existant.getMotDePasseHash(), existant.isActif());
        copierMetadonnees(existant, modifie);
        return utilisateurRepo.update(modifie, session.getUtilisateur().getIdUtilisateur());
    }

    @Override
    public boolean changerActif(Long idUtilisateur, boolean actif) {
        session.exiger(Permission.UTILISATEURS_MODIFIER);
        var existant = trouverUtilisateur(idUtilisateur);
        if (existant.isActif() && !actif && Role.ADMIN.equals(existant.getRole().getCode())
                && utilisateurRepo.countActiveAdmins() <= 1) {
            throw new RepositoryException("Le dernier administrateur actif ne peut pas être désactivé.");
        }
        return utilisateurRepo.setActive(idUtilisateur, actif,
                session.getUtilisateur().getIdUtilisateur());
    }

    @Override
    public boolean reinitialiserMotDePasse(Long idUtilisateur, String nouveauMotDePasse) {
        session.exiger(Permission.UTILISATEURS_MODIFIER);
        validerMotDePasse(nouveauMotDePasse);
        var existant = trouverUtilisateur(idUtilisateur);
        var modifie = reconstruireAvecHash(existant, PasswordHasher.hash(nouveauMotDePasse));
        copierMetadonnees(existant, modifie);
        return utilisateurRepo.update(modifie, session.getUtilisateur().getIdUtilisateur());
    }

    @Override
    public boolean supprimer(Long idUtilisateur) {
        session.exiger(Permission.UTILISATEURS_SUPPRIMER);
        var existant = trouverUtilisateur(idUtilisateur);
        if (existant.isActif() && Role.ADMIN.equals(existant.getRole().getCode())
                && utilisateurRepo.countActiveAdmins() <= 1) {
            throw new RepositoryException("Le dernier administrateur actif ne peut pas être supprimé.");
        }
        try {
            return utilisateurRepo.delete(idUtilisateur, session.getUtilisateur().getIdUtilisateur());
        } catch (RepositoryException e) {
            LOGGER.fine("La suppression de l'utilisateur a été refusée par le repository.");
            throw e;
        }
    }

    @Override
    public Utilisateur modifierMonProfil(ProfilDonnees donnees) {
        return enregistrerMonProfil(donnees, null, null);
    }

    @Override
    public Utilisateur enregistrerMonProfil(
            ProfilDonnees donnees, String ancienMotDePasse, String nouveauMotDePasse) {
        var connecte = session.getUtilisateur();
        if (connecte == null) {
            throw new AuthentificationException("Votre session a expiré. Veuillez vous reconnecter.");
        }
        validerProfil(donnees);
        boolean changementMotDePasse = ancienMotDePasse != null || nouveauMotDePasse != null;
        if (changementMotDePasse) {
            if (!PasswordHasher.verify(ancienMotDePasse, connecte.getMotDePasseHash())) {
                throw new AuthentificationException("Impossible de modifier le mot de passe.");
            }
            validerMotDePasse(nouveauMotDePasse);
        }
        Utilisateur modifie = reconstruire(connecte, donnees.nom().trim(), donnees.prenom().trim(),
                changementMotDePasse ? PasswordHasher.hash(nouveauMotDePasse)
                        : connecte.getMotDePasseHash());
        copierMetadonnees(connecte, modifie);
        modifie.setEmail(valeurOuNull(donnees.email()));
        modifie.setTelephone(valeurOuNull(donnees.telephone()));
        modifie.setAdresse(valeurOuNull(donnees.adresse()));
        if (!utilisateurRepo.update(modifie, connecte.getIdUtilisateur())) {
            throw new RepositoryException("La mise à jour du profil a échoué.");
        }
        Utilisateur enregistre = utilisateurRepo.findById(connecte.getIdUtilisateur());
        if (enregistre == null) {
            throw new RepositoryException("Le profil mis à jour est introuvable.");
        }
        session.remplacerUtilisateur(enregistre);
        return enregistre;
    }

    @Override
    public void changerMonMotDePasse(String ancienMotDePasse, String nouveauMotDePasse) {
        var connecte = session.getUtilisateur();
        if (connecte == null) {
            throw new AuthentificationException("Votre session a expiré. Veuillez vous reconnecter.");
        }
        enregistrerMonProfil(new ProfilDonnees(connecte.getNom(), connecte.getPrenom(),
                connecte.getEmail(), connecte.getTelephone(), connecte.getAdresse()),
                ancienMotDePasse, nouveauMotDePasse);
    }

    private Utilisateur trouverUtilisateur(Long idUtilisateur) {
        if (idUtilisateur == null) {
            throw new IllegalArgumentException("L'utilisateur est obligatoire.");
        }
        var utilisateur = utilisateurRepo.findById(idUtilisateur);
        if (utilisateur == null) {
            throw new RepositoryException("L'utilisateur demandé est introuvable.");
        }
        return utilisateur;
    }

    private Role trouverRole(Long idRole) {
        if (idRole == null) {
            throw new IllegalArgumentException("Le rôle est obligatoire.");
        }
        var role = roleRepo.findById(idRole);
        if (role == null) {
            throw new RepositoryException("Le rôle demandé est introuvable.");
        }
        return role;
    }

    private void verifierUnicite(UtilisateurDonnees donnees, Long idIgnore) {
        var parLogin = utilisateurRepo.findByLogin(donnees.login().trim());
        if (parLogin != null && !Objects.equals(idIgnore, parLogin.getIdUtilisateur())) {
            throw new RepositoryException("Cet identifiant est déjà utilisé.");
        }
        if (utilisateurRepo.existsCin(donnees.cin().trim())) {
            var parCin = utilisateurRepo.findAll().stream()
                    .filter(u -> donnees.cin().trim().equalsIgnoreCase(u.getCin()))
                    .findFirst().orElse(null);
            if (parCin != null && !Objects.equals(idIgnore, parCin.getIdUtilisateur())) {
                throw new RepositoryException("Ce CIN est déjà utilisé.");
            }
        }
    }

    private void valider(UtilisateurDonnees donnees, boolean creation) {
        if (donnees == null) {
            throw new IllegalArgumentException("Les données de l'utilisateur sont obligatoires.");
        }
        exiger(donnees.nom(), "Le nom");
        exiger(donnees.prenom(), "Le prénom");
        exiger(donnees.cin(), "Le CIN");
        exiger(donnees.telephone(), "Le téléphone");
        exiger(donnees.email(), "L'adresse e-mail");
        exiger(donnees.login(), "L'identifiant");
        if (!donnees.email().trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("L'adresse e-mail n'est pas valide.");
        }
        if (donnees.idRole() == null) {
            throw new IllegalArgumentException("Le rôle est obligatoire.");
        }
        if (creation) {
            validerMotDePasse(donnees.motDePasseInitial());
        }
    }

    private void validerMotDePasse(String motDePasse) {
        if (motDePasse == null || motDePasse.isBlank()) {
            throw new IllegalArgumentException("Le mot de passe est obligatoire.");
        }
        if (motDePasse.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Le mot de passe ne peut pas dépasser 72 caractères.");
        }
    }

    private void validerProfil(ProfilDonnees donnees) {
        if (donnees == null) {
            throw new IllegalArgumentException("Les données du profil sont obligatoires.");
        }
        exiger(donnees.nom(), "Le nom");
        exiger(donnees.prenom(), "Le prénom");
        if (donnees.email() != null && !donnees.email().isBlank()
                && !donnees.email().trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("L'adresse e-mail n'est pas valide.");
        }
    }

    private void exiger(String valeur, String champ) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(champ + " est obligatoire.");
        }
    }

    private Utilisateur construire(
            Long id, UtilisateurDonnees d, Role role, String hash, boolean actif) {
        Utilisateur utilisateur = switch (role.getCode()) {
            case Role.ADMIN -> new Admin(id, d.nom().trim(), d.prenom().trim(),
                    d.login().trim(), hash, actif, role);
            case Role.MEDECIN -> {
                exiger(d.specialite(), "La spécialité");
                yield new Medecin(id, d.nom().trim(), d.prenom().trim(), d.login().trim(),
                        hash, actif, role, d.specialite().trim());
            }
            case Role.SECRETAIRE -> {
                exiger(d.numCnss(), "Le numéro CNSS");
                if (d.commission() == null || d.commission() < 0 || d.commission() > 100) {
                    throw new IllegalArgumentException("La commission doit être comprise entre 0 et 100 %.");
                }
                yield new Secretaire(id, d.nom().trim(), d.prenom().trim(), d.login().trim(),
                        hash, actif, role, d.numCnss().trim(), d.commission());
            }
            default -> throw new IllegalArgumentException("Ce type de rôle n'est pas pris en charge.");
        };
        appliquerCoordonnees(utilisateur, d);
        return utilisateur;
    }

    private Utilisateur reconstruireAvecHash(Utilisateur source, String hash) {
        Utilisateur resultat;
        if (source instanceof Medecin medecin) {
            resultat = new Medecin(source.getIdUtilisateur(), source.getNom(), source.getPrenom(),
                    source.getLogin(), hash, source.isActif(), source.getRole(), medecin.getSpecialite());
        } else if (source instanceof Secretaire secretaire) {
            resultat = new Secretaire(source.getIdUtilisateur(), source.getNom(), source.getPrenom(),
                    source.getLogin(), hash, source.isActif(), source.getRole(),
                    secretaire.getNumCnss(), secretaire.getCommission());
        } else {
            resultat = new Admin(source.getIdUtilisateur(), source.getNom(), source.getPrenom(),
                    source.getLogin(), hash, source.isActif(), source.getRole());
        }
        appliquerCoordonnees(resultat, source);
        return resultat;
    }

    private Utilisateur reconstruire(
            Utilisateur source, String nom, String prenom, String hash) {
        Utilisateur resultat;
        if (source instanceof Medecin medecin) {
            resultat = new Medecin(source.getIdUtilisateur(), nom, prenom, source.getLogin(),
                    hash, source.isActif(), source.getRole(), medecin.getSpecialite());
        } else if (source instanceof Secretaire secretaire) {
            resultat = new Secretaire(source.getIdUtilisateur(), nom, prenom, source.getLogin(),
                    hash, source.isActif(), source.getRole(), secretaire.getNumCnss(),
                    secretaire.getCommission());
        } else {
            resultat = new Admin(source.getIdUtilisateur(), nom, prenom, source.getLogin(),
                    hash, source.isActif(), source.getRole());
        }
        copierMetadonnees(source, resultat);
        return resultat;
    }

    private String valeurOuNull(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }

    private void appliquerCoordonnees(Utilisateur cible, UtilisateurDonnees d) {
        cible.setCin(d.cin().trim());
        cible.setSexe(d.sexe());
        cible.setDateNaissance(d.dateNaissance());
        cible.setTelephone(d.telephone().trim());
        cible.setEmail(d.email().trim());
        cible.setAdresse(d.adresse());
    }

    private void appliquerCoordonnees(Utilisateur cible, Utilisateur source) {
        cible.setCin(source.getCin());
        cible.setSexe(source.getSexe());
        cible.setDateNaissance(source.getDateNaissance());
        cible.setTelephone(source.getTelephone());
        cible.setEmail(source.getEmail());
        cible.setAdresse(source.getAdresse());
        cible.setDateCreation(source.getDateCreation());
        cible.setDateDerniereModification(source.getDateDerniereModification());
        cible.setCreePar(source.getCreePar());
        cible.setModifiePar(source.getModifiePar());
    }

    private void copierMetadonnees(Utilisateur source, Utilisateur cible) {
        appliquerCoordonnees(cible, source);
    }
}
