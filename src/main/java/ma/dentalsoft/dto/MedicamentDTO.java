package ma.dentalsoft.dto;

public record MedicamentDTO(
        Long id,
        String nom,
        String forme,
        String dosage,
        String description,
        boolean actif
) {
}
