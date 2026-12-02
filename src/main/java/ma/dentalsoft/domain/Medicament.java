package ma.dentalsoft.domain;

public record Medicament(
        Long id,
        String nom,
        String forme,
        String dosage,
        String description,
        boolean actif
) {
}
