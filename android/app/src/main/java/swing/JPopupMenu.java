package swing;

import awt.Component;
import awt.Dimension;
import awt.Point;
import awt.Window;
import swing.event.PopupMenuEvent;
import swing.event.PopupMenuListener;

import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.JPopupMenu on Android: a menu in a pop-up window over the screen. */
public class JPopupMenu extends JComponent implements MenuElement {
    private Component invoker;
    private PopupWindow window;
    private boolean lightWeightPopupEnabled = true;
    private String label;
    private final CopyOnWriteArrayList<PopupMenuListener> popupListeners = new CopyOnWriteArrayList<>();
    private int desiredLocationX;
    private int desiredLocationY;
    private Dimension popupSize;

    /** The window a pop-up menu is shown in. */
    final class PopupWindow extends Window {
        PopupWindow(Window owner) {
            super(owner);
            setType(Type.POPUP);
            setFocusableWindowState(false);
            setBackground(new awt.Color(0, 0, 0, 0));
        }

        @Override
        protected void cancelPopup() {
            firePopupMenuCanceled();
            JPopupMenu.this.setVisible(false);
        }

        @Override
        protected boolean keepsPopupOpenAt(int screenX, int screenY) {
            return keepsOpenAt(screenX, screenY);
        }
    }

    public JPopupMenu() {
        this(null);
    }

    public JPopupMenu(String label) {
        this.label = label;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setFocusTraversalKeysEnabled(false);
        updateUI();
    }

    @Override
    public void updateUI() {
        LookAndFeel.installColorsAndFont(this, "PopupMenu.background", "PopupMenu.foreground", "PopupMenu.font");
        if (getBorder() == null || getBorder() instanceof swing.plaf.UIResource) {
            setBorder(new swing.plaf.BorderUIResource(new swing.border.CompoundBorder(
                    new swing.border.LineBorder(new awt.Color(0x7A8A99), 1), new swing.border.EmptyBorder(1, 1, 1, 1))));
        }
        LookAndFeel.installProperty(this, "opaque", Boolean.TRUE);
    }

    @Override
    public String getUIClassID() {
        return "PopupMenuUI";
    }

    /** Whether a touch on the screen at this point keeps the menu open (overridden by drop-down lists). */
    protected boolean keepsOpenAt(int screenX, int screenY) {
        return false;
    }

    public JMenuItem add(JMenuItem menuItem) {
        super.add(menuItem);
        return menuItem;
    }

    public JMenuItem add(String s) {
        return add(new JMenuItem(s));
    }

    public JMenuItem add(Action a) {
        JMenuItem mi = new JMenuItem(a);
        add(mi);
        return mi;
    }

    public void addSeparator() {
        add(new JSeparator());
    }

    public void insert(Component component, int index) {
        add(component, index);
    }

    public int getComponentIndex(Component c) {
        Component[] cs = getComponents();
        for (int i = 0; i < cs.length; i++) {
            if (cs[i] == c) {
                return i;
            }
        }
        return -1;
    }

    public void addPopupMenuListener(PopupMenuListener l) {
        if (l != null) {
            popupListeners.add(l);
        }
    }

    public void removePopupMenuListener(PopupMenuListener l) {
        popupListeners.remove(l);
    }

    public PopupMenuListener[] getPopupMenuListeners() {
        return popupListeners.toArray(new PopupMenuListener[0]);
    }

    protected void firePopupMenuWillBecomeVisible() {
        PopupMenuEvent e = new PopupMenuEvent(this);
        for (PopupMenuListener l : popupListeners) {
            l.popupMenuWillBecomeVisible(e);
        }
    }

    protected void firePopupMenuWillBecomeInvisible() {
        PopupMenuEvent e = new PopupMenuEvent(this);
        for (PopupMenuListener l : popupListeners) {
            l.popupMenuWillBecomeInvisible(e);
        }
    }

    protected void firePopupMenuCanceled() {
        PopupMenuEvent e = new PopupMenuEvent(this);
        for (PopupMenuListener l : popupListeners) {
            l.popupMenuCanceled(e);
        }
    }

    public Component getInvoker() {
        return invoker;
    }

    public void setInvoker(Component invoker) {
        this.invoker = invoker;
    }

    public void setLightWeightPopupEnabled(boolean aFlag) {
        lightWeightPopupEnabled = aFlag;
    }

    public boolean isLightWeightPopupEnabled() {
        return lightWeightPopupEnabled;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public void setPopupSize(Dimension d) {
        popupSize = d;
        if (window != null) {
            window.setSize(d);
        }
    }

    public void setPopupSize(int width, int height) {
        setPopupSize(new Dimension(width, height));
    }

    public void pack() {
        if (window != null) {
            Dimension d = popupSize != null ? popupSize : getPreferredSize();
            window.setSize(d);
            window.validate();
        }
    }

    @Override
    public boolean isVisible() {
        return window != null && window.isVisible();
    }

    public void show(Component invoker, int x, int y) {
        setInvoker(invoker);
        Point p = invoker == null ? new Point(x, y) : invoker.getLocationOnScreen();
        if (invoker != null) {
            p.translate(x, y);
        }
        setLocation(p.x, p.y);
        setVisible(true);
    }

    @Override
    public void setLocation(int x, int y) {
        desiredLocationX = x;
        desiredLocationY = y;
        if (window != null) {
            window.setLocation(fit(x, y, window.getWidth(), window.getHeight()));
        }
    }

    private Point fit(int x, int y, int w, int h) {
        Dimension screen = awt.Display.screenSize();
        if (x + w > screen.width) {
            x = screen.width - w;
        }
        if (y + h > screen.height) {
            y = screen.height - h;
        }
        return new Point(Math.max(0, x), Math.max(0, y));
    }

    @Override
    public void setVisible(boolean b) {
        if (b == isVisible()) {
            return;
        }
        if (b) {
            firePopupMenuWillBecomeVisible();
            Window owner = invoker == null ? null : SwingUtilities.getWindowAncestor(invoker);
            window = new PopupWindow(owner);
            window.add(this, awt.BorderLayout.CENTER);
            Dimension d = popupSize != null ? popupSize : getPreferredSize();
            window.setBounds(new awt.Rectangle(fit(desiredLocationX, desiredLocationY, d.width, d.height), d));
            window.setVisible(true);
            firePropertyChange("visible", Boolean.FALSE, Boolean.TRUE);
        } else {
            firePopupMenuWillBecomeInvisible();
            PopupWindow w = window;
            window = null;
            if (w != null) {
                w.dispose();
                w.remove(this);
            }
            firePropertyChange("visible", Boolean.TRUE, Boolean.FALSE);
        }
    }

    @Override
    public boolean isShowing() {
        return isVisible();
    }

    @Override
    public void menuSelectionChanged(boolean isIncluded) {
        if (!isIncluded) {
            setVisible(false);
        }
    }

    @Override
    public MenuElement[] getSubElements() {
        java.util.List<MenuElement> list = new java.util.ArrayList<>();
        for (Component c : getComponents()) {
            if (c instanceof MenuElement m) {
                list.add(m);
            }
        }
        return list.toArray(new MenuElement[0]);
    }

    @Override
    public Component getComponent() {
        return this;
    }

    public boolean isPopupTrigger(awt.event.MouseEvent e) {
        return e.isPopupTrigger();
    }
}
