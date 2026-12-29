package ma.dentalsoft.service.api;

import ma.dentalsoft.dto.FileAttenteItemDTO;
import ma.dentalsoft.exceptions.DentalSoftException;

import java.util.List;

/** Service métier du parcours patient en salle d'attente (§3). */
public interface FileAttenteService {

    /** Liste les rendez-vous du jour (filtrés par cabinet et optionnellement par médecin). */
    List<FileAttenteItemDTO> listerFileDuJour(Long medecinId) throws DentalSoftException;

    /** La secrétaire confirme la présence du patient : Planifié -> En attente + notifie le médecin. */
    FileAttenteItemDTO confirmerPresence(Long rdvId, String salle) throws DentalSoftException;

    /** Le médecin appelle le patient : En attente -> Appelé + notifie TOUTES ses secrétaires. */
    FileAttenteItemDTO appelerPatient(Long rdvId) throws DentalSoftException;

    /** Le médecin fait entrer le patient en consultation : Appelé/En attente -> En consultation. */
    FileAttenteItemDTO demarrerConsultation(Long rdvId) throws DentalSoftException;

    /** Passage en attente de paiement après clôture de la consultation : En consultation -> Attente paiement. */
    FileAttenteItemDTO passerEnAttentePaiement(Long rdvId) throws DentalSoftException;

    /** Clôture du passage en file d'attente : En consultation / Attente paiement -> Clôturé. */
    FileAttenteItemDTO cloturerPassage(Long rdvId) throws DentalSoftException;
}
