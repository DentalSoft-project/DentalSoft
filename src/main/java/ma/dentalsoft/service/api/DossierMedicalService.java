package ma.dentalsoft.service.api;

import ma.dentalsoft.domain.DossierMedical;
import ma.dentalsoft.exceptions.DentalSoftException;

public interface DossierMedicalService {
    DossierMedical trouverParPatientId(Long patientId) throws DentalSoftException;
    void modifierObservations(Long dossierId, String observations) throws DentalSoftException;
}