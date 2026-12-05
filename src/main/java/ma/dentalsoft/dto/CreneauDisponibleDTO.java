package ma.dentalsoft.dto;

import java.time.LocalDateTime;

/**
 * DTO pour représenter un créneau horaire disponible.
 * Utile pour l'affichage de l'agenda (cases libres).
 */
public class CreneauDisponibleDTO {
    private LocalDateTime debut;
    private LocalDateTime fin;

    public CreneauDisponibleDTO(LocalDateTime debut, LocalDateTime fin) {
        this.debut = debut;
        this.fin = fin;
    }

    public LocalDateTime getDebut() { return debut; }
    public LocalDateTime getFin() { return fin; }
}