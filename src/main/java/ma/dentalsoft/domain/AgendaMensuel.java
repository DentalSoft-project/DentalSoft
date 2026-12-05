package ma.dentalsoft.domain;

/**
 * AgendaMensuel : correspond à la table agenda_mensuel.
 * Un agenda par médecin et par mois (année + mois).
 */
public class AgendaMensuel extends BaseEntity {

    private Long medecinId;
    private int annee;
    private int mois;

    // Getters et Setters
    public Long getMedecinId() { return medecinId; }
    public void setMedecinId(Long medecinId) { this.medecinId = medecinId; }

    public int getAnnee() { return annee; }
    public void setAnnee(int annee) { this.annee = annee; }

    public int getMois() { return mois; }
    public void setMois(int mois) { this.mois = mois; }
}