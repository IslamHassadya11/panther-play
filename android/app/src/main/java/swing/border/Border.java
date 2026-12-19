package swing.border;

import awt.Component;
import awt.Graphics;
import awt.Insets;

/** Stands in for javax.swing.border.Border on Android. */
public interface Border {
    void paintBorder(Component c, Graphics g, int x, int y, int width, int height);

    Insets getBorderInsets(Component c);

    boolean isBorderOpaque();
}
