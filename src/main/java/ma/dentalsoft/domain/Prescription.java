package ma.dentalsoft.domain;

public record Prescription(
        Long id,
        Long medicamentId,
        String nomMedicament,
        String forme,
        String dosage,
        String posologie,
        int quantite,
        int dureeJours,
        String instructions
) {
}
