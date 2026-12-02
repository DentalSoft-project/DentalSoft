package ma.dentalsoft.config;

import java.sql.Connection;
import java.sql.SQLException;

public final class TransactionManager {

    @FunctionalInterface
    public interface SqlAction<T> {
        T execute(Connection connection) throws SQLException;
    }

    public <T> T execute(SqlAction<T> action) throws SQLException {
        try (Connection connection = JdbcConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = action.execute(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void executeVoid(VoidSqlAction action) throws SQLException {
        execute(connection -> {
            action.execute(connection);
            return null;
        });
    }

    @FunctionalInterface
    public interface VoidSqlAction {
        void execute(Connection connection) throws SQLException;
    }
}
