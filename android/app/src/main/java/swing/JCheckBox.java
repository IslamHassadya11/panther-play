package swing;

import awt.Color;
import awt.Graphics;

/** Stands in for javax.swing.JCheckBox on Android. */
public class JCheckBox extends JToggleButton {
    public JCheckBox() {
        this(null, null, false);
    }

    public JCheckBox(String text) {
        this(text, null, false);
    }

    public JCheckBox(String text, boolean selected) {
        this(text, null, selected);
    }

    public JCheckBox(String text, Icon icon, boolean selected) {
        super(text, icon, selected);
        setBorderPainted(false);
        setHorizontalAlignment(LEADING);
        if (icon == null) {
            setIcon(new Box13(false));
            setSelectedIcon(new Box13(true));
        }
    }

    @Override
    String prefix() {
        return "CheckBox";
    }

    private static final class Box13 implements Icon {
        private final boolean ticked;

        Box13(boolean ticked) {
            this.ticked = ticked;
        }

        @Override
        public void paintIcon(awt.Component c, Graphics g, int x, int y) {
            g.setColor(Color.WHITE);
            g.fillRect(x, y, 12, 12);
            g.setColor(new Color(0x7A8A99));
            g.drawRect(x, y, 12, 12);
            if (ticked) {
                g.setColor(new Color(0x333333));
                g.drawLine(x + 3, y + 6, x + 5, y + 9);
                g.drawLine(x + 5, y + 9, x + 10, y + 3);
            }
        }

        @Override
        public int getIconWidth() {
            return 13;
        }

        @Override
        public int getIconHeight() {
            return 13;
        }
    }
}
