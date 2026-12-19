package swing;

import awt.Component;
import awt.Dimension;
import awt.Graphics;
import awt.LayoutManager;

/** Stands in for javax.swing.Box on Android. */
public class Box extends JComponent {
    public Box(int axis) {
        super();
        super.setLayout(new BoxLayout(this, axis));
    }

    public static Box createHorizontalBox() {
        return new Box(BoxLayout.X_AXIS);
    }

    public static Box createVerticalBox() {
        return new Box(BoxLayout.Y_AXIS);
    }

    public static Component createRigidArea(Dimension d) {
        return new Filler(d, d, d);
    }

    public static Component createHorizontalStrut(int width) {
        return new Filler(new Dimension(width, 0), new Dimension(width, 0), new Dimension(width, Short.MAX_VALUE));
    }

    public static Component createVerticalStrut(int height) {
        return new Filler(new Dimension(0, height), new Dimension(0, height), new Dimension(Short.MAX_VALUE, height));
    }

    public static Component createGlue() {
        return new Filler(new Dimension(0, 0), new Dimension(0, 0), new Dimension(Short.MAX_VALUE, Short.MAX_VALUE));
    }

    public static Component createHorizontalGlue() {
        return new Filler(new Dimension(0, 0), new Dimension(0, 0), new Dimension(Short.MAX_VALUE, 0));
    }

    public static Component createVerticalGlue() {
        return new Filler(new Dimension(0, 0), new Dimension(0, 0), new Dimension(0, Short.MAX_VALUE));
    }

    @Override
    public void setLayout(LayoutManager l) {
        if (!(l instanceof BoxLayout)) {
            throw new awt.AWTError("Illegal request");
        }
        super.setLayout(l);
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (isOpaque()) {
            super.paintComponent(g);
        }
    }

    /** Stands in for javax.swing.Box.Filler on Android. */
    public static class Filler extends JComponent {
        public Filler(Dimension min, Dimension pref, Dimension max) {
            setMinimumSize(min);
            setPreferredSize(pref);
            setMaximumSize(max);
        }

        public void changeShape(Dimension min, Dimension pref, Dimension max) {
            setMinimumSize(min);
            setPreferredSize(pref);
            setMaximumSize(max);
            revalidate();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (isOpaque()) {
                super.paintComponent(g);
            }
        }
    }
}
