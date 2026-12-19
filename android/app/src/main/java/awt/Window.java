package awt;

import awt.event.WindowEvent;
import awt.event.WindowFocusListener;
import awt.event.WindowListener;
import awt.event.WindowStateListener;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for java.awt.Window on Android: a window of the game drawn on the phone's screen. */
public class Window extends Container {
    public enum Type { NORMAL, UTILITY, POPUP }

    private static final List<WeakReference<Window>> ALL = new ArrayList<>();
    private Window owner;
    private final List<WeakReference<Window>> owned = new ArrayList<>();
    private final CopyOnWriteArrayList<WindowListener> windowListeners = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<WindowFocusListener> focusListenersOfWindow = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<WindowStateListener> stateListeners = new CopyOnWriteArrayList<>();
    private boolean opened;
    private Component lastFocus;
    private Type type = Type.NORMAL;
    private boolean alwaysOnTop;
    private boolean focusableWindowState = true;
    private boolean autoRequestFocus = true;
    private List<Image> icons = new ArrayList<>();
    private float opacity = 1f;

    public Window(Frame owner) {
        this((Window) owner);
    }

    public Window(Window owner) {
        this.owner = owner;
        visible = false;
        if (owner != null) {
            owner.owned.add(new WeakReference<>(this));
        }
        synchronized (ALL) {
            ALL.add(new WeakReference<>(this));
        }
        setLayout(new BorderLayout());
    }

    public Window(Window owner, GraphicsConfiguration gc) {
        this(owner);
    }

    Window() {
        this((Window) null);
    }

    public static Window[] getWindows() {
        List<Window> out = new ArrayList<>();
        synchronized (ALL) {
            for (WeakReference<Window> r : ALL) {
                Window w = r.get();
                if (w != null) {
                    out.add(w);
                }
            }
        }
        return out.toArray(new Window[0]);
    }

    public static Window[] getOwnerlessWindows() {
        List<Window> out = new ArrayList<>();
        for (Window w : getWindows()) {
            if (w.owner == null) {
                out.add(w);
            }
        }
        return out.toArray(new Window[0]);
    }

    public Window getOwner() {
        return owner;
    }

    public Window[] getOwnedWindows() {
        List<Window> out = new ArrayList<>();
        for (WeakReference<Window> r : owned) {
            Window w = r.get();
            if (w != null) {
                out.add(w);
            }
        }
        return out.toArray(new Window[0]);
    }

    /** A pop-up window closes when the screen is touched outside it. */
    boolean isPopup() {
        return type == Type.POPUP;
    }

    /** Whether a touch at this point of the screen leaves this pop-up open (its own drop-down, which closes it). */
    protected boolean keepsPopupOpenAt(int screenX, int screenY) {
        return false;
    }

    /** Closes a pop-up window because the screen was touched outside it. */
    protected void cancelPopup() {
        setVisible(false);
    }

    @Override
    public boolean isShowing() {
        return visible && Display.isShown(this);
    }

