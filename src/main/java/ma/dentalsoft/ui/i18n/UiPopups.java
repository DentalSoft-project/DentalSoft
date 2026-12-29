package ma.dentalsoft.ui.i18n;

import javax.swing.JOptionPane;
import javax.swing.UIManager;
import java.awt.Component;

/**
 * Helper centralisé pour les boîtes de dialogue (popups) traduites automatiquement
 * via le bundle i18n (FR / EN / AR) selon la langue active dans {@link I18nManager}.
 */
public final class UiPopups {

    private UiPopups() {}

    public static void info(Component parent, String message, String titre) {
        appliquerBoutonsLangue();
        JOptionPane.showMessageDialog(
                parent,
                I18nManager.translateText(message),
                I18nManager.translateText(titre),
                JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warning(Component parent, String message, String titre) {
        appliquerBoutonsLangue();
        JOptionPane.showMessageDialog(
                parent,
                I18nManager.translateText(message),
                I18nManager.translateText(titre),
                JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component parent, String message, String titre) {
        appliquerBoutonsLangue();
        JOptionPane.showMessageDialog(
                parent,
                I18nManager.translateText(message),
                I18nManager.translateText(titre),
                JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String message, String titre) {
        appliquerBoutonsLangue();
        int choix = JOptionPane.showConfirmDialog(
                parent,
                I18nManager.translateText(message),
                I18nManager.translateText(titre),
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);
        return choix == JOptionPane.YES_OPTION;
    }

    /** Met à jour les libellés standards des boutons Swing (Oui/Non/Annuler/OK) selon la langue active. */
    public static void appliquerBoutonsLangue() {
        switch (I18nManager.getLangue()) {
            case EN -> {
                UIManager.put("OptionPane.yesButtonText", "Yes");
                UIManager.put("OptionPane.noButtonText", "No");
                UIManager.put("OptionPane.cancelButtonText", "Cancel");
                UIManager.put("OptionPane.okButtonText", "OK");
            }
            case AR -> {
                UIManager.put("OptionPane.yesButtonText", "نعم");
                UIManager.put("OptionPane.noButtonText", "لا");
                UIManager.put("OptionPane.cancelButtonText", "إلغاء");
                UIManager.put("OptionPane.okButtonText", "موافق");
            }
            default -> {
                UIManager.put("OptionPane.yesButtonText", "Oui");
                UIManager.put("OptionPane.noButtonText", "Non");
                UIManager.put("OptionPane.cancelButtonText", "Annuler");
                UIManager.put("OptionPane.okButtonText", "OK");
            }
        }
    }
}
