package ma.dentalsoft.domain;

/** Informations du cabinet ; logoPath désigne le chemin du logo. */
public class CabinetMedical extends BaseEntity {
    private String nom;
    private String email;
    private String logoPath;
    private String adresse;
    private String cin;
    private String telephone1;
    private String telephone2;
    private String siteWeb;
    private String instagram;
    private String facebook;
    private String description;

    public CabinetMedical(String nom, String email, String logoPath, String adresse,
                          String cin, String telephone1, String telephone2,
                          String siteWeb, String instagram, String facebook,
                          String description) {
        this.nom = nom;
        this.email = email;
        this.logoPath = logoPath;
        this.adresse = adresse;
        this.cin = cin;
        this.telephone1 = telephone1;
        this.telephone2 = telephone2;
        this.siteWeb = siteWeb;
        this.instagram = instagram;
        this.facebook = facebook;
        this.description = description;
    }

    public String getNom() { return nom; }
    public String getEmail() { return email; }
    public String getLogoPath() { return logoPath; }
    public String getAdresse() { return adresse; }
    public String getCin() { return cin; }
    public String getTelephone1() { return telephone1; }
    public String getTelephone2() { return telephone2; }
    public String getSiteWeb() { return siteWeb; }
    public String getInstagram() { return instagram; }
    public String getFacebook() { return facebook; }
    public String getDescription() { return description; }

    public void setNom(String nom) { this.nom = nom; }
    public void setEmail(String email) { this.email = email; }
    public void setLogoPath(String logoPath) { this.logoPath = logoPath; }
    public void setAdresse(String adresse) { this.adresse = adresse; }
    public void setCin(String cin) { this.cin = cin; }
    public void setTelephone1(String telephone1) { this.telephone1 = telephone1; }
    public void setTelephone2(String telephone2) { this.telephone2 = telephone2; }
    public void setSiteWeb(String siteWeb) { this.siteWeb = siteWeb; }
    public void setInstagram(String instagram) { this.instagram = instagram; }
    public void setFacebook(String facebook) { this.facebook = facebook; }
    public void setDescription(String description) { this.description = description; }
}
