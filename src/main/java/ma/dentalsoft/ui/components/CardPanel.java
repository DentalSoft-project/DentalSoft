package ma.dentalsoft.ui.components;

import ma.dentalsoft.ui.theme.UiColors;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.LayoutManager;

public class CardPanel extends JPanel {
    public CardPanel(LayoutManager layout) {
        super(layout);
        setOpaque(true);
        setBackground(UiColors.SURFACE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiColors.BORDER),
                BorderFactory.createEmptyBorder(18, 18, 18, 18)
        ));
    }

    public CardPanel(LayoutManager layout, Color background) {
        this(layout);
        setBackground(background);
    }
}
