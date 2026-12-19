package ma.dentalsoft.ui.theme;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Gestionnaire des préférences esthétiques et de la photo de profil par compte utilisateur
 * (Admin, Médecin, Secrétaire). Stockage persistant dans ~/.dentalsoft/ sans dépendre de MySQL.
 */
public final class UserAppearancePrefs {

    public enum ThemeMode {
        CLAIR("Mode Clair (Clinique)"),
        SOMBRE("Mode Sombre (Repos visuel)");

        private final String libelle;

        ThemeMode(String libelle) {
            this.libelle = libelle;
        }

        public String libelle() {
            return libelle;
        }

        @Override
        public String toString() {
            return libelle;
        }
    }

    public enum Densite {
        CONFORT("Confort (48 px)", 48),
        COMPACTE("Compacte (36 px)", 36);

        private final String libelle;
        private final int hauteurLigne;

        Densite(String libelle, int hauteurLigne) {
            this.libelle = libelle;
            this.hauteurLigne = hauteurLigne;
        }

        public int hauteurLigne() {
            return hauteurLigne;
        }

        @Override
        public String toString() {
            return libelle;
        }
    }

    public record AvatarColorOption(String code, String libelle, Color couleur) {
        @Override
        public String toString() {
            return libelle;
        }
    }

    public static final List<AvatarColorOption> PALETTE_AVATARS = List.of(
            new AvatarColorOption("BLEU_CLINIQUE", "Bleu Clinique", new Color(0x1F4E79)),
            new AvatarColorOption("EMERAUDE", "Émeraude DentalSoft", new Color(0x0D9488)),
            new AvatarColorOption("INDIGO", "Indigo Praticien", new Color(0x4338CA)),
            new AvatarColorOption("AMBRE", "Ambre Secrétariat", new Color(0xD97706)),
            new AvatarColorOption("PRUNE", "Prune Administration", new Color(0x7E22CE)),
            new AvatarColorOption("ARDOISE", "Ardoise Moderne", new Color(0x334155))
    );

    private static final Path DOSSIER_BASE = Paths.get(
            System.getProperty("user.home", "."), ".dentalsoft");
    private static final Path DOSSIER_AVATARS = DOSSIER_BASE.resolve("avatars");
    private static final Path FICHIER_PREFS = DOSSIER_BASE.resolve("appearance.properties");

    private static final Map<String, BufferedImage> CACHE_IMAGES = new ConcurrentHashMap<>();
    private static final List<Runnable> ECOUTEURS = new CopyOnWriteArrayList<>();

    private UserAppearancePrefs() {
    }

    public static void addListener(Runnable listener) {
        if (listener != null) {
            ECOUTEURS.add(listener);
        }
    }

    public static void removeListener(Runnable listener) {
        ECOUTEURS.remove(listener);
    }

    private static void notifierChangement() {
        for (Runnable listener : ECOUTEURS) {
            try {
                listener.run();
            } catch (RuntimeException ignored) {
            }
        }
    }

