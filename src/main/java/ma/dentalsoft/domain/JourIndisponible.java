package ma.dentalsoft.domain;

import java.time.LocalDate;

/**
 * JourIndisponible : correspond à la table jour_indisponible.
 * Un jour bloqué dans l'agenda d'un médecin (congé, absence, etc.).
 */
public class JourIndisponible extends BaseEntity {

    private Long agendaId;
    private LocalDate dateJour;
    private String motif;

    // Getters et Setters
    public Long getAgendaId() { return agendaId; }
    public void setAgendaId(Long agendaId) { this.agendaId = agendaId; }

    public LocalDate getDateJour() { return dateJour; }
    public void setDateJour(LocalDate dateJour) { this.dateJour = dateJour; }

    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }
}