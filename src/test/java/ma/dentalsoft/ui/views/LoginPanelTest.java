package ma.dentalsoft.ui.views;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.awt.Component;
import java.awt.Container;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

class LoginPanelTest {

    @Test
    void presenteLaConnexionEtPermetDeAfficherLeMotDePasse() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LoginPanel panel = new LoginPanel(null, () -> { });

            assertNotNull(trouverLabel(panel, "DentalSoft"));
            assertNotNull(trouverLabel(panel, "Cabinet Management Suite"));
            assertNotNull(trouverLabel(panel, "Connexion à DentalSoft"));
            assertNotNull(trouverBouton(panel, "Quitter"));

            JPasswordField motDePasse = trouver(panel, JPasswordField.class);
            assertNotNull(motDePasse);
            assertNotEquals((char) 0, motDePasse.getEchoChar());
            trouverBoutonAide(panel, "Afficher le mot de passe").doClick();
            assertEquals((char) 0, motDePasse.getEchoChar());
            trouverBoutonAide(panel, "Masquer le mot de passe").doClick();
            assertNotEquals((char) 0, motDePasse.getEchoChar());
        });
    }

    @Test
    void afficheUneErreurDeSaisieQuandLesChampsSontVides() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            LoginPanel panel = new LoginPanel(null, () -> { });
            trouverBoutonCommencantPar(panel, "Se connecter").doClick();
            assertNotNull(trouverLabelContenant(panel,
                    "Veuillez saisir votre identifiant et votre mot de passe."));
        });
    }

    private static JLabel trouverLabel(Container parent, String texte) {
        for (Component composant : parent.getComponents()) {
            if (composant instanceof JLabel label && texte.equals(label.getText())) {
                return label;
            }
            if (composant instanceof Container enfant) {
                JLabel trouve = trouverLabel(enfant, texte);
                if (trouve != null) {
                    return trouve;
                }
            }
        }
        return null;
    }

    private static JLabel trouverLabelContenant(Container parent, String texte) {
        for (Component composant : parent.getComponents()) {
            if (composant instanceof JLabel label && label.getText() != null
                    && label.getText().contains(texte)) {
                return label;
            }
            if (composant instanceof Container enfant) {
                JLabel trouve = trouverLabelContenant(enfant, texte);
                if (trouve != null) {
                    return trouve;
                }
            }
        }
        return null;
    }

    private static JButton trouverBouton(Container parent, String texte) {
        for (Component composant : parent.getComponents()) {
            if (composant instanceof JButton bouton && texte.equals(bouton.getText())) {
                return bouton;
            }
            if (composant instanceof Container enfant) {
                JButton trouve = trouverBouton(enfant, texte);
                if (trouve != null) return trouve;
            }
        }
        return null;
    }

    private static JButton trouverBoutonCommencantPar(Container parent, String texte) {
        for (Component composant : parent.getComponents()) {
            if (composant instanceof JButton bouton && bouton.getText() != null
                    && bouton.getText().startsWith(texte)) {
                return bouton;
            }
            if (composant instanceof Container enfant) {
                JButton trouve = trouverBoutonCommencantPar(enfant, texte);
                if (trouve != null) {
                    return trouve;
                }
            }
        }
        return null;
    }

    private static JButton trouverBoutonAide(Container parent, String aide) {
        for (Component composant : parent.getComponents()) {
            if (composant instanceof JButton bouton && aide.equals(bouton.getToolTipText())) {
                return bouton;
            }
            if (composant instanceof Container enfant) {
                JButton trouve = trouverBoutonAide(enfant, aide);
                if (trouve != null) {
                    return trouve;
                }
            }
        }
        return null;
    }

    private static <T> T trouver(Container parent, Class<T> type) {
        for (Component composant : parent.getComponents()) {
            if (type.isInstance(composant)) {
                return type.cast(composant);
            }
            if (composant instanceof Container enfant) {
                T trouve = trouver(enfant, type);
                if (trouve != null) {
                    return trouve;
                }
            }
        }
        return null;
    }
}
