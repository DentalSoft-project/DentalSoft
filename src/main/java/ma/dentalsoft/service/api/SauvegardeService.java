package ma.dentalsoft.service.api;

import ma.dentalsoft.domain.Sauvegarde;
import java.util.List;

public interface SauvegardeService {
    /** Lance un mysqldump, enregistre la sauvegarde et la trace dans l'audit. */
    Sauvegarde creer(Long userId);
    List<Sauvegarde> lister();
}