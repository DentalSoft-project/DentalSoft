package ma.dentalsoft.service.api;

import ma.dentalsoft.domain.CabinetMedical;
import ma.dentalsoft.exceptions.DentalSoftException;

import java.util.List;

/** Service métier de gestion multi-cabinet et d'affectation médecin ↔ secrétaires. */
public interface CabinetService {

    List<CabinetMedical> listerCabinets() throws DentalSoftException;

    CabinetMedical creerCabinet(CabinetMedical cabinet) throws DentalSoftException;

    CabinetMedical modifierCabinet(CabinetMedical cabinet) throws DentalSoftException;

    void affecterUtilisateurAuCabinet(Long utilisateurId, Long cabinetId) throws DentalSoftException;

    List<Long> listerSecretairesDuMedecin(Long medecinId) throws DentalSoftException;

    List<Long> listerMedecinsDeLaSecretaire(Long secretaireId) throws DentalSoftException;

    void associerSecretaire(Long medecinId, Long secretaireId) throws DentalSoftException;

    void dissocierSecretaire(Long medecinId, Long secretaireId) throws DentalSoftException;
}
