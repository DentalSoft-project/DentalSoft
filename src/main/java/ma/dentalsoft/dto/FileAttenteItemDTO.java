package ma.dentalsoft.dto;

import java.time.LocalDateTime;

/** Élément affiché dans la salle d'attente / file d'attente du jour. */
public record FileAttenteItemDTO(
        Long rdvId,
        Long dossierId,
        Long medecinId,
        String patientNomComplet,
        String medecinNomComplet,
        LocalDateTime debut,
        LocalDateTime fin,
        String motif,
        String statut,
        String salle,
        LocalDateTime arriveeAt
) {
    public String salleAffichage() {
        return (salle == null || salle.isBlank()) ? "Salle 1" : salle;
    }
}
