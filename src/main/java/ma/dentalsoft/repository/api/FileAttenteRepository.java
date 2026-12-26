package ma.dentalsoft.repository.api;

import ma.dentalsoft.dto.FileAttenteItemDTO;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Contrat d'accès à la file d'attente / salle d'attente du jour. */
public interface FileAttenteRepository {

    List<FileAttenteItemDTO> listerRdvDuJour(Connection cn, LocalDate jour, Long cabinetId, Long medecinId)
            throws SQLException;

    Optional<FileAttenteItemDTO> trouverParRdvId(Connection cn, Long rdvId) throws SQLException;

    void confirmerArrivee(Connection cn, Long rdvId, String salle, LocalDateTime arriveeAt, Long modifiePar)
            throws SQLException;

    void changerStatut(Connection cn, Long rdvId, String nouveauStatut, Long modifiePar)
            throws SQLException;
}
