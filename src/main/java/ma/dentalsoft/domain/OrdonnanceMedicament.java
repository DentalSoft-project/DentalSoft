package ma.dentalsoft.domain;

public record OrdonnanceMedicament(
        Long id,
        String nom,
        String forme,
        String dosage,
        String description,
        boolean actif
) {
}
