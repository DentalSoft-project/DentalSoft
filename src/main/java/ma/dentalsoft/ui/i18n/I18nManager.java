package ma.dentalsoft.ui.i18n;

import javafx.geometry.NodeOrientation;
import javafx.scene.Parent;

import java.awt.Component;
import java.awt.ComponentOrientation;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Gestionnaire d'internationalisation (FR / EN / AR avec support RTL dynamique)
 * partagé entre Swing et JavaFX (§6).
 */
public final class I18nManager {

    public enum Langue {
        FR("FR", "Français", Locale.FRENCH, false),
        EN("EN", "English", Locale.ENGLISH, false),
        AR("AR", "العربية", new Locale("ar"), true);

        private final String code;
        private final String libelle;
        private final Locale locale;
        private final boolean rtl;

        Langue(String code, String libelle, Locale locale, boolean rtl) {
            this.code = code;
            this.libelle = libelle;
            this.locale = locale;
            this.rtl = rtl;
        }

        public String code() { return code; }
        public String libelle() { return libelle; }
        public Locale locale() { return locale; }
        public boolean isRtl() { return rtl; }

        @Override
        public String toString() { return code + " · " + libelle; }
    }

    private static final String BUNDLE_BASE = "i18n.messages";
    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
    private static volatile Langue langueCourante = Langue.FR;
    private static volatile ResourceBundle bundleCourant = chargerBundle(Langue.FR);

    private I18nManager() {}

    public static Langue getLangue() {
        return langueCourante;
    }

    public static boolean isRtl() {
        return langueCourante.isRtl();
    }

    public static void setLangue(Langue langue) {
        if (langue == null || langue == langueCourante) return;
        langueCourante = langue;
        bundleCourant = chargerBundle(langue);
        Locale.setDefault(langue.locale());
        for (Runnable listener : LISTENERS) {
            try { listener.run(); } catch (RuntimeException ignored) {}
        }
    }

    public static String get(String key) {
        if (key == null) return "";
        try {
            return bundleCourant.getString(key);
        } catch (MissingResourceException e) {
            return key;
        }
    }

    public static void addListener(Runnable listener) {
        if (listener != null && !LISTENERS.contains(listener)) {
            LISTENERS.add(listener);
        }
    }

    public static void removeListener(Runnable listener) {
        LISTENERS.remove(listener);
    }

    /** Applique l'orientation LTR ou RTL (Arabe) sur toute une arborescence Swing. */
    public static void applyOrientation(Component root) {
        if (root == null) return;
        ComponentOrientation orientation = isRtl()
                ? ComponentOrientation.RIGHT_TO_LEFT
                : ComponentOrientation.LEFT_TO_RIGHT;
        root.applyComponentOrientation(orientation);
        root.revalidate();
        root.repaint();
    }

    /** Applique l'orientation LTR ou RTL (Arabe) sur une scène JavaFX. */
    public static void applyFxOrientation(Parent root) {
        if (root == null) return;
        root.setNodeOrientation(isRtl()
                ? NodeOrientation.RIGHT_TO_LEFT
                : NodeOrientation.LEFT_TO_RIGHT);
    }

    private static ResourceBundle chargerBundle(Langue langue) {
        return ResourceBundle.getBundle(BUNDLE_BASE, langue.locale());
    }
}
