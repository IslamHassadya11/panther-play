package swing.border;

import awt.Component;
import awt.Insets;

/** Stands in for javax.swing.border.EmptyBorder on Android. */
public class EmptyBorder extends AbstractBorder {
    protected int left;
    protected int right;
    protected int top;
    protected int bottom;

    public EmptyBorder(int top, int left, int bottom, int right) {
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.left = left;
    }

    public EmptyBorder(Insets borderInsets) {
        this(borderInsets.top, borderInsets.left, borderInsets.bottom, borderInsets.right);
    }

    @Override
    public Insets getBorderInsets(Component c, Insets insets) {
        insets.left = left;
        insets.top = top;
        insets.right = right;
        insets.bottom = bottom;
        return insets;
    }

    public Insets getBorderInsets() {
        return new Insets(top, left, bottom, right);
    }
}
