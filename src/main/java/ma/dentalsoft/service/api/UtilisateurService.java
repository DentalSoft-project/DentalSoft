package ma.dentalsoft.service.api;

import java.util.List;
import ma.dentalsoft.domain.Role;
import ma.dentalsoft.domain.Utilisateur;
import ma.dentalsoft.service.dto.UtilisateurDonnees;
import ma.dentalsoft.service.dto.ProfilDonnees;

public interface UtilisateurService {
    List<Utilisateur> rechercher(String codeRole, String texte);
    List<Role> listerRoles();
    Utilisateur creer(UtilisateurDonnees donnees);
    boolean modifier(Long idUtilisateur, UtilisateurDonnees donnees);
    boolean changerActif(Long idUtilisateur, boolean actif);
    boolean reinitialiserMotDePasse(Long idUtilisateur, String nouveauMotDePasse);
    boolean supprimer(Long idUtilisateur);
    Utilisateur modifierMonProfil(ProfilDonnees donnees);
    void changerMonMotDePasse(String ancienMotDePasse, String nouveauMotDePasse);
    Utilisateur enregistrerMonProfil(
            ProfilDonnees donnees, String ancienMotDePasse, String nouveauMotDePasse);
}
