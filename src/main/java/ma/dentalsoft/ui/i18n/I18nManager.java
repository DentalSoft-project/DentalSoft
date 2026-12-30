package ma.dentalsoft.ui.i18n;

import com.formdev.flatlaf.FlatClientProperties;
import javafx.geometry.NodeOrientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;

import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;
import java.awt.Component;
import java.awt.ComponentOrientation;
import java.awt.Container;
import java.awt.Window;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Gestionnaire d'internationalisation (FR / EN / AR avec support RTL dynamique)
 * et traducteur récursif universel pour Swing et JavaFX (§6).
 */
public final class I18nManager {

    private static final String KEY_ORIG_TEXT = "dentalsoft.i18n.origText";
    private static final String KEY_LAST_TRANSLATED = "dentalsoft.i18n.lastTranslated";
    private static final String KEY_ORIG_PLACEHOLDER = "dentalsoft.i18n.origPlaceholder";
    private static final String KEY_COMBO_WRAPPED = "dentalsoft.i18n.comboWrapped";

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
    private static final Map<String, String> DICT_EN = chargerDictionnaire("/i18n/ui_en.properties");
    private static final Map<String, String> DICT_AR = chargerDictionnaire("/i18n/ui_ar.properties");

    private static volatile Langue langueCourante = Langue.FR;
    private static volatile ResourceBundle bundleCourant = chargerBundle(Langue.FR);

    private I18nManager() {}

    public static Langue getLangue() {
        return langueCourante;
    }

    public static boolean isEnglish() {
        return langueCourante == Langue.EN;
    }

    public static boolean isRtl() {
        return langueCourante.isRtl();
    }

    /** Bascule rapidement entre le mode Anglais (EN) et Français (FR). */
    public static Langue toggleEnglish() {
        Langue cible = (langueCourante == Langue.EN) ? Langue.FR : Langue.EN;
        setLangue(cible);
        return cible;
    }

    public static void setLangue(Langue langue) {
        if (langue == null || langue == langueCourante) return;
        langueCourante = langue;
        bundleCourant = chargerBundle(langue);
        Locale.setDefault(langue.locale());
        translateAllWindows();
        for (Runnable listener : LISTENERS) {
            try { listener.run(); } catch (RuntimeException ignored) {}
        }
    }

