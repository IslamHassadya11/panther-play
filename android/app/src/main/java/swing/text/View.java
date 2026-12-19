package swing.text;

import awt.Graphics;
import awt.Shape;

/** Stands in for javax.swing.text.View on Android. */
public abstract class View implements swing.SwingConstants {
    public static final int BadBreakWeight = 0;
    public static final int GoodBreakWeight = 1000;
    public static final int ExcellentBreakWeight = 2000;
    public static final int ForcedBreakWeight = 3000;
    public static final int X_AXIS = HORIZONTAL;
    public static final int Y_AXIS = VERTICAL;

    public abstract float getPreferredSpan(int axis);

    public float getMinimumSpan(int axis) {
        return getPreferredSpan(axis);
    }

    public float getMaximumSpan(int axis) {
        return getPreferredSpan(axis);
    }

    public float getAlignment(int axis) {
        return 0.5f;
    }

    public abstract void paint(Graphics g, Shape allocation);

    public void setSize(float width, float height) {
    }

    public int getViewCount() {
        return 0;
    }

    public View getView(int n) {
        return null;
    }

    public void removedFrom(swing.JComponent c) {
    }
}
