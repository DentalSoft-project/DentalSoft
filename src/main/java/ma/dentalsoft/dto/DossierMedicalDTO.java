package ma.dentalsoft.dto;

import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.session.SessionManager;

public class DossierMedicalDTO {
    private Long idDossier;
    private Long idPatient;
    private String observationsCliniques; // Donnée sensible

    // Constructeur
    public DossierMedicalDTO(Long idDossier, Long idPatient, String observationsCliniques) {
        this.idDossier = idDossier;
        this.idPatient = idPatient;
        this.observationsCliniques = observationsCliniques;
    }

    // Getters
    public Long getIdDossier() { return idDossier; }
    public Long getIdPatient() { return idPatient; }

    // Getter spécifique qui applique la permission de lecture des notes cliniques.
    public String getObservationsCliniques() {
        if (SessionManager.getInstance().peut(Permission.DOSSIER_CLINIQUE_CONSULTER)) {
            return observationsCliniques;
        }
        // Si c'est la secrétaire, on renvoie null ou un message
        return null;
    }
}
