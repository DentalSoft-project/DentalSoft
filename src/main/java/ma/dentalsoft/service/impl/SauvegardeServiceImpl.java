package ma.dentalsoft.service.impl;

import ma.dentalsoft.config.BackupSettings;
import ma.dentalsoft.domain.Sauvegarde;
import ma.dentalsoft.repository.api.SauvegardeRepository;
import ma.dentalsoft.service.api.JournalAuditService;
import ma.dentalsoft.service.api.SauvegardeService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class SauvegardeServiceImpl implements SauvegardeService {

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
        LocalDateTime maintenant = LocalDateTime.now();
        String nom = "dentalsoft_" + maintenant.format(FORMAT) + ".sql";
        Path fichier = settings.dossier().resolve(nom);

        try {
            Files.createDirectories(settings.dossier());

            ProcessBuilder pb = new ProcessBuilder(
                    settings.mysqldump(),
                    "--host=" + settings.host(),
                    "--port=" + settings.port(),
                    "--user=" + settings.user(),
                    "--routines",
                    "--single-transaction",
                    "--default-character-set=utf8mb4",
                    "--result-file=" + fichier,
                    settings.database());
            // Mot de passe via variable d'environnement : il n'apparaît pas dans la ligne de commande.
            pb.environment().put("MYSQL_PWD", settings.password());
            pb.redirectErrorStream(true);

            Process process = pb.start();
            String sortie = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!process.waitFor(2, TimeUnit.MINUTES)) {
                process.destroyForcibly();
                throw new IllegalStateException("La sauvegarde a dépassé le délai de 2 minutes.");
            }
            if (process.exitValue() != 0) {
                Files.deleteIfExists(fichier);
                throw new IllegalStateException("mysqldump a échoué : " + sortie.trim());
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

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Impossible d'exécuter mysqldump (vérifiez qu'il est installé et dans le PATH, "
                            + "ou renseignez backup.mysqldump dans application.properties) : " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Sauvegarde interrompue.", e);
        }
    }

    @Override
    public List<Sauvegarde> lister() {
        return repo.findAll();
    }
}