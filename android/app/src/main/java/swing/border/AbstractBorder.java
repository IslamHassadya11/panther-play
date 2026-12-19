package swing.border;

import awt.Component;
import awt.Graphics;
import awt.Insets;
import awt.Rectangle;

/** Stands in for javax.swing.border.AbstractBorder on Android. */
public abstract class AbstractBorder implements Border, java.io.Serializable {
    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return getBorderInsets(c, new Insets(0, 0, 0, 0));
    }

    public Insets getBorderInsets(Component c, Insets insets) {
        insets.left = insets.top = insets.right = insets.bottom = 0;
        return insets;
    }

    @Override
    public boolean isBorderOpaque() {
        return false;
    }

    public Rectangle getInteriorRectangle(Component c, int x, int y, int width, int height) {
        return getInteriorRectangle(c, this, x, y, width, height);
    }

    public static Rectangle getInteriorRectangle(Component c, Border b, int x, int y, int width, int height) {
        Insets insets = b != null ? b.getBorderInsets(c) : new Insets(0, 0, 0, 0);
        return new Rectangle(x + insets.left, y + insets.top, width - insets.right - insets.left,
                height - insets.top - insets.bottom);
    }

    public int getBaseline(Component c, int width, int height) {
        return -1;
    }
}
