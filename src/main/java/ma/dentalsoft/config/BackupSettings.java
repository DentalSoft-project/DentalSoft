package ma.dentalsoft.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Paramètres de sauvegarde, lus dans application.properties (mêmes clés que JdbcConnectionFactory). */
public final class BackupSettings {

    private final String host;
    private final String port;
    private final String database;
    private final String user;
    private final String password;
    private final String mysqldump;
    private final Path dossier;

    private BackupSettings(String host, String port, String database, String user,
                           String password, String mysqldump, Path dossier) {
        this.host = host;
        this.port = port;
        this.database = database;
        this.user = user;
        this.password = password;
        this.mysqldump = mysqldump;
        this.dossier = dossier;
    }

    public static BackupSettings load() {
        Properties p = new Properties();
        try (InputStream in = BackupSettings.class.getResourceAsStream("/application.properties")) {
            if (in == null)
                throw new IllegalStateException("Fichier /application.properties introuvable");
            p.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de application.properties impossible", e);
        }

        String url = requis(p, "dataSource.url");
        Matcher m = Pattern.compile("jdbc:mysql://([^:/]+)(?::(\\d+))?/([^?;]+)").matcher(url);
        if (!m.find())
            throw new IllegalStateException("dataSource.url non reconnue pour la sauvegarde : " + url);

        return new BackupSettings(
                m.group(1),
                m.group(2) != null ? m.group(2) : "3306",
                m.group(3),
                requis(p, "dataSource.user"),
                p.getProperty("dataSource.pass", "").trim(),
                p.getProperty("backup.mysqldump", "mysqldump").trim(),
                Paths.get(p.getProperty("backup.dir", "backups").trim()).toAbsolutePath());
    }

    private static String requis(Properties p, String cle) {
        String v = p.getProperty(cle);
        if (v == null || v.isBlank())
            throw new IllegalStateException("Propriété obligatoire absente : " + cle);
        return v.trim();
    }

    public String host() { return host; }
    public String port() { return port; }
    public String database() { return database; }
    public String user() { return user; }
    public String password() { return password; }
    public String mysqldump() { return mysqldump; }
    public Path dossier() { return dossier; }
}