package awt;

import awt.event.FocusEvent;
import awt.event.KeyEvent;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for java.awt.KeyboardFocusManager on Android: which control gets the keys, and passing keys to it. */
public class KeyboardFocusManager {
    public static final int FORWARD_TRAVERSAL_KEYS = 0;
    public static final int BACKWARD_TRAVERSAL_KEYS = 1;
    public static final int UP_CYCLE_TRAVERSAL_KEYS = 2;
    public static final int DOWN_CYCLE_TRAVERSAL_KEYS = 3;
    private static final KeyboardFocusManager INSTANCE = new KeyboardFocusManager();
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
    private final CopyOnWriteArrayList<KeyEventDispatcher> dispatchers = new CopyOnWriteArrayList<>();
    private Component focusOwner;
    private Window focusedWindow;

    protected KeyboardFocusManager() {
    }

    public static KeyboardFocusManager getCurrentKeyboardFocusManager() {
        return INSTANCE;
    }

    public Component getFocusOwner() {
        return focusOwner;
    }

    public Component getPermanentFocusOwner() {
        return focusOwner;
    }

    public Window getFocusedWindow() {
        return focusedWindow;
    }

    public Window getActiveWindow() {
        return focusedWindow;
    }

    public void clearGlobalFocusOwner() {
        setFocusOwner(null);
    }

    public void clearFocusOwner() {
        setFocusOwner(null);
    }

    public void addKeyEventDispatcher(KeyEventDispatcher dispatcher) {
        if (dispatcher != null) {
            dispatchers.add(dispatcher);
        }
    }

    public void removeKeyEventDispatcher(KeyEventDispatcher dispatcher) {
        dispatchers.remove(dispatcher);
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public void addPropertyChangeListener(String propertyName, PropertyChangeListener listener) {
        changes.addPropertyChangeListener(propertyName, listener);
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(String propertyName, PropertyChangeListener listener) {
        changes.removePropertyChangeListener(propertyName, listener);
    }

    /** The window shown on top became the focused one. */
    void windowActivated(Window w) {
        Window old = focusedWindow;
        if (old == w) {
            return;
        }
        focusedWindow = w;
        changes.firePropertyChange("focusedWindow", old, w);
        changes.firePropertyChange("activeWindow", old, w);
        Component inside = w == null ? null : w.mostRecentFocusOwner();
        if (inside == null && w != null) {
            inside = firstFocusable(w);
        }
        setFocusOwner(inside);
    }

    void windowGone(Window w) {
        if (focusedWindow == w) {
            Window top = Display.topWindow();
            focusedWindow = null;
            windowActivated(top);
        }
    }

    /** Gives the keys to a control (or to none), with the focus events of both. */
    boolean setFocusOwner(Component c) {
        Component old = focusOwner;
        if (old == c) {
            return true;
        }
        focusOwner = c;
        if (c != null) {
            Window w = windowOf(c);
            if (w != null) {
                w.rememberFocus(c);
            }
        }
        if (old != null) {
            old.dispatchEvent(new FocusEvent(old, FocusEvent.FOCUS_LOST, false, c));
        }
        if (c != null) {
            c.dispatchEvent(new FocusEvent(c, FocusEvent.FOCUS_GAINED, false, old));
        }
        changes.firePropertyChange("focusOwner", old, c);
        changes.firePropertyChange("permanentFocusOwner", old, c);
        Display.focusChanged(c);
        return true;
    }

    static Window windowOf(Component c) {
        while (c != null && !(c instanceof Window)) {
            c = c.getParent();
        }
        return (Window) c;
    }

    /** Where a key goes: the focused control, or else the focused window. */
    Component keyTarget() {
        if (focusOwner != null && focusOwner.isShowing()) {
            return focusOwner;
        }
        return focusedWindow != null ? focusedWindow : Display.topWindow();
    }

    /** Passes a key on as Java does: dispatchers, the focus keys, then the control and its key bindings. */
    void dispatchKey(KeyEvent e) {
        if (e.getSource() == null) {
            return;
        }
        Toolkit.getDefaultToolkit().notifyListeners(e);
        for (KeyEventDispatcher d : dispatchers) {
            if (d.dispatchKeyEvent(e)) {
                return;
            }
        }
        Component target = (Component) e.getSource();
        if (e.getID() == KeyEvent.KEY_PRESSED && e.getKeyCode() == KeyEvent.VK_TAB
                && target.getFocusTraversalKeysEnabled()) {
            if (e.isShiftDown()) {
                focusPreviousComponent(target);
            } else {
                focusNextComponent(target);
            }
            e.consume();
            return;
        }
        target.dispatchEventWithoutToolkit(e);
    }

    private static List<Component> focusables(Container root) {
        List<Component> out = new ArrayList<>();
        collect(root, out);
        return out;
    }

    private static void collect(Container c, List<Component> out) {
        for (Component child : c.getComponents()) {
            if (!child.isVisible()) {
                continue;
            }
            if (child.canTakeFocus()) {
                out.add(child);
            }
            if (child instanceof Container k) {
                collect(k, out);
            }
        }
    }

    static Component firstFocusable(Container root) {
        List<Component> all = focusables(root);
        return all.isEmpty() ? null : all.get(0);
    }

    public void focusNextComponent(Component from) {
        move(from, 1);
    }

    public void focusPreviousComponent(Component from) {
        move(from, -1);
    }

    public void focusNextComponent() {
        move(focusOwner, 1);
    }

    public void focusPreviousComponent() {
        move(focusOwner, -1);
    }

    private void move(Component from, int step) {
        Window w = from == null ? focusedWindow : windowOf(from);
        if (w == null) {
            return;
        }
        List<Component> all = focusables(w);
        if (all.isEmpty()) {
            return;
        }
        int i = all.indexOf(from);
        int next = i < 0 ? 0 : Math.floorMod(i + step, all.size());
        all.get(next).requestFocusInWindow();
    }

    public void upFocusCycle() {
    }

    public void downFocusCycle() {
    }
}
