package ma.dentalsoft.ui.components.buttons;

import com.formdev.flatlaf.FlatClientProperties;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.JButton;
import java.awt.Cursor;
import java.awt.Insets;

public final class ButtonFactory {
    private ButtonFactory() {
    }

    public static JButton create(String text, ButtonStyle style) {
        JButton button = new JButton(text);
        button.setFont(UiTypography.bold(UiTypography.LABEL_SIZE));
        button.setMargin(new Insets(8, 14, 8, 14));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.putClientProperty(FlatClientProperties.MINIMUM_HEIGHT, 36);
        style.applyTo(button);
        return button;
    }
}
