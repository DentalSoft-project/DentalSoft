package ma.dentalsoft.domain;

import java.time.LocalDateTime;

/**
 * RDV : correspond à la table rdv.
 * Lie un dossier médical à un médecin sur un créneau [debut, fin].
 */
public class RendezVous extends BaseEntity {

    private Long dossierId;
    private Long medecinId;
    private LocalDateTime debut;
    private LocalDateTime fin;
    private String motif;
    private String noteMedecin;
    private String statut; // Ex: PLANIFIE, CONFIRME, ANNULE, EN_ATTENTE
    private LocalDateTime arriveeAt;

    // Getters et Setters
    public Long getDossierId() { return dossierId; }
    public void setDossierId(Long dossierId) { this.dossierId = dossierId; }

    public Long getMedecinId() { return medecinId; }
    public void setMedecinId(Long medecinId) { this.medecinId = medecinId; }

    public LocalDateTime getDebut() { return debut; }
    public void setDebut(LocalDateTime debut) { this.debut = debut; }

    public LocalDateTime getFin() { return fin; }
    public void setFin(LocalDateTime fin) { this.fin = fin; }

    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }

    public String getNoteMedecin() { return noteMedecin; }
    public void setNoteMedecin(String noteMedecin) { this.noteMedecin = noteMedecin; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public LocalDateTime getArriveeAt() { return arriveeAt; }
    public void setArriveeAt(LocalDateTime arriveeAt) { this.arriveeAt = arriveeAt; }
}