package ma.dentalsoft.domain;

import java.time.LocalDateTime;

/** Message destiné à un utilisateur ; dateLecture NULL signifie non lue. */
public class Notification extends BaseEntity {
    private Long utilisateurId;
    private String objet;
    private String message;
    private String type;
    private String priorite;
    private LocalDateTime dateNotification;
    private LocalDateTime dateLecture;

    public Notification(Long utilisateurId, String objet, String message, String type,
                        String priorite, LocalDateTime dateNotification,
                        LocalDateTime dateLecture) {
        this.utilisateurId = utilisateurId;
        this.objet = objet;
        this.message = message;
        this.type = type;
        this.priorite = priorite;
        this.dateNotification = dateNotification;
        this.dateLecture = dateLecture;
    }

    public Long getUtilisateurId() { return utilisateurId; }
    public String getObjet() { return objet; }
    public String getMessage() { return message; }
    public String getType() { return type; }
    public String getPriorite() { return priorite; }
    public LocalDateTime getDateNotification() { return dateNotification; }
    public LocalDateTime getDateLecture() { return dateLecture; }
    public boolean isLue() { return dateLecture != null; }

    public void setUtilisateurId(Long utilisateurId) { this.utilisateurId = utilisateurId; }
    public void setObjet(String objet) { this.objet = objet; }
    public void setMessage(String message) { this.message = message; }
    public void setType(String type) { this.type = type; }
    public void setPriorite(String priorite) { this.priorite = priorite; }
    public void setDateNotification(LocalDateTime dateNotification) { this.dateNotification = dateNotification; }
    public void setDateLecture(LocalDateTime dateLecture) { this.dateLecture = dateLecture; }
}
