package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.BackupSettings;
import ma.dentalsoft.config.JdbcConnectionFactory;
import ma.dentalsoft.domain.Permission;
import ma.dentalsoft.domain.Sauvegarde;
import ma.dentalsoft.repository.api.SauvegardeRepository;
import ma.dentalsoft.service.api.JournalAuditService;
import ma.dentalsoft.service.api.SauvegardeService;
import ma.dentalsoft.session.SessionManager;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SauvegardeServiceImpl implements SauvegardeService {

    private static final Logger LOGGER = Logger.getLogger(SauvegardeServiceImpl.class.getName());
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final SauvegardeRepository repo;
    private final JournalAuditService audit;
    private final BackupSettings settings;

    public SauvegardeServiceImpl(SauvegardeRepository repo, JournalAuditService audit, BackupSettings settings) {
        this.repo = repo;
        this.audit = audit;
        this.settings = settings;
    }

    @Override
    public Sauvegarde creer(Long userId) {
        SessionManager.getInstance().exiger(Permission.SAUVEGARDES_CREER);
        LocalDateTime maintenant = LocalDateTime.now();
        String nom = "dentalsoft_" + maintenant.format(FORMAT) + ".sql";
        Path fichier = settings.dossier().resolve(nom);

        try {
            Files.createDirectories(settings.dossier());

            String executable = resoudreMysqldump(settings.mysqldump());
            boolean dumpOk = executable != null && tenterMysqldump(executable, fichier);
            if (!dumpOk) {
                LOGGER.log(Level.INFO, "mysqldump indisponible : bascule sur export SQL natif JDBC.");
                exporterViaJdbc(fichier, maintenant);
            }

            Sauvegarde s = new Sauvegarde();
            s.setNomFichier(nom);
            s.setCheminAcces(fichier.toString());
            s.setTailleKo(Math.max(1, Files.size(fichier) / 1024));
            s.setDateCreation(maintenant);
            s.setCreePar(userId);
            repo.save(s);

            audit.enregistrer(userId, "SAUVEGARDE", "Base de données", "Sauvegarde créée : " + nom);
            return s;

        } catch (IOException | SQLException e) {
            try { Files.deleteIfExists(fichier); } catch (IOException ignored) { }
            throw new IllegalStateException("Impossible de créer la sauvegarde : " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            try { Files.deleteIfExists(fichier); } catch (IOException ignored) { }
            throw new IllegalStateException("Sauvegarde interrompue.", e);
        }
    }

    private boolean tenterMysqldump(String executable, Path fichier) throws InterruptedException {
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    executable,
                    "--host=" + settings.host(),
                    "--port=" + settings.port(),
                    "--user=" + settings.user(),
                    "--routines",
                    "--single-transaction",
                    "--default-character-set=utf8mb4",
                    "--result-file=" + fichier,
                    settings.database());
            pb.environment().put("MYSQL_PWD", settings.password());
            pb.redirectErrorStream(true);

            Process process = pb.start();
            String sortie = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!process.waitFor(2, TimeUnit.MINUTES)) {
                process.destroyForcibly();
                throw new IllegalStateException("La sauvegarde a dépassé le délai de 2 minutes.");
            }
            if (process.exitValue() != 0) {
                LOGGER.log(Level.WARNING, "mysqldump a retourné {0} : {1}",
                        new Object[]{process.exitValue(), sortie.trim()});
                Files.deleteIfExists(fichier);
                return false;
            }
            return Files.exists(fichier) && Files.size(fichier) > 0;
        } catch (IOException ex) {
            LOGGER.log(Level.FINE, "Impossible de lancer mysqldump ({0}) : {1}",
                    new Object[]{executable, ex.getMessage()});
            return false;
        }
    }

    /** Recherche mysqldump configuré ou dans les emplacements standards Windows (MySQL / XAMPP / WAMP / Laragon). */
    private static String resoudreMysqldump(String configured) {
        if (configured != null && !configured.isBlank()) {
            Path p = Paths.get(configured);
            if (p.isAbsolute() && Files.isRegularFile(p)) {
                return p.toString();
            }
        }
        String[] racines = {
                "C:\\Program Files\\MySQL",
                "C:\\Program Files (x86)\\MySQL",
                "C:\\xampp\\mysql",
                "C:\\wamp64\\bin\\mysql",
                "C:\\laragon\\bin\\mysql"
        };
        for (String racine : racines) {
            Path dir = Paths.get(racine);
            if (!Files.isDirectory(dir)) {
                continue;
            }
            Path direct = dir.resolve("bin").resolve("mysqldump.exe");
            if (Files.isRegularFile(direct)) {
                return direct.toString();
            }
            try (DirectoryStream<Path> sousDossiers = Files.newDirectoryStream(dir)) {
                for (Path sub : sousDossiers) {
                    Path candidat = sub.resolve("bin").resolve("mysqldump.exe");
                    if (Files.isRegularFile(candidat)) {
                        return candidat.toString();
                    }
                }
            } catch (IOException ignored) {
                // Dossier inaccessible
            }
        }
        return configured != null && !configured.isBlank() ? configured : "mysqldump";
    }

    /** Export SQL complet via JDBC pur (structure SHOW CREATE TABLE + données INSERT), sans dépendre de mysqldump. */
    private void exporterViaJdbc(Path fichier, LocalDateTime maintenant) throws IOException, SQLException {
        try (Connection cn = JdbcConnectionFactory.getConnection();
             BufferedWriter out = Files.newBufferedWriter(fichier, StandardCharsets.UTF_8)) {
            out.write("-- DentalSoft — Sauvegarde SQL générée via JDBC le " + maintenant + "\n");
            out.write("-- Base : " + settings.database() + "\n\n");
            out.write("SET NAMES utf8mb4;\n");
            out.write("SET FOREIGN_KEY_CHECKS = 0;\n\n");

            List<String> tables = new ArrayList<>();
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT table_name FROM information_schema.tables "
                            + "WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE' ORDER BY table_name");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tables.add(rs.getString(1));
                }
            }

            for (String table : tables) {
                String qTable = "`" + table.replace("`", "``") + "`";
                out.write("-- Table " + qTable + "\n");
                out.write("DROP TABLE IF EXISTS " + qTable + ";\n");
                try (Statement st = cn.createStatement();
                     ResultSet rs = st.executeQuery("SHOW CREATE TABLE " + qTable)) {
                    if (rs.next()) {
                        out.write(rs.getString(2) + ";\n\n");
                    }
                }
                try (Statement st = cn.createStatement();
                     ResultSet rs = st.executeQuery("SELECT * FROM " + qTable)) {
                    ResultSetMetaData meta = rs.getMetaData();
                    int cols = meta.getColumnCount();
                    while (rs.next()) {
                        StringBuilder sb = new StringBuilder("INSERT INTO ").append(qTable).append(" VALUES (");
                        for (int i = 1; i <= cols; i++) {
                            if (i > 1) sb.append(", ");
                            Object val = rs.getObject(i);
                            sb.append(formaterValeurSql(val));
                        }
                        sb.append(");\n");
                        out.write(sb.toString());
                    }
                }
                out.write("\n");
            }
            out.write("SET FOREIGN_KEY_CHECKS = 1;\n");
        }
    }

    private static String formaterValeurSql(Object val) {
        if (val == null) {
            return "NULL";
        }
        if (val instanceof Number) {
            return val.toString();
        }
        if (val instanceof Boolean b) {
            return b ? "1" : "0";
        }
        if (val instanceof byte[] bytes) {
            StringBuilder hex = new StringBuilder("0x");
            for (byte b : bytes) {
                hex.append(String.format("%02X", b));
            }
            return hex.toString();
        }
        String s = val.toString()
                .replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
        return "'" + s + "'";
    }

    @Override
    public List<Sauvegarde> lister() {
        SessionManager.getInstance().exiger(Permission.SAUVEGARDES_CONSULTER);
        return repo.findAll();
    }
}
