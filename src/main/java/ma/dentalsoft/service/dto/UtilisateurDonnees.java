package ma.dentalsoft.service.dto;

import java.time.LocalDate;
import ma.dentalsoft.domain.Sexe;

public record UtilisateurDonnees(
        String nom,
        String prenom,
        String cin,
        Sexe sexe,
        LocalDate dateNaissance,
        String telephone,
        String email,
        String login,
        String motDePasseInitial,
        Long idRole,
        String adresse,
        String specialite,
        String numCnss,
        Double commission) {
}
