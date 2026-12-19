package swing;

import awt.Color;
import awt.Dimension;
import awt.Graphics;

/** Stands in for javax.swing.JSeparator on Android. */
public class JSeparator extends JComponent implements SwingConstants {
    private int orientation;

    public JSeparator() {
        this(HORIZONTAL);
    }

    public JSeparator(int orientation) {
        this.orientation = orientation;
        setFocusable(false);
        setForeground(new swing.plaf.ColorUIResource(0x7A8A99));
        setBackground(new swing.plaf.ColorUIResource(0xFFFFFF));
    }

    public int getOrientation() {
        return orientation;
    }

    public void setOrientation(int orientation) {
        this.orientation = orientation;
        revalidate();
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        return orientation == VERTICAL ? new Dimension(2, 0) : new Dimension(0, 2);
    }

    @Override
    public Dimension getMaximumSize() {
        if (isMaximumSizeSet()) {
            return super.getMaximumSize();
        }
        return orientation == VERTICAL ? new Dimension(2, Short.MAX_VALUE) : new Dimension(Short.MAX_VALUE, 2);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Color fg = getForeground();
        Color bg = getBackground();
        if (orientation == VERTICAL) {
            g.setColor(fg);
            g.drawLine(0, 0, 0, getHeight());
            g.setColor(bg);
            g.drawLine(1, 0, 1, getHeight());
        } else {
            g.setColor(fg);
            g.drawLine(0, 0, getWidth(), 0);
            g.setColor(bg);
            g.drawLine(0, 1, getWidth(), 1);
        }
    }
}
