package ma.dentalsoft.ui.components.forms;

import com.formdev.flatlaf.FlatClientProperties;
import ma.dentalsoft.ui.theme.UiColors;
import ma.dentalsoft.ui.theme.UiTypography;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;

public class FormFieldPanel extends JPanel {
    private final JComponent input;
    private final JLabel errorLabel;

    public FormFieldPanel(String labelText, JComponent input, boolean required) {
        super(new BorderLayout(0, 6));
        this.input = input;
        setOpaque(false);

        JLabel label = new JLabel(labelText + (required ? " *" : ""));
        label.setFont(UiTypography.label());
        label.setForeground(UiColors.SECONDARY);

        errorLabel = new JLabel();
        errorLabel.setFont(UiTypography.caption());
        errorLabel.setForeground(UiColors.DANGER);
        errorLabel.setVisible(false);

        input.setFont(UiTypography.body());
        input.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiColors.BORDER),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));

        add(label, BorderLayout.NORTH);
        add(input, BorderLayout.CENTER);
        add(errorLabel, BorderLayout.SOUTH);
    }

    public JComponent getInput() {
        return input;
    }

    public void setError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(message != null && !message.isBlank());
        input.putClientProperty(
                FlatClientProperties.OUTLINE,
                message == null || message.isBlank() ? null : FlatClientProperties.OUTLINE_ERROR
        );
        revalidate();
        repaint();
    }
}
