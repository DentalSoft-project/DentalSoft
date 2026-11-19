package ma.dentalsoft.repository.api;

import ma.dentalsoft.domain.JournalAudit;
import java.util.List;

public interface JournalAuditRepository {
    void save(JournalAudit log);
    /** Les 1000 entrées les plus récentes. */
    List<JournalAudit> findAll();
}