package swing.plaf.basic;

import awt.Color;
import awt.Dimension;
import awt.Graphics;
import swing.JButton;
import swing.SwingConstants;
import swing.UIManager;

/** Stands in for javax.swing.plaf.basic.BasicArrowButton on Android. */
public class BasicArrowButton extends JButton implements SwingConstants {
    protected int direction;

    public BasicArrowButton(int direction) {
        this.direction = direction;
        setRequestFocusEnabled(false);
        setFocusable(false);
        setBorder(null);
        setBackground(UIManager.getColor("control"));
    }

    public int getDirection() {
        return direction;
    }

    public void setDirection(int direction) {
        this.direction = direction;
    }

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        g.setColor(getBackground());
        g.fillRect(0, 0, w, h);
        int size = Math.max(Math.min((h - 4) / 3, (w - 4) / 3), 2);
        paintTriangle(g, (w - size) / 2, (h - size) / 2, size, direction, isEnabled());
    }

    public void paintTriangle(Graphics g, int x, int y, int size, int direction, boolean isEnabled) {
        int mid = (size / 2) - 1;
        g.translate(x, y);
        g.setColor(isEnabled ? new Color(0x333333) : new Color(0x8E8F91));
        int j = 0;
        switch (direction) {
            case NORTH -> {
                for (int i = 0; i < size; i++) {
                    g.drawLine(mid - i, i, mid + i, i);
                }
            }
            case SOUTH -> {
                j = 0;
                for (int i = size - 1; i >= 0; i--) {
                    g.drawLine(mid - i, j, mid + i, j);
                    j++;
                }
            }
            case WEST -> {
                for (int i = 0; i < size; i++) {
                    g.drawLine(i, mid - i, i, mid + i);
                }
            }
            default -> {
                j = 0;
                for (int i = size - 1; i >= 0; i--) {
                    g.drawLine(j, mid - i, j, mid + i);
                    j++;
                }
            }
        }
        g.translate(-x, -y);
    }

    @Override
    public Dimension getPreferredSize() {
        return isPreferredSizeSet() ? super.getPreferredSize() : new Dimension(16, 16);
    }

    @Override
    public Dimension getMinimumSize() {
        return isMinimumSizeSet() ? super.getMinimumSize() : new Dimension(5, 5);
    }

    @Override
    public Dimension getMaximumSize() {
        return isMaximumSizeSet() ? super.getMaximumSize() : new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    @Override
    public boolean isFocusTraversable() {
        return false;
    }
}
