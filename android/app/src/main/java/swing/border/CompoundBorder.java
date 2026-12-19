package swing.border;

import awt.Component;
import awt.Graphics;
import awt.Insets;

/** Stands in for javax.swing.border.CompoundBorder on Android. */
public class CompoundBorder extends AbstractBorder {
    protected Border outsideBorder;
    protected Border insideBorder;

    public CompoundBorder() {
        this(null, null);
    }

    public CompoundBorder(Border outsideBorder, Border insideBorder) {
        this.outsideBorder = outsideBorder;
        this.insideBorder = insideBorder;
    }

    @Override
    public boolean isBorderOpaque() {
        return (outsideBorder == null || outsideBorder.isBorderOpaque())
                && (insideBorder == null || insideBorder.isBorderOpaque());
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
        int px = x, py = y, pw = width, ph = height;
        if (outsideBorder != null) {
            outsideBorder.paintBorder(c, g, px, py, pw, ph);
            Insets nextInsets = outsideBorder.getBorderInsets(c);
            px += nextInsets.left;
            py += nextInsets.top;
            pw = pw - nextInsets.right - nextInsets.left;
            ph = ph - nextInsets.bottom - nextInsets.top;
        }
        if (insideBorder != null) {
            insideBorder.paintBorder(c, g, px, py, pw, ph);
        }
    }

    @Override
    public Insets getBorderInsets(Component c, Insets insets) {
        insets.top = insets.left = insets.right = insets.bottom = 0;
        if (outsideBorder != null) {
            Insets nextInsets = outsideBorder.getBorderInsets(c);
            insets.top += nextInsets.top;
            insets.left += nextInsets.left;
            insets.right += nextInsets.right;
            insets.bottom += nextInsets.bottom;
        }
        if (insideBorder != null) {
            Insets nextInsets = insideBorder.getBorderInsets(c);
            insets.top += nextInsets.top;
            insets.left += nextInsets.left;
            insets.right += nextInsets.right;
            insets.bottom += nextInsets.bottom;
        }
        return insets;
    }

    public Border getOutsideBorder() {
        return outsideBorder;
    }

    public Border getInsideBorder() {
        return insideBorder;
    }
}
