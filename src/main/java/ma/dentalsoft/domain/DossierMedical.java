package ma.dentalsoft.domain;

public class DossierMedical extends BaseEntity {
    private Long patientId;
    private String observationsCliniques;

    public DossierMedical() {
    }

    public DossierMedical(Long patientId) {
        this.patientId = patientId;
    }

    public DossierMedical(Long patientId, String observationsCliniques) {
        this.patientId = patientId;
        this.observationsCliniques = observationsCliniques;
    }

    public Long getPatientId() { return patientId; }
    public void setPatientId(Long patientId) { this.patientId = patientId; }
    public String getObservationsCliniques() { return observationsCliniques; }
    public void setObservationsCliniques(String observationsCliniques) {
        this.observationsCliniques = observationsCliniques;
    }
}
