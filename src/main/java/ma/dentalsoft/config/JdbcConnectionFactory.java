package ma.dentalsoft.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Crée la connexion JDBC à partir de application.properties. Échoue clairement si impossible. */
public final class JdbcConnectionFactory {

    private JdbcConnectionFactory() {}

    public static Connection getConnection() throws SQLException {
        return createConnection(charger());
    }

    public static Connection createConnection(Properties props) throws SQLException {
        var driver = resoudre(props, "dataSource.driver", "DENTALSOFT_DB_DRIVER");
        var url = normaliserTimezoneUrl(resoudre(props, "dataSource.url", "DENTALSOFT_DB_URL"));
        var user = resoudre(props, "dataSource.user", "DENTALSOFT_DB_USER");
        var pass = resoudre(props, "dataSource.pass", "DENTALSOFT_DB_PASS");
        try {
            Class.forName(driver);
            return DriverManager.getConnection(url, user, pass);
        } catch (ClassNotFoundException e) {
            throw new SQLException("Pilote JDBC introuvable : " + driver, e);
        } catch (SQLException e) {
            throw new SQLException(
                    "Connexion à MySQL impossible (" + url + ") : " + e.getMessage()
                            + "\nVérifie que MySQL est démarré, que db/install.sql a été exécuté "
                            + "et que les variables d'environnement ou application.properties sont valides.", e);
        }
    }

    /**
     * Aligne le fuseau horaire JDBC sur celui du poste local si l'URL force serverTimezone=UTC,
     * afin d'éviter le décalage de +1h (ex. 23h03 affiché comme 00h03 le lendemain).
     */
    private static String normaliserTimezoneUrl(String url) {
        if (url == null || url.isBlank()) {
            return url;
        }
        String rawTz = java.time.ZoneId.systemDefault().getId();
        String localTz = "Z".equals(rawTz) ? "UTC" : rawTz;
        String lower = url.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("servertimezone=")) {
            return url.replaceAll("(?i)serverTimezone=[^&]+", "serverTimezone=" + localTz);
        }
        if (!lower.contains("connectiontimezone=")) {
            return url + (url.contains("?") ? "&" : "?") + "serverTimezone=" + localTz;
        }
        return url;
    }

    private static String resoudre(Properties props, String cleProp, String cleEnv) {
        String sys = System.getProperty(cleProp);
        if (sys != null && !sys.isBlank()) {
            return sys.trim();
        }
        String env = System.getenv(cleEnv);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        return requis(props, cleProp);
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
