package ma.dentalsoft.ui.controllers;

import ma.dentalsoft.dto.FileAttenteItemDTO;
import ma.dentalsoft.exceptions.DentalSoftException;
import ma.dentalsoft.service.api.FileAttenteService;

import java.util.List;
import java.util.Objects;

/** Contrôleur MVC de la salle d'attente / file d'attente. */
public class FileAttenteController {

    private final FileAttenteService fileAttenteService;

    public FileAttenteController(FileAttenteService fileAttenteService) {
        this.fileAttenteService = Objects.requireNonNull(fileAttenteService, "fileAttenteService");
    }

    public List<FileAttenteItemDTO> listerFileDuJour(Long medecinId) throws DentalSoftException {
        return fileAttenteService.listerFileDuJour(medecinId);
    }

    public FileAttenteItemDTO confirmerPresence(Long rdvId, String salle) throws DentalSoftException {
        return fileAttenteService.confirmerPresence(rdvId, salle);
    }

    public FileAttenteItemDTO appelerPatient(Long rdvId) throws DentalSoftException {
        return fileAttenteService.appelerPatient(rdvId);
    }

    public FileAttenteItemDTO demarrerConsultation(Long rdvId) throws DentalSoftException {
        return fileAttenteService.demarrerConsultation(rdvId);
    }

    public FileAttenteItemDTO passerEnAttentePaiement(Long rdvId) throws DentalSoftException {
        return fileAttenteService.passerEnAttentePaiement(rdvId);
    }

    public FileAttenteItemDTO cloturerPassage(Long rdvId) throws DentalSoftException {
        return fileAttenteService.cloturerPassage(rdvId);
    }
}
