package ma.dentalsoft.dto;

public record PrescriptionSaisieDTO(
        Long medicamentId,
        String posologie,
        int quantite,
        int dureeJours,
        String instructions
) {
}