    public static void translateAllWindows() {
        Runnable task = () -> {
            for (Window w : Window.getWindows()) {
                if (w != null && w.isDisplayable()) {
                    translateTree(w);
                }
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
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

    /** Traduit un texte français arbitraire vers la langue courante (FR, EN ou AR). */
    public static String translateText(String frenchText) {
        if (frenchText == null || frenchText.isBlank() || langueCourante == Langue.FR) {
            return frenchText;
        }
        Map<String, String> dict = langueCourante == Langue.EN ? DICT_EN : DICT_AR;
        String trimmed = frenchText.trim();

        // 1. Correspondance exacte
        String exact = dict.get(trimmed);
        if (exact != null) {
            return exact;
        }

        // 2. Motifs dynamiques courants (EN & AR)
        if (langueCourante == Langue.EN) {
            if (trimmed.startsWith("Bonjour ")) {
                return "Hello " + trimmed.substring("Bonjour ".length());
            }
            if (trimmed.startsWith("Mon espace  >  ")) {
                String suite = trimmed.substring("Mon espace  >  ".length());
                return "My Workspace  >  " + translateText(suite);
            }
            if (trimmed.startsWith("Administration  >  ")) {
                String suite = trimmed.substring("Administration  >  ".length());
                return "Administration  >  " + translateText(suite);
            }
            if (trimmed.startsWith("Dossier #")) {
                return "Record #" + trimmed.substring("Dossier #".length());
            }
            if (trimmed.startsWith("Facture ")) {
                return "Invoice " + trimmed.substring("Facture ".length());
            }
            if (trimmed.startsWith("Consultation #")) {
                return "Consultation #" + trimmed.substring("Consultation #".length());
            }
            if (trimmed.startsWith("Dernière visite : ")) {
                return "Last visit: " + trimmed.substring("Dernière visite : ".length());
            }
            if (trimmed.startsWith("Dernière mise à jour : ")) {
                return "Last updated: " + trimmed.substring("Dernière mise à jour : ".length());
            }
            if (trimmed.startsWith("Total : ")) {
                return "Total: " + trimmed.substring("Total : ".length());
            }
            if (trimmed.startsWith("<html>") && trimmed.endsWith("</html>")) {
                return trimmed
                        .replace("Ajouter un utilisateur", "Add User")
                        .replace("Gérer les médecins", "Manage Doctors")
                        .replace("Consulter les rapports", "View Reports")
                        .replace("Paramètres système", "System Settings")
                        .replace("Salle<br>d'attente", "Waiting<br>Room")
                        .replace("Ajouter<br>un patient", "Add<br>Patient")
                        .replace("Ouvrir<br>l'agenda", "Open<br>Schedule")
                        .replace("Caisse &<br>Factures", "Cashier &<br>Billing")
                        .replace("Nouveau<br>rendez-vous", "New<br>Appointment");
            }
        } else if (langueCourante == Langue.AR) {
            if (trimmed.startsWith("Bonjour ")) {
                return "مرحباً " + trimmed.substring("Bonjour ".length());
            }
            if (trimmed.startsWith("Mon espace  >  ")) {
                String suite = trimmed.substring("Mon espace  >  ".length());
                return "مساحتي  >  " + translateText(suite);
            }
            if (trimmed.startsWith("Administration  >  ")) {
                String suite = trimmed.substring("Administration  >  ".length());
                return "الإدارة  >  " + translateText(suite);
            }
            if (trimmed.startsWith("Dossier #")) {
                return "الملف #" + trimmed.substring("Dossier #".length());
            }
            if (trimmed.startsWith("Facture ")) {
                return "الفاتورة " + trimmed.substring("Facture ".length());
            }
            if (trimmed.startsWith("Consultation #")) {
                return "الاستشارة #" + trimmed.substring("Consultation #".length());
            }
            if (trimmed.startsWith("Dernière visite : ")) {
                return "آخر زيارة: " + trimmed.substring("Dernière visite : ".length());
            }
            if (trimmed.startsWith("Dernière mise à jour : ")) {
                return "آخر تحديث: " + trimmed.substring("Dernière mise à jour : ".length());
            }
            if (trimmed.startsWith("Total : ")) {
                return "المجموع: " + trimmed.substring("Total : ".length());
            }
            if (trimmed.startsWith("<html>") && trimmed.endsWith("</html>")) {
                return trimmed
                        .replace("Ajouter un utilisateur", "إضافة مستخدم")
                        .replace("Gérer les médecins", "إدارة الأطباء")
                        .replace("Consulter les rapports", "عرض التقارير")
                        .replace("Paramètres système", "إعدادات النظام")
                        .replace("Salle<br>d'attente", "قاعة<br>الانتظار")
                        .replace("Ajouter<br>un patient", "إضافة<br>مريض")
                        .replace("Ouvrir<br>l'agenda", "فتح<br>الأجندة")
                        .replace("Caisse &<br>Factures", "الصندوق<br>والفواتير")
                        .replace("Nouveau<br>rendez-vous", "موعد<br>جديد");
            }
        }
        return frenchText;
    }

    /**
     * Traduit récursivement toute une arborescence Swing (JLabel, JButton, JComboBox,
     * JTabbedPane, JTable headers, TitledBorder, placeholders FlatLaf) de façon 100 % réversible.
     */
    public static void translateTree(Component root) {
        if (root == null) return;
        traduireComposant(root);
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                translateTree(child);
            }
        }
        applyOrientation(root);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void traduireComposant(Component comp) {
        if (comp instanceof JComponent jc && Boolean.TRUE.equals(jc.getClientProperty("dentalsoft.i18n.skip"))) {
            return;
        }
        if (comp instanceof JLabel label) {
            String orig = memoriserOriginal(label, label.getText());
            if (orig != null) {
                String traduit = translateText(orig);
                label.putClientProperty(KEY_LAST_TRANSLATED, traduit);
                label.setText(traduit);
            }
        } else if (comp instanceof AbstractButton btn) {
            String orig = memoriserOriginal(btn, btn.getText());
            if (orig != null) {
                String traduit = translateText(orig);
                btn.putClientProperty(KEY_LAST_TRANSLATED, traduit);
                btn.setText(traduit);
            }
        } else if (comp instanceof JTextField tf) {
            Object ph = tf.getClientProperty(FlatClientProperties.PLACEHOLDER_TEXT);
            if (ph instanceof String phStr) {
                Object saved = tf.getClientProperty(KEY_ORIG_PLACEHOLDER);
                String orig = saved instanceof String s ? s : phStr;
                if (saved == null) tf.putClientProperty(KEY_ORIG_PLACEHOLDER, orig);
                tf.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, translateText(orig));
            }
        } else if (comp instanceof JComboBox combo) {
            if (!Boolean.TRUE.equals(combo.getClientProperty(KEY_COMBO_WRAPPED))) {
                ListCellRenderer delegate = combo.getRenderer();
                combo.setRenderer((JList list, Object value, int index, boolean isSelected, boolean cellHasFocus) -> {
                    Object displayVal = value instanceof String s ? translateText(s) : value;
                    return delegate.getListCellRendererComponent(list, displayVal, index, isSelected, cellHasFocus);
                });
                combo.putClientProperty(KEY_COMBO_WRAPPED, Boolean.TRUE);
            }
            combo.repaint();
        } else if (comp instanceof JTabbedPane tabs) {
            for (int i = 0; i < tabs.getTabCount(); i++) {
                String key = KEY_ORIG_TEXT + ".tab." + i;
                Object saved = tabs.getClientProperty(key);
                String orig = saved instanceof String s ? s : tabs.getTitleAt(i);
                if (saved == null && orig != null) tabs.putClientProperty(key, orig);
                if (orig != null) tabs.setTitleAt(i, translateText(orig));
            }
        } else if (comp instanceof JTable table) {
            var colModel = table.getColumnModel();
            for (int i = 0; i < colModel.getColumnCount(); i++) {
                var col = colModel.getColumn(i);
                String key = KEY_ORIG_TEXT + ".col." + i;
                Object saved = table.getClientProperty(key);
                Object headerVal = col.getHeaderValue();
                String orig = saved instanceof String s ? s : (headerVal != null ? headerVal.toString() : null);
                if (saved == null && orig != null) table.putClientProperty(key, orig);
                if (orig != null) col.setHeaderValue(translateText(orig));
            }
            if (table.getTableHeader() != null) {
                table.getTableHeader().repaint();
            }
        }

        if (comp instanceof JComponent jc) {
            Border b = jc.getBorder();
            if (b instanceof TitledBorder tb) {
                String key = KEY_ORIG_TEXT + ".border";
                Object saved = jc.getClientProperty(key);
                String orig = saved instanceof String s ? s : tb.getTitle();
                if (saved == null && orig != null) jc.putClientProperty(key, orig);
                if (orig != null) tb.setTitle(translateText(orig));
            }
        }
    }

    private static String memoriserOriginal(JComponent comp, String currentText) {
        Object saved = comp.getClientProperty(KEY_ORIG_TEXT);
        Object lastTranslated = comp.getClientProperty(KEY_LAST_TRANSLATED);
        if (saved instanceof String s) {
            // Si le code métier a changé dynamiquement le texte du composant, mettre à jour l'original
            if (currentText != null && !currentText.isBlank()
                    && !Objects.equals(currentText, s)
                    && !Objects.equals(currentText, lastTranslated)) {
                comp.putClientProperty(KEY_ORIG_TEXT, currentText);
                return currentText;
            }
            return s;
        }
        if (currentText != null && !currentText.isBlank()) {
            comp.putClientProperty(KEY_ORIG_TEXT, currentText);
            return currentText;
        }
        return null;
    }

    /** Traduit récursivement une arborescence JavaFX (Label, Button, etc.) + orientation RTL. */
    public static void translateFxTree(Parent root) {
        if (root == null) return;
        traduireNoeudFx(root);
        applyFxOrientation(root);
    }

    private static void traduireNoeudFx(Node node) {
        if (Boolean.TRUE.equals(node.getProperties().get("dentalsoft.i18n.skip"))) {
            return;
        }
        if (node instanceof Labeled labeled) {
            Object saved = labeled.getProperties().get(KEY_ORIG_TEXT);
            Object lastTranslated = labeled.getProperties().get(KEY_LAST_TRANSLATED);
            String current = labeled.getText();
            String orig;
            if (saved instanceof String s) {
                if (current != null && !current.isBlank()
                        && !Objects.equals(current, s)
                        && !Objects.equals(current, lastTranslated)) {
                    orig = current;
                    labeled.getProperties().put(KEY_ORIG_TEXT, orig);
                } else {
                    orig = s;
                }
            } else {
                orig = current;
                if (orig != null && !orig.isBlank()) {
                    labeled.getProperties().put(KEY_ORIG_TEXT, orig);
                }
            }
            if (orig != null && !orig.isBlank()) {
                String traduit = translateText(orig);
                labeled.getProperties().put(KEY_LAST_TRANSLATED, traduit);
                labeled.setText(traduit);
            }
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                traduireNoeudFx(child);
            }
        }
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

    private static Map<String, String> chargerDictionnaire(String resourcePath) {
        Map<String, String> map = new HashMap<>();
        try (InputStream in = I18nManager.class.getResourceAsStream(resourcePath)) {
            if (in != null) {
                try (var reader = new java.io.BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        String trimmed = line.trim();
                        if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                            continue;
                        }
                        int eq = trimmed.indexOf('=');
                        if (eq > 0) {
                            String key = trimmed.substring(0, eq).trim();
                            String val = trimmed.substring(eq + 1).trim();
                            if (!key.isEmpty()) {
                                map.put(key, val);
                            }
                        }
                    }
                }
            }
        } catch (IOException ignored) {
        }
        return map;
    }
}
