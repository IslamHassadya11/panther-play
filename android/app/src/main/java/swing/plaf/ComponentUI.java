package swing.plaf;

import awt.Dimension;
import awt.Graphics;
import swing.JComponent;

/** Stands in for javax.swing.plaf.ComponentUI on Android. */
public abstract class ComponentUI {
    public ComponentUI() {
    }

    public void installUI(JComponent c) {
    }

    public void uninstallUI(JComponent c) {
    }

    public void paint(Graphics g, JComponent c) {
    }

    public void update(Graphics g, JComponent c) {
        if (c.isOpaque()) {
            g.setColor(c.getBackground());
            g.fillRect(0, 0, c.getWidth(), c.getHeight());
        }
        paint(g, c);
    }

    public Dimension getPreferredSize(JComponent c) {
        return null;
    }

    public Dimension getMinimumSize(JComponent c) {
        return getPreferredSize(c);
    }

    public Dimension getMaximumSize(JComponent c) {
        return getPreferredSize(c);
    }

    public boolean contains(JComponent c, int x, int y) {
        return x >= 0 && x < c.getWidth() && y >= 0 && y < c.getHeight();
    }

    public static ComponentUI createUI(JComponent c) {
        throw new Error("ComponentUI.createUI not implemented.");
    }

    public int getBaseline(JComponent c, int width, int height) {
        return -1;
    }

    public int getAccessibleChildrenCount(JComponent c) {
        return 0;
    }
}
