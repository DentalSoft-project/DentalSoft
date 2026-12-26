package ma.dentalsoft.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/** Classe de base de tous les comptes de l'application. */
public abstract class Utilisateur {
    private final Long idUtilisateur;
    private final String nom;
    private final String prenom;
    private final String login;
    private final String motDePasseHash;
    private final boolean actif;
    private final Role role;
    private Long cabinetId;
    private String email;
    private String cin;
    private String telephone;
    private Sexe sexe;
    private LocalDate dateNaissance;
    private String adresse;
    private LocalDateTime dateCreation;
    private LocalDateTime dateDerniereModification;
    private Long creePar;
    private Long modifiePar;

    protected Utilisateur(Long idUtilisateur, String nom, String prenom, String login,
                          String motDePasseHash, boolean actif, Role role) {
        this.idUtilisateur = idUtilisateur;
        this.nom = nom;
        this.prenom = prenom;
        this.login = login;
        this.motDePasseHash = motDePasseHash;
        this.actif = actif;
        this.role = role;
    }

    public Long getIdUtilisateur() { return idUtilisateur; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public String getLogin() { return login; }
    public String getMotDePasseHash() { return motDePasseHash; }
    public boolean isActif() { return actif; }
    public Role getRole() { return role; }
    public Long getCabinetId() { return cabinetId; }
    public String getEmail() { return email; }
    public String getCin() { return cin; }
    public String getTelephone() { return telephone; }
    public Sexe getSexe() { return sexe; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public String getAdresse() { return adresse; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public LocalDateTime getDateDerniereModification() { return dateDerniereModification; }
    public Long getCreePar() { return creePar; }
    public Long getModifiePar() { return modifiePar; }

    public void setCabinetId(Long cabinetId) { this.cabinetId = cabinetId; }
    public void setEmail(String email) { this.email = email; }
    public void setCin(String cin) { this.cin = cin; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public void setSexe(Sexe sexe) { this.sexe = sexe; }
    public void setDateNaissance(LocalDate dateNaissance) { this.dateNaissance = dateNaissance; }
    public void setAdresse(String adresse) { this.adresse = adresse; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
    public void setDateDerniereModification(LocalDateTime date) {
        this.dateDerniereModification = date;
    }
    public void setCreePar(Long creePar) { this.creePar = creePar; }
    public void setModifiePar(Long modifiePar) { this.modifiePar = modifiePar; }

    public String getNomComplet() {
        return prenom + " " + nom;
    }

    /** Champs propres au type d'utilisateur, affichés dans le profil (libellé -> valeur). */
    public Map<String, String> getInfosSpecifiques() {
        return Map.of();
    }
}
