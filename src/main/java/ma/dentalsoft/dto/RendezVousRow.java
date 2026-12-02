package ma.dentalsoft.dto;

import java.time.LocalDateTime;

/**
 * DTO pour l'affichage d'un RDV dans la liste.
 * Contient les infos nécessaires à l'écran, sans les données médicales sensibles.
 */
public class RendezVousRow {

    private final Long id;
    private final String nomPatient;
    private final String prenomPatient;
    private final String nomMedecin;
    private final LocalDateTime debut;
    private final LocalDateTime fin;
    private final String motif;
    private final String statut;

    public RendezVousRow(Long id, String nomPatient, String prenomPatient, String nomMedecin,
                         LocalDateTime debut, LocalDateTime fin, String motif, String statut) {
        this.id = id;
        this.nomPatient = nomPatient;
        this.prenomPatient = prenomPatient;
        this.nomMedecin = nomMedecin;
        this.debut = debut;
        this.fin = fin;
        this.motif = motif;
        this.statut = statut;
    }

    public Long getId() { return id; }
    public String getNomPatient() { return nomPatient; }
    public String getPrenomPatient() { return prenomPatient; }
    public String getNomMedecin() { return nomMedecin; }
    public LocalDateTime getDebut() { return debut; }
    public LocalDateTime getFin() { return fin; }
    public String getMotif() { return motif; }
    public String getStatut() { return statut; }
}