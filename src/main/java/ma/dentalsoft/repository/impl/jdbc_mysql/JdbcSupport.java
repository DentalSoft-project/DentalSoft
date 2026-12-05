package ma.dentalsoft.repository.impl.jdbc_mysql;

import ma.dentalsoft.domain.BaseEntity;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;

final class JdbcSupport {

    /** Colonnes d'audit communes (RG6), à ajouter à chaque SELECT. */
    static final String AUDIT_COLS =
            "date_creation, date_derniere_modification, cree_par, modifie_par";

    private JdbcSupport() {}

    static void setNullableLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value != null) ps.setLong(index, value);
        else ps.setNull(index, Types.BIGINT);
    }

    static Long getNullableLong(ResultSet rs, String column) throws SQLException {
        long v = rs.getLong(column);
        return rs.wasNull() ? null : v;
    }

    static LocalDateTime getDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts != null ? ts.toLocalDateTime() : null;
    }

    /** Remplit id + colonnes d'audit de BaseEntity. */
    static void mapBase(ResultSet rs, BaseEntity e) throws SQLException {
        e.setId(rs.getLong("id"));
        e.setDateCreation(getDateTime(rs, "date_creation"));
        e.setDateDerniereModification(getDateTime(rs, "date_derniere_modification"));
        e.setCreePar(getNullableLong(rs, "cree_par"));
        e.setModifiePar(getNullableLong(rs, "modifie_par"));
    }
}