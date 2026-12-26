package ma.dentalsoft.domain;

/** Représente un cabinet médical géré par l'administrateur. */
public class CabinetMedical extends BaseEntity {

    private String nom;
    private String email;
    private String adresse;
    private String telephone1;
    private String telephone2;
    private String siteWeb;
    private String description;

    public CabinetMedical() {}

    public CabinetMedical(Long id, String nom, String email, String adresse,
                          String telephone1, String telephone2, String siteWeb, String description) {
        setId(id);
        this.nom = nom;
        this.email = email;
        this.adresse = adresse;
        this.telephone1 = telephone1;
        this.telephone2 = telephone2;
        this.siteWeb = siteWeb;
        this.description = description;
    }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }
    public String getTelephone1() { return telephone1; }
    public void setTelephone1(String telephone1) { this.telephone1 = telephone1; }
    public String getTelephone2() { return telephone2; }
    public void setTelephone2(String telephone2) { this.telephone2 = telephone2; }
    public String getSiteWeb() { return siteWeb; }
    public void setSiteWeb(String siteWeb) { this.siteWeb = siteWeb; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override
    public String toString() {
        return nom != null ? nom : ("Cabinet #" + getId());
    }
}