    public static BufferedImage chargerAvatar(String login) {
        if (login == null || login.isBlank()) {
            return null;
        }
        String cle = normaliserLogin(login);
        BufferedImage enCache = CACHE_IMAGES.get(cle);
        if (enCache != null) {
            return enCache;
        }
        Path fichier = DOSSIER_AVATARS.resolve(cle + ".png");
        if (!Files.exists(fichier)) {
            return null;
        }
        try {
            BufferedImage img = ImageIO.read(fichier.toFile());
            if (img != null) {
                CACHE_IMAGES.put(cle, img);
            }
            return img;
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Recadre en carré centré, redimensionne en 256x256 et sauvegarde la photo de profil de l'utilisateur.
     */
    public static BufferedImage enregistrerAvatar(String login, File sourceFile) throws IOException {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Identifiant utilisateur manquant.");
        }
        BufferedImage source = ImageIO.read(sourceFile);
        if (source == null) {
            throw new IOException("Le fichier sélectionné n'est pas une image reconnue (PNG, JPG, GIF).");
        }
        int cote = Math.min(source.getWidth(), source.getHeight());
        int x = (source.getWidth() - cote) / 2;
        int y = (source.getHeight() - cote) / 2;
        BufferedImage carre = source.getSubimage(x, y, cote, cote);

        int cibleTaille = 256;
        BufferedImage redimensionnee = new BufferedImage(cibleTaille, cibleTaille, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = redimensionnee.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.drawImage(carre, 0, 0, cibleTaille, cibleTaille, null);
        } finally {
            g2.dispose();
        }

        Files.createDirectories(DOSSIER_AVATARS);
        String cle = normaliserLogin(login);
        Path cible = DOSSIER_AVATARS.resolve(cle + ".png");
        ImageIO.write(redimensionnee, "png", cible.toFile());
        CACHE_IMAGES.put(cle, redimensionnee);
        notifierChangement();
        return redimensionnee;
    }

    public static void supprimerAvatar(String login) throws IOException {
        if (login == null || login.isBlank()) {
            return;
        }
        String cle = normaliserLogin(login);
        CACHE_IMAGES.remove(cle);
        Path cible = DOSSIER_AVATARS.resolve(cle + ".png");
        Files.deleteIfExists(cible);
        notifierChangement();
    }

    public static AvatarColorOption getCouleurAvatar(String login) {
        String code = lirePropriete(cleUtilisateur(login, "avatarColor"), PALETTE_AVATARS.get(0).code());
        for (AvatarColorOption opt : PALETTE_AVATARS) {
            if (opt.code().equalsIgnoreCase(code)) {
                return opt;
            }
        }
        return PALETTE_AVATARS.get(0);
    }

    public static void setCouleurAvatar(String login, AvatarColorOption option) {
        if (login == null || option == null) {
            return;
        }
        ecrirePropriete(cleUtilisateur(login, "avatarColor"), option.code());
        notifierChangement();
    }

    public static ThemeMode getThemeMode(String login) {
        String val = lirePropriete(cleUtilisateur(login, "theme"), ThemeMode.CLAIR.name());
        try {
            return ThemeMode.valueOf(val);
        } catch (IllegalArgumentException e) {
            return ThemeMode.CLAIR;
        }
    }

    public static void setThemeMode(String login, ThemeMode mode) {
        if (login == null || mode == null) {
            return;
        }
        ecrirePropriete(cleUtilisateur(login, "theme"), mode.name());
        UiTheme.applyAppearance(mode, getDensite(login), getTaillePolice(login));
        notifierChangement();
    }

    public static Densite getDensite(String login) {
        String val = lirePropriete(cleUtilisateur(login, "density"), Densite.CONFORT.name());
        try {
            return Densite.valueOf(val);
        } catch (IllegalArgumentException e) {
            return Densite.CONFORT;
        }
    }

    public static void setDensite(String login, Densite densite) {
        if (login == null || densite == null) {
            return;
        }
        ecrirePropriete(cleUtilisateur(login, "density"), densite.name());
        UiTheme.applyAppearance(getThemeMode(login), densite, getTaillePolice(login));
        notifierChangement();
    }

    public static int getTaillePolice(String login) {
        String val = lirePropriete(cleUtilisateur(login, "fontScale"), "100");
        try {
            int pct = Integer.parseInt(val);
            return pct < 90 || pct > 120 ? 100 : pct;
        } catch (NumberFormatException e) {
            return 100;
        }
    }

    public static void setTaillePolice(String login, int pourcentage) {
        if (login == null) {
            return;
        }
        int borne = Math.max(90, Math.min(115, pourcentage));
        ecrirePropriete(cleUtilisateur(login, "fontScale"), String.valueOf(borne));
        UiTheme.applyAppearance(getThemeMode(login), getDensite(login), borne);
        notifierChangement();
    }

    public static void appliquerPreferencesUtilisateur(String login) {
        if (login == null || login.isBlank()) {
            return;
        }
        UiTheme.applyAppearance(getThemeMode(login), getDensite(login), getTaillePolice(login));
    }

    private static String cleUtilisateur(String login, String suffixe) {
        return "user." + normaliserLogin(login) + "." + suffixe;
    }

    private static String normaliserLogin(String login) {
        return login == null ? "anonyme" : login.trim().toLowerCase().replaceAll("[^a-z0-9._-]", "_");
    }

    private static synchronized String lirePropriete(String cle, String defaut) {
        if (!Files.exists(FICHIER_PREFS)) {
            return defaut;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(FICHIER_PREFS)) {
            props.load(in);
            return props.getProperty(cle, defaut);
        } catch (IOException e) {
            return defaut;
        }
    }

    private static synchronized void ecrirePropriete(String cle, String valeur) {
        Properties props = new Properties();
        if (Files.exists(FICHIER_PREFS)) {
            try (InputStream in = Files.newInputStream(FICHIER_PREFS)) {
                props.load(in);
            } catch (IOException ignored) {
            }
        }
        props.setProperty(cle, valeur);
        try {
            Files.createDirectories(DOSSIER_BASE);
            try (OutputStream out = Files.newOutputStream(FICHIER_PREFS)) {
                props.store(out, "DentalSoft User Appearance Preferences");
            }
        } catch (IOException ignored) {
        }
    }
}
