package ma.dentalsoft.service;

import java.time.LocalDateTime;

public final class DossierMedicalRetentionPolicy {
    private final int annees;

    public DossierMedicalRetentionPolicy(int annees) {
        if (annees < 1) {
            throw new IllegalArgumentException("La durée de conservation doit être d'au moins 1 an.");
        }
        this.annees = annees;
    }

    public int getAnnees() {
        return annees;
    }

    public LocalDateTime dateLimite(LocalDateTime maintenant) {
        return maintenant.minusYears(annees);
    }
}
