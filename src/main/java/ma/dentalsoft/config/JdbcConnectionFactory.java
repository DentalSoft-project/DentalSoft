package ma.dentalsoft.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class JdbcConnectionFactory {

    private JdbcConnectionFactory() {
    }

    public static Connection getConnection() throws SQLException {
        Properties props = charger();
        try {
            Class.forName(requis(props, "dataSource.driver"));
            return DriverManager.getConnection(
                    requis(props, "dataSource.url"),
                    requis(props, "dataSource.user"),
                    requis(props, "dataSource.pass")
            );
        } catch (ClassNotFoundException e) {
            throw new SQLException("Pilote JDBC introuvable", e);
        }
    }

    private static Properties charger() {
        Properties props = new Properties();
        try (InputStream in = JdbcConnectionFactory.class.getResourceAsStream("/application.properties")) {
            if (in == null) {
                throw new IllegalStateException("application.properties introuvable");
            }
            props.load(in);
            return props;
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de application.properties impossible", e);
        }
    }

    private static String requis(Properties props, String cle) {
        String valeur = props.getProperty(cle);
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalStateException("Propriété obligatoire absente : " + cle);
        }
        return valeur.trim();
    }
}
