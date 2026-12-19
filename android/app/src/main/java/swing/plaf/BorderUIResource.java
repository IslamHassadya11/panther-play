package swing.plaf;

import awt.Component;
import awt.Graphics;
import awt.Insets;
import swing.border.Border;

/** Stands in for javax.swing.plaf.BorderUIResource on Android. */
public class BorderUIResource implements Border, UIResource {
    private final Border delegate;

    public BorderUIResource(Border delegate) {
        this.delegate = delegate;
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
        delegate.paintBorder(c, g, x, y, width, height);
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return delegate.getBorderInsets(c);
    }

    @Override
    public boolean isBorderOpaque() {
        return delegate.isBorderOpaque();
    }

    public static class EmptyBorderUIResource extends swing.border.EmptyBorder implements UIResource {
        public EmptyBorderUIResource(int top, int left, int bottom, int right) {
            super(top, left, bottom, right);
        }
    }
}
