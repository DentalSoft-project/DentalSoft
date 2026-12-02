package ma.dentalsoft.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Logger;

/** Crée la connexion JDBC à partir de application.properties. Échoue clairement si impossible. */
public final class JdbcConnectionFactory {

    private static final Logger LOGGER = Logger.getLogger(JdbcConnectionFactory.class.getName());

    private JdbcConnectionFactory() {}

    public static Connection getConnection() throws SQLException {
        return createConnection(charger());
    }

    public static Connection createConnection(Properties props) {
        var driver = requis(props, "dataSource.driver");
        var url = requis(props, "dataSource.url");
        var user = requis(props, "dataSource.user");
        var pass = requis(props, "dataSource.pass");
        try {
            Class.forName(driver);
            return DriverManager.getConnection(url, user, pass);
        } catch (ClassNotFoundException e) {
            LOGGER.warning("Pilote JDBC indisponible.");
            throw new IllegalStateException("Connexion à la base de données impossible.");
        } catch (SQLException e) {
            LOGGER.warning("Connexion à la base de données impossible.");
            throw new IllegalStateException("Connexion à la base de données impossible.");
        }
    }

    private static String requis(Properties props, String cle) {
        var valeur = props.getProperty(cle);
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalStateException("Configuration de la base de données indisponible.");
        }
        return valeur.trim();
    }

    private static Properties charger() {
        Properties props = new Properties();
        try (InputStream in = JdbcConnectionFactory.class.getResourceAsStream("/application.properties")) {
            if (in == null) {
                throw new IllegalStateException(
                        "Fichier /application.properties introuvable dans src/main/resources");
            }
            props.load(in);
            return props;
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de /application.properties impossible", e);
        }
    }
}
