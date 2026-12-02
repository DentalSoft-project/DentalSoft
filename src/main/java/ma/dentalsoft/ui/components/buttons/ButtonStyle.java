package ma.dentalsoft.ui.components.buttons;

import javax.swing.JButton;

@FunctionalInterface
public interface ButtonStyle {
    void applyTo(JButton button);
}
