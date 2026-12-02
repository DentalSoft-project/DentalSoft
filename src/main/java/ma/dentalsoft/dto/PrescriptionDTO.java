package ma.dentalsoft.dto;

public record PrescriptionDTO(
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
