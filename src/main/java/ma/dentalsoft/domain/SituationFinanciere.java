package ma.dentalsoft.domain;

import java.math.BigDecimal;

/** Agrégats persistés d'un dossier ; credit représente le reste dû. */
public class SituationFinanciere extends BaseEntity {
    private Long dossierId;
    private BigDecimal totalActes;
    private BigDecimal totalPaye;
    private BigDecimal credit;
    private String statut;
    private String enPromo;

    public SituationFinanciere(Long dossierId, BigDecimal totalActes,
                              BigDecimal totalPaye, BigDecimal credit,
                              String statut, String enPromo) {
        this.dossierId = dossierId;
        this.totalActes = totalActes;
        this.totalPaye = totalPaye;
        this.credit = credit;
        this.statut = statut;
        this.enPromo = enPromo;
    }

    public Long getDossierId() { return dossierId; }
    public BigDecimal getTotalActes() { return totalActes; }
    public BigDecimal getTotalPaye() { return totalPaye; }
    public BigDecimal getCredit() { return credit; }
    public String getStatut() { return statut; }
    public String getEnPromo() { return enPromo; }

    public void setDossierId(Long dossierId) { this.dossierId = dossierId; }
    public void setTotalActes(BigDecimal totalActes) { this.totalActes = totalActes; }
    public void setTotalPaye(BigDecimal totalPaye) { this.totalPaye = totalPaye; }
    public void setCredit(BigDecimal credit) { this.credit = credit; }
    public void setStatut(String statut) { this.statut = statut; }
    public void setEnPromo(String enPromo) { this.enPromo = enPromo; }
}
