package ma.dentalsoft.dto;

/**
 * Option légère représentant un médecin actif pour les sélecteurs RDV et Agenda.
 */
public record MedecinOptionDTO(
        long id,
        String nom,
        String prenom,
        String specialite
) {
    public String nomComplet() {
        return "Dr. " + prenom + " " + nom;
    }

    @Override
    public String toString() {
        if (specialite != null && !specialite.isBlank()) {
            return nomComplet() + " (" + specialite + ")";
        }
        return nomComplet();
    }
}
