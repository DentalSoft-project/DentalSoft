package ma.dentalsoft.dto;

/**
 * DTO pour transporter les informations d'un agenda mensuel.
 */
public class AgendaDTO {
    private Long id;
    private Long medecinId;
    private int annee;
    private int mois;

    public AgendaDTO() {}

    public AgendaDTO(Long id, Long medecinId, int annee, int mois) {
        this.id = id;
        this.medecinId = medecinId;
        this.annee = annee;
        this.mois = mois;
    }

    // Getters et Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getMedecinId() { return medecinId; }
    public void setMedecinId(Long medecinId) { this.medecinId = medecinId; }
    public int getAnnee() { return annee; }
    public void setAnnee(int annee) { this.annee = annee; }
    public int getMois() { return mois; }
    public void setMois(int mois) { this.mois = mois; }
}