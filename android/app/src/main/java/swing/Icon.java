package swing;

import awt.Component;
import awt.Graphics;

/** Stands in for javax.swing.Icon on Android. */
public interface Icon {
    void paintIcon(Component c, Graphics g, int x, int y);

    int getIconWidth();

    int getIconHeight();
}
