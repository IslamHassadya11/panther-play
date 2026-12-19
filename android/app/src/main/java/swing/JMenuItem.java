package swing;

import awt.Color;
import awt.Graphics;

/** Stands in for javax.swing.JMenuItem on Android: a row of a pop-up menu. */
public class JMenuItem extends AbstractButton implements MenuElement {
    private KeyStroke accelerator;

    public JMenuItem() {
        this(null, (Icon) null);
    }

    public JMenuItem(Icon icon) {
        this(null, icon);
    }

    public JMenuItem(String text) {
        this(text, (Icon) null);
    }

    public JMenuItem(Action a) {
        this();
        setAction(a);
    }

    public JMenuItem(String text, Icon icon) {
        setModel(new DefaultButtonModel());
        init(text, icon);
        setFocusPainted(false);
        setBorderPainted(false);
        setHorizontalAlignment(LEADING);
        setHorizontalTextPosition(TRAILING);
        setRolloverEnabled(true);
        setFocusable(false);
        // Letting go on a row picks it and closes its menu.
        addActionListener(e -> {
            JPopupMenu menu = (JPopupMenu) SwingUtilities.getAncestorOfClass(JPopupMenu.class, this);
            if (menu != null && menu.isVisible()) {
                menu.setVisible(false);
            }
        });
    }

    public JMenuItem(String text, int mnemonic) {
        this(text, (Icon) null);
        setMnemonic(mnemonic);
    }

    @Override
    String prefix() {
        return "MenuItem";
    }

    @Override
    swing.border.Border defaultBorder() {
        return new swing.plaf.BorderUIResource.EmptyBorderUIResource(2, 2, 2, 2);
    }

    @Override
    public String getUIClassID() {
        return "MenuItemUI";
    }

    public void setAccelerator(KeyStroke keyStroke) {
        accelerator = keyStroke;
    }

    public KeyStroke getAccelerator() {
        return accelerator;
    }

    public void setArmed(boolean b) {
        getModel().setArmed(b);
    }

    public boolean isArmed() {
        return getModel().isArmed();
    }

    @Override
    public void menuSelectionChanged(boolean isIncluded) {
        setArmed(isIncluded);
    }

    @Override
    public MenuElement[] getSubElements() {
        return new MenuElement[0];
    }

    @Override
    public awt.Component getComponent() {
        return this;
    }

    @Override
    public awt.Dimension getPreferredSize() {
        awt.Dimension d = super.getPreferredSize();
        if (!isPreferredSizeSet()) {
            // Room for the check mark of Java's menus before the text and some after it.
            d.width += 18;
            d.height = Math.max(d.height, 21);
        }
        return d;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (ui != null) {
            super.paintComponent(g);
            return;
        }
        ButtonModel m = getModel();
        boolean on = m.isArmed() || m.isRollover() && m.isPressed();
        if (isOpaque() || on) {
            Color bg = on ? UIManager.getColor("MenuItem.selectionBackground") : getBackground();
            if (bg != null) {
                g.setColor(bg);
                g.fillRect(0, 0, getWidth(), getHeight());
            }
        }
        awt.Insets in = getInsets();
        Graphics shifted = g.create();
        shifted.translate(getComponentOrientation().isLeftToRight() ? 14 : -14, 0);
        paintLabel(shifted);
        shifted.dispose();
    }
}
