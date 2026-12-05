package ma.dentalsoft.dto;

import java.time.LocalDate;

/**
 * DTO pour transporter les informations d'un jour indisponible.
 */
public class JourIndisponibleDTO {
    private Long id;
    private Long agendaId;
    private LocalDate dateJour;
    private String motif;

    public JourIndisponibleDTO() {}

    public JourIndisponibleDTO(Long id, Long agendaId, LocalDate dateJour, String motif) {
        this.id = id;
        this.agendaId = agendaId;
        this.dateJour = dateJour;
        this.motif = motif;
    }

    // Getters et Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAgendaId() { return agendaId; }
    public void setAgendaId(Long agendaId) { this.agendaId = agendaId; }
    public LocalDate getDateJour() { return dateJour; }
    public void setDateJour(LocalDate dateJour) { this.dateJour = dateJour; }
    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }
}