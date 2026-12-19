package ma.dentalsoft.dto;

/**
 * Option légère associant un patient actif à l'identifiant de son dossier médical.
 */
public record PatientDossierDTO(
        long patientId,
        long dossierId,
        String nom,
        String prenom,
        String cin,
        String telephone
) {
    @Override
    public String toString() {
        String identite = nom + " " + prenom;
        if (cin != null && !cin.isBlank()) {
            return identite + " — " + cin;
        }
        if (telephone != null && !telephone.isBlank()) {
            return identite + " — " + telephone;
        }
        return identite;
    }
}