    @Override
    public void setVisible(boolean b) {
        if (b) {
            if (!displayable) {
                addNotify();
            }
            if (!valid) {
                validate();
            }
            boolean wasVisible = visible;
            visible = true;
            Display.show(this);
            if (!opened) {
                opened = true;
                dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_OPENED));
            }
            if (!wasVisible) {
                dispatchEvent(new awt.event.ComponentEvent(this, awt.event.ComponentEvent.COMPONENT_SHOWN));
            }
            checkShowing(this);
            if (focusableWindowState && autoRequestFocus && !isPopup()) {
                KeyboardFocusManager.getCurrentKeyboardFocusManager().windowActivated(this);
                dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_ACTIVATED));
            }
        } else {
            if (!visible) {
                return;
            }
            visible = false;
            Display.hide(this);
            dispatchEvent(new awt.event.ComponentEvent(this, awt.event.ComponentEvent.COMPONENT_HIDDEN));
            checkShowing(this);
            dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_DEACTIVATED));
            KeyboardFocusManager.getCurrentKeyboardFocusManager().windowGone(this);
        }
        Display.repaint();
    }

    public void dispose() {
        for (Window w : getOwnedWindows()) {
            w.dispose();
        }
        boolean wasDisplayable = displayable;
        setVisible(false);
        if (displayable) {
            removeNotify();
        }
        if (wasDisplayable) {
            dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSED));
        }
        opened = false;
    }

    public void pack() {
        if (!displayable) {
            addNotify();
        }
        Dimension d = getPreferredSize();
        if (minSize != null) {
            d.width = Math.max(d.width, minSize.width);
            d.height = Math.max(d.height, minSize.height);
        }
        setSize(d);
        validate();
    }

    @Override
    public void setMinimumSize(Dimension minimumSize) {
        super.setMinimumSize(minimumSize);
        if (minimumSize != null && (width < minimumSize.width || height < minimumSize.height) && !(this instanceof Frame)) {
            setSize(Math.max(width, minimumSize.width), Math.max(height, minimumSize.height));
        }
    }

    public void setLocationRelativeTo(Component c) {
        Rectangle area;
        if (c == null || !c.isShowing()) {
            Dimension s = Display.screenSize();
            area = new Rectangle(0, 0, s.width, s.height);
        } else {
            Point p = c.getLocationOnScreen();
            area = new Rectangle(p.x, p.y, c.getWidth(), c.getHeight());
        }
        int nx = area.x + (area.width - width) / 2;
        int ny = area.y + (area.height - height) / 2;
        Dimension s = Display.screenSize();
        nx = Math.max(0, Math.min(nx, s.width - width));
        ny = Math.max(0, Math.min(ny, s.height - height));
        setLocation(nx, ny);
    }

    public void toFront() {
        Display.toFront(this);
    }

    public void toBack() {
    }

    public boolean isActive() {
        return KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow() == this;
    }

    public boolean isFocused() {
        return isActive();
    }

    public Component getFocusOwner() {
        Component f = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        return f != null && KeyboardFocusManager.windowOf(f) == this ? f : null;
    }

    public Component getMostRecentFocusOwner() {
        return mostRecentFocusOwner();
    }

    Component mostRecentFocusOwner() {
        Component c = lastFocus;
        return c != null && c.isShowing() && KeyboardFocusManager.windowOf(c) == this ? c : null;
    }

    void rememberFocus(Component c) {
        lastFocus = c;
    }

    public boolean isFocusableWindow() {
        return focusableWindowState;
    }

    public void setFocusableWindowState(boolean focusableWindowState) {
        this.focusableWindowState = focusableWindowState;
    }

    public boolean getFocusableWindowState() {
        return focusableWindowState;
    }

    public void setAutoRequestFocus(boolean autoRequestFocus) {
        this.autoRequestFocus = autoRequestFocus;
    }

    public boolean isAutoRequestFocus() {
        return autoRequestFocus;
    }

    public void setAlwaysOnTop(boolean alwaysOnTop) {
        this.alwaysOnTop = alwaysOnTop;
    }

    public boolean isAlwaysOnTop() {
        return alwaysOnTop;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public Type getType() {
        return type;
    }

    public void setIconImage(Image image) {
        icons = new ArrayList<>();
        if (image != null) {
            icons.add(image);
        }
    }

    public void setIconImages(List<? extends Image> icons) {
        this.icons = new ArrayList<>(icons);
    }

    public List<Image> getIconImages() {
        return new ArrayList<>(icons);
    }

    public void setOpacity(float opacity) {
        this.opacity = opacity;
    }

    public float getOpacity() {
        return opacity;
    }

    public void setShape(Shape shape) {
    }

    @Override
    public Point getLocationOnScreen() {
        return new Point(x, y);
    }

    @Override
    public boolean isOpaque() {
        Color bg = getBackground();
        return bg == null || bg.getAlpha() == 255;
    }

    /** Draws the window: its background (unless it is see-through), then its contents. */
    void paintWindow(Graphics g) {
        Color bg = getBackground();
        if (bg != null && bg.getAlpha() > 0) {
            Color old = g.getColor();
            g.setColor(bg);
            g.fillRect(0, 0, width, height);
            g.setColor(old);
        }
        paint(g);
    }

    /** The control a touch at (x, y) of the window goes to. */
    Component mouseTargetAt(int x, int y) {
        return mouseTarget(x, y);
    }

    public void addWindowListener(WindowListener l) {
        if (l != null) {
            windowListeners.add(l);
        }
    }

    public void removeWindowListener(WindowListener l) {
        windowListeners.remove(l);
    }

    public WindowListener[] getWindowListeners() {
        return windowListeners.toArray(new WindowListener[0]);
    }

    public void addWindowFocusListener(WindowFocusListener l) {
        if (l != null) {
            focusListenersOfWindow.add(l);
        }
    }

    public void removeWindowFocusListener(WindowFocusListener l) {
        focusListenersOfWindow.remove(l);
    }

    public void addWindowStateListener(WindowStateListener l) {
        if (l != null) {
            stateListeners.add(l);
        }
    }

    public void removeWindowStateListener(WindowStateListener l) {
        stateListeners.remove(l);
    }

    @Override
    protected void processEvent(AWTEvent e) {
        if (e instanceof WindowEvent we) {
            processWindowEvent(we);
            return;
        }
        super.processEvent(e);
    }

    protected void processWindowEvent(WindowEvent e) {
        for (WindowListener l : windowListeners) {
            switch (e.getID()) {
                case WindowEvent.WINDOW_OPENED -> l.windowOpened(e);
                case WindowEvent.WINDOW_CLOSING -> l.windowClosing(e);
                case WindowEvent.WINDOW_CLOSED -> l.windowClosed(e);
                case WindowEvent.WINDOW_ICONIFIED -> l.windowIconified(e);
                case WindowEvent.WINDOW_DEICONIFIED -> l.windowDeiconified(e);
                case WindowEvent.WINDOW_ACTIVATED -> l.windowActivated(e);
                case WindowEvent.WINDOW_DEACTIVATED -> l.windowDeactivated(e);
                default -> {
                }
            }
        }
        if (e.getID() == WindowEvent.WINDOW_STATE_CHANGED) {
            for (WindowStateListener l : stateListeners) {
                l.windowStateChanged(e);
            }
        }
        if (e.getID() == WindowEvent.WINDOW_GAINED_FOCUS || e.getID() == WindowEvent.WINDOW_LOST_FOCUS) {
            for (WindowFocusListener l : focusListenersOfWindow) {
                if (e.getID() == WindowEvent.WINDOW_GAINED_FOCUS) {
                    l.windowGainedFocus(e);
                } else {
                    l.windowLostFocus(e);
                }
            }
        }
    }

    /** The back key of the phone, or the close box a computer window would have. */
    public void closeRequested() {
        dispatchEvent(new WindowEvent(this, WindowEvent.WINDOW_CLOSING));
    }
}
