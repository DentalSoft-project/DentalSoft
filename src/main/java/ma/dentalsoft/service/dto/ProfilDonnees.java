package ma.dentalsoft.service.dto;

/** Données modifiables du profil personnel, sans identifiant ni rôle. */
public record ProfilDonnees(
        String nom,
        String prenom,
        String email,
        String telephone,
        String adresse) {
}
