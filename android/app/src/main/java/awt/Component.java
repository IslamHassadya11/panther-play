package awt;

import awt.event.ComponentEvent;
import awt.event.ComponentListener;
import awt.event.FocusEvent;
import awt.event.FocusListener;
import awt.event.HierarchyEvent;
import awt.event.HierarchyListener;
import awt.event.KeyEvent;
import awt.event.KeyListener;
import awt.event.MouseEvent;
import awt.event.MouseListener;
import awt.event.MouseMotionListener;
import awt.event.MouseWheelEvent;
import awt.event.MouseWheelListener;
import awt.image.ImageObserver;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for java.awt.Component on Android: every control of the screens is one. */
public abstract class Component implements ImageObserver, java.io.Serializable {
    public static final float TOP_ALIGNMENT = 0.0f;
    public static final float CENTER_ALIGNMENT = 0.5f;
    public static final float BOTTOM_ALIGNMENT = 1.0f;
    public static final float LEFT_ALIGNMENT = 0.0f;
    public static final float RIGHT_ALIGNMENT = 1.0f;
    static final Object TREE_LOCK = new Object();

    /** A mouse-motion listener of the stand-in itself that does nothing with a dragging finger. */
    public interface QuietDrags {
    }

    Container parent;
    int x;
    int y;
    int width;
    int height;
    boolean visible = true;
    boolean enabled = true;
    boolean focusable = true;
    boolean focusableSet;
    boolean valid;
    boolean displayable;
    Color foreground;
    Color background;
    Font font;
    Cursor cursor;
    String name;
    Locale locale;
    Dimension prefSize;
    Dimension minSize;
    Dimension maxSize;
    ComponentOrientation orientation = ComponentOrientation.UNKNOWN;
    boolean focusTraversalKeysEnabled = true;
    boolean ignoreRepaint;
    long eventMask;
    /** Whether this component was showing when its hierarchy listeners last heard of it. */
    boolean wasShowing;
    protected accessibility.AccessibleContext accessibleContext;

    final CopyOnWriteArrayList<MouseListener> mouseListeners = new CopyOnWriteArrayList<>();
    final CopyOnWriteArrayList<MouseMotionListener> motionListeners = new CopyOnWriteArrayList<>();
    final CopyOnWriteArrayList<MouseWheelListener> wheelListeners = new CopyOnWriteArrayList<>();
    final CopyOnWriteArrayList<KeyListener> keyListeners = new CopyOnWriteArrayList<>();
    final CopyOnWriteArrayList<FocusListener> focusListeners = new CopyOnWriteArrayList<>();
    final CopyOnWriteArrayList<ComponentListener> componentListeners = new CopyOnWriteArrayList<>();
    final CopyOnWriteArrayList<HierarchyListener> hierarchyListeners = new CopyOnWriteArrayList<>();
    private PropertyChangeSupport changes;

    protected Component() {
    }

    // ------------------------------------------------------------------ names and tree

    public String getName() {
        return name;
    }

    public void setName(String name) {
        String old = this.name;
        this.name = name;
        firePropertyChange("name", old, name);
    }

    public Container getParent() {
        return parent;
    }

    public final Object getTreeLock() {
        return TREE_LOCK;
    }

    public Toolkit getToolkit() {
        return Toolkit.getDefaultToolkit();
    }

    public GraphicsConfiguration getGraphicsConfiguration() {
        return GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
    }

    public boolean isValid() {
        return valid;
    }

    public boolean isDisplayable() {
        return displayable;
    }

    public boolean isLightweight() {
        return !(this instanceof Window);
    }

    public boolean isVisible() {
        return visible;
    }

    public boolean isShowing() {
        if (!visible || !displayable) {
            return false;
        }
        Container p = parent;
        return p == null ? false : p.isShowing();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean b) {
        if (enabled != b) {
            enabled = b;
            if (!b && isFocusOwner()) {
                KeyboardFocusManager.getCurrentKeyboardFocusManager().setFocusOwner(null);
            }
            firePropertyChange("enabled", !b, b);
            repaint();
        }
    }

    public void setVisible(boolean b) {
        if (visible == b) {
            return;
        }
        visible = b;
        if (!b && isFocusOwner()) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().setFocusOwner(null);
        }
        Container p = parent;
        if (p != null) {
            p.invalidate();
        }
        Display.layoutLater();
        postComponentEvent(b ? ComponentEvent.COMPONENT_SHOWN : ComponentEvent.COMPONENT_HIDDEN);
        checkShowing(this);
        Display.repaint();
    }

    public void show() {
        setVisible(true);
    }

    public void hide() {
        setVisible(false);
    }

    public boolean isOpaque() {
        return true;
    }

    // ------------------------------------------------------------------ colors and fonts

    public Color getForeground() {
        Color c = foreground;
        if (c != null) {
            return c;
        }
        Container p = parent;
        return p != null ? p.getForeground() : null;
    }

    public void setForeground(Color c) {
        Color old = foreground;
        foreground = c;
        firePropertyChange("foreground", old, c);
        repaint();
    }

    public boolean isForegroundSet() {
        return foreground != null;
    }

    public Color getBackground() {
        Color c = background;
        if (c != null) {
            return c;
        }
        Container p = parent;
        return p != null ? p.getBackground() : null;
    }

    public void setBackground(Color c) {
        Color old = background;
        background = c;
        firePropertyChange("background", old, c);
        repaint();
    }

    public boolean isBackgroundSet() {
        return background != null;
    }

    public Font getFont() {
        Font f = font;
        if (f != null) {
            return f;
        }
        Container p = parent;
        return p != null ? p.getFont() : null;
    }

    public void setFont(Font f) {
        Font old = font;
        font = f;
        firePropertyChange("font", old, f);
        if (old != f && (old == null || !old.equals(f))) {
            invalidateIfValid();
        }
        repaint();
    }

    void invalidateIfValid() {
        if (valid) {
            invalidate();
        }
    }

    public boolean isFontSet() {
        return font != null;
    }

    public FontMetrics getFontMetrics(Font font) {
        return FontMetrics.of(font);
    }

    public Locale getLocale() {
        if (locale != null) {
            return locale;
        }
        Container p = parent;
        return p != null ? p.getLocale() : Locale.getDefault();
    }

    public void setLocale(Locale l) {
        Locale old = locale;
        locale = l;
        firePropertyChange("locale", old, l);
    }

    public void setCursor(Cursor cursor) {
        this.cursor = cursor;
    }

    public Cursor getCursor() {
        Cursor c = cursor;
        if (c != null) {
            return c;
        }
        Container p = parent;
        return p != null ? p.getCursor() : Cursor.getDefaultCursor();
    }

    public boolean isCursorSet() {
        return cursor != null;
    }

    public ComponentOrientation getComponentOrientation() {
        return orientation;
    }

    public void setComponentOrientation(ComponentOrientation o) {
        ComponentOrientation old = orientation;
        orientation = o;
        firePropertyChange("componentOrientation", old, o);
        invalidateIfValid();
    }

    public void applyComponentOrientation(ComponentOrientation o) {
        setComponentOrientation(o);
    }

    // ------------------------------------------------------------------ place and size

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public Point getLocation() {
        return new Point(x, y);
    }

    public Point getLocation(Point rv) {
        if (rv == null) {
            return getLocation();
        }
        rv.setLocation(x, y);
        return rv;
    }

    public Point getLocationOnScreen() {
        int sx = 0, sy = 0;
        for (Component c = this; c != null; c = c.parent) {
            sx += c.x;
            sy += c.y;
            if (c instanceof Window) {
                break;
            }
        }
        return new Point(sx, sy);
    }

    public Dimension getSize() {
        return new Dimension(width, height);
    }

    public Dimension getSize(Dimension rv) {
        if (rv == null) {
            return getSize();
        }
        rv.setSize(width, height);
        return rv;
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, width, height);
    }

    public Rectangle getBounds(Rectangle rv) {
        if (rv == null) {
            return getBounds();
        }
        rv.setBounds(x, y, width, height);
        return rv;
    }

    public void setLocation(int x, int y) {
        setBounds(x, y, width, height);
    }

    public void setLocation(Point p) {
        setLocation(p.x, p.y);
    }

    public void setSize(int width, int height) {
        setBounds(x, y, width, height);
    }

    public void setSize(Dimension d) {
        setSize(d.width, d.height);
    }

    public void setBounds(Rectangle r) {
        setBounds(r.x, r.y, r.width, r.height);
    }

    public void setBounds(int x, int y, int width, int height) {
        boolean resized = this.width != width || this.height != height;
        boolean moved = this.x != x || this.y != y;
        if (!resized && !moved) {
            return;
        }
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        if (resized) {
            invalidate();
        }
        Container p = parent;
        if (p != null && (resized || moved)) {
            p.invalidateIfValid();
        }
        if (resized) {
            postComponentEvent(ComponentEvent.COMPONENT_RESIZED);
        }
        if (moved) {
            postComponentEvent(ComponentEvent.COMPONENT_MOVED);
        }
        Display.repaint();
    }

    /**
     * As in Java, a component's resize, move, show and hide events wait in the event queue: the listeners get them
     * after the window has laid itself out.
     */
    private void postComponentEvent(int id) {
        if (componentListeners.isEmpty() && !(this instanceof Window)) {
            return;
        }
        ComponentEvent e = new ComponentEvent(this, id);
        EventQueue.invokeLater(() -> dispatchEvent(e));
    }

    public void reshape(int x, int y, int width, int height) {
        setBounds(x, y, width, height);
    }

    public boolean contains(int x, int y) {
        return (x >= 0) && (x < width) && (y >= 0) && (y < height);
    }

    public boolean contains(Point p) {
        return contains(p.x, p.y);
    }

    public Component getComponentAt(int x, int y) {
        return contains(x, y) ? this : null;
    }

    public Component getComponentAt(Point p) {
        return getComponentAt(p.x, p.y);
    }

    public Point getMousePosition() {
        return null;
    }

    public Dimension getPreferredSize() {
        Dimension d = prefSize;
        if (d != null) {
            return new Dimension(d);
        }
        return getMinimumSize();
    }

    public void setPreferredSize(Dimension d) {
        Dimension old = prefSize;
        prefSize = d == null ? null : new Dimension(d);
        firePropertyChange("preferredSize", old, d);
        invalidateIfValid();
    }

    public boolean isPreferredSizeSet() {
        return prefSize != null;
    }

    public Dimension getMinimumSize() {
        Dimension d = minSize;
        if (d != null) {
            return new Dimension(d);
        }
        return new Dimension(width, height);
    }

    public void setMinimumSize(Dimension d) {
        Dimension old = minSize;
        minSize = d == null ? null : new Dimension(d);
        firePropertyChange("minimumSize", old, d);
        invalidateIfValid();
    }

    public boolean isMinimumSizeSet() {
        return minSize != null;
    }

    public Dimension getMaximumSize() {
        Dimension d = maxSize;
        if (d != null) {
            return new Dimension(d);
        }
        return new Dimension(Short.MAX_VALUE, Short.MAX_VALUE);
    }

    public void setMaximumSize(Dimension d) {
        Dimension old = maxSize;
        maxSize = d == null ? null : new Dimension(d);
        firePropertyChange("maximumSize", old, d);
        invalidateIfValid();
    }

    public boolean isMaximumSizeSet() {
        return maxSize != null;
    }

    public float getAlignmentX() {
        return CENTER_ALIGNMENT;
    }

    public float getAlignmentY() {
        return CENTER_ALIGNMENT;
    }

    public int getBaseline(int width, int height) {
        return -1;
    }

    // ------------------------------------------------------------------ layout

    public void doLayout() {
    }

    public void layout() {
        doLayout();
    }

    public void validate() {
        valid = true;
    }

    public void invalidate() {
        valid = false;
        Container p = parent;
        if (p != null && p.valid) {
            p.invalidate();
        }
        Display.layoutLater();
    }

    public void revalidate() {
        invalidate();
        Display.layoutLater();
        Display.repaint();
    }

    // ------------------------------------------------------------------ drawing

    public Graphics getGraphics() {
        // Drawing happens only when the whole screen is drawn; a drawing made outside is drawn on a spare image.
        awt.image.BufferedImage scratch = new awt.image.BufferedImage(Math.max(1, width), Math.max(1, height),
                awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scratch.createGraphics();
        g.setFont(getFont() == null ? new Font(Font.DIALOG, Font.PLAIN, 12) : getFont());
        g.setColor(getForeground() == null ? Color.BLACK : getForeground());
        return g;
    }

    public void paint(Graphics g) {
    }

    public void update(Graphics g) {
        paint(g);
    }

    public void paintAll(Graphics g) {
        paint(g);
    }

    public void repaint() {
        if (!ignoreRepaint) {
            Display.repaint();
        }
    }

    public void repaint(long tm) {
        repaint();
    }

    public void repaint(int x, int y, int width, int height) {
        repaint();
    }

    public void repaint(long tm, int x, int y, int width, int height) {
        repaint();
    }

    public void setIgnoreRepaint(boolean ignoreRepaint) {
        this.ignoreRepaint = ignoreRepaint;
    }

    public boolean getIgnoreRepaint() {
        return ignoreRepaint;
    }

    public void print(Graphics g) {
        paint(g);
    }

    @Override
    public boolean imageUpdate(Image img, int infoflags, int x, int y, int w, int h) {
        return false;
    }

    public void addNotify() {
        displayable = true;
        invalidate();
    }

    public void removeNotify() {
        if (isFocusOwner()) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().setFocusOwner(null);
        }
        displayable = false;
    }

    // ------------------------------------------------------------------ focus

    public boolean isFocusable() {
        return focusable;
    }

    public void setFocusable(boolean focusable) {
        boolean old = this.focusable;
        this.focusable = focusable;
        focusableSet = true;
        if (!focusable && isFocusOwner()) {
            KeyboardFocusManager.getCurrentKeyboardFocusManager().setFocusOwner(null);
        }
        firePropertyChange("focusable", old, focusable);
    }

    public boolean isFocusTraversable() {
        return isFocusable();
    }

    /** Whether the keys can go to this control now. */
    boolean canTakeFocus() {
        return focusable && enabled && visible && isShowing() && !(this instanceof Window) && takesFocus();
    }

    /** Whether this kind of control takes the keys at all (plain panels and labels do not). */
    protected boolean takesFocus() {
        return true;
    }

    public boolean isFocusOwner() {
        return KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner() == this;
    }

    public boolean hasFocus() {
        return isFocusOwner();
    }

    public void requestFocus() {
        requestFocusInWindow();
    }

    public boolean requestFocus(boolean temporary) {
        return requestFocusInWindow();
    }

    public boolean requestFocusInWindow() {
        if (!(focusable && enabled && visible)) {
            return false;
        }
        Window w = KeyboardFocusManager.windowOf(this);
        if (w == null) {
            return false;
        }
        w.rememberFocus(this);
        KeyboardFocusManager kfm = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        if (kfm.getFocusedWindow() == w || kfm.getFocusedWindow() == null) {
            return kfm.setFocusOwner(this);
        }
        return true;
    }

    public void transferFocus() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().focusNextComponent(this);
    }

    public void transferFocusBackward() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().focusPreviousComponent(this);
    }

    public void setFocusTraversalKeysEnabled(boolean enabled) {
        focusTraversalKeysEnabled = enabled;
    }

    public boolean getFocusTraversalKeysEnabled() {
        return focusTraversalKeysEnabled;
    }

    public void setFocusTraversalKeys(int id, java.util.Set<? extends AWTKeyStroke> keystrokes) {
    }

    // ------------------------------------------------------------------ events

    public final void dispatchEvent(AWTEvent e) {
        Toolkit.getDefaultToolkit().notifyListeners(e);
        dispatchEventWithoutToolkit(e);
    }

    final void dispatchEventWithoutToolkit(AWTEvent e) {
        processEvent(e);
    }

    protected void processEvent(AWTEvent e) {
        if (e instanceof FocusEvent fe) {
            processFocusEvent(fe);
        } else if (e instanceof MouseWheelEvent we) {
            processMouseWheelEvent(we);
        } else if (e instanceof MouseEvent me) {
            if (me.getID() == MouseEvent.MOUSE_DRAGGED || me.getID() == MouseEvent.MOUSE_MOVED) {
                processMouseMotionEvent(me);
            } else {
                processMouseEvent(me);
            }
        } else if (e instanceof KeyEvent ke) {
            processKeyEvent(ke);
        } else if (e instanceof HierarchyEvent he) {
            processHierarchyEvent(he);
        } else if (e instanceof ComponentEvent ce) {
            processComponentEvent(ce);
        }
    }

    protected void processComponentEvent(ComponentEvent e) {
        for (ComponentListener l : componentListeners) {
            switch (e.getID()) {
                case ComponentEvent.COMPONENT_RESIZED -> l.componentResized(e);
                case ComponentEvent.COMPONENT_MOVED -> l.componentMoved(e);
                case ComponentEvent.COMPONENT_SHOWN -> l.componentShown(e);
                case ComponentEvent.COMPONENT_HIDDEN -> l.componentHidden(e);
                default -> {
                }
            }
        }
    }

    protected void processFocusEvent(FocusEvent e) {
        for (FocusListener l : focusListeners) {
            if (e.getID() == FocusEvent.FOCUS_GAINED) {
                l.focusGained(e);
            } else {
                l.focusLost(e);
            }
        }
    }

    protected void processKeyEvent(KeyEvent e) {
        for (KeyListener l : keyListeners) {
            if (e.isConsumed()) {
                break;
            }
            switch (e.getID()) {
                case KeyEvent.KEY_PRESSED -> l.keyPressed(e);
                case KeyEvent.KEY_RELEASED -> l.keyReleased(e);
                default -> l.keyTyped(e);
            }
        }
    }

    protected void processMouseEvent(MouseEvent e) {
        for (MouseListener l : mouseListeners) {
            switch (e.getID()) {
                case MouseEvent.MOUSE_PRESSED -> l.mousePressed(e);
                case MouseEvent.MOUSE_RELEASED -> l.mouseReleased(e);
                case MouseEvent.MOUSE_CLICKED -> l.mouseClicked(e);
                case MouseEvent.MOUSE_ENTERED -> l.mouseEntered(e);
                case MouseEvent.MOUSE_EXITED -> l.mouseExited(e);
                default -> {
                }
            }
        }
    }

    protected void processMouseMotionEvent(MouseEvent e) {
        for (MouseMotionListener l : motionListeners) {
            if (e.getID() == MouseEvent.MOUSE_DRAGGED) {
                l.mouseDragged(e);
            } else {
                l.mouseMoved(e);
            }
        }
    }

    protected void processMouseWheelEvent(MouseWheelEvent e) {
        for (MouseWheelListener l : wheelListeners) {
            l.mouseWheelMoved(e);
        }
    }

    protected void processHierarchyEvent(HierarchyEvent e) {
        for (HierarchyListener l : hierarchyListeners) {
            l.hierarchyChanged(e);
        }
    }

    protected final void enableEvents(long eventsToEnable) {
        eventMask |= eventsToEnable;
    }

    protected final void disableEvents(long eventsToDisable) {
        eventMask &= ~eventsToDisable;
    }

    /** Whether a touch can be given to this control (it listens to the mouse). */
    boolean wantsMouse() {
        return !mouseListeners.isEmpty() || !motionListeners.isEmpty() || !wheelListeners.isEmpty()
                || (eventMask & (AWTEvent.MOUSE_EVENT_MASK | AWTEvent.MOUSE_MOTION_EVENT_MASK
                | AWTEvent.MOUSE_WHEEL_EVENT_MASK)) != 0;
    }

    public synchronized void addMouseListener(MouseListener l) {
        if (l != null) {
            mouseListeners.add(l);
        }
    }

    public synchronized void removeMouseListener(MouseListener l) {
        mouseListeners.remove(l);
    }

    public synchronized MouseListener[] getMouseListeners() {
        return mouseListeners.toArray(new MouseListener[0]);
    }

    public synchronized void addMouseMotionListener(MouseMotionListener l) {
        if (l != null) {
            motionListeners.add(l);
        }
    }

    public synchronized void removeMouseMotionListener(MouseMotionListener l) {
        motionListeners.remove(l);
    }

    public synchronized MouseMotionListener[] getMouseMotionListeners() {
        return motionListeners.toArray(new MouseMotionListener[0]);
    }

    public synchronized void addMouseWheelListener(MouseWheelListener l) {
        if (l != null) {
            wheelListeners.add(l);
        }
    }

    public synchronized void removeMouseWheelListener(MouseWheelListener l) {
        wheelListeners.remove(l);
    }

    public synchronized MouseWheelListener[] getMouseWheelListeners() {
        return wheelListeners.toArray(new MouseWheelListener[0]);
    }

    public synchronized void addKeyListener(KeyListener l) {
        if (l != null) {
            keyListeners.add(l);
        }
    }

    public synchronized void removeKeyListener(KeyListener l) {
        keyListeners.remove(l);
    }

    public synchronized KeyListener[] getKeyListeners() {
        return keyListeners.toArray(new KeyListener[0]);
    }

    public synchronized void addFocusListener(FocusListener l) {
        if (l != null) {
            focusListeners.add(l);
        }
    }

    public synchronized void removeFocusListener(FocusListener l) {
        focusListeners.remove(l);
    }

    public synchronized FocusListener[] getFocusListeners() {
        return focusListeners.toArray(new FocusListener[0]);
    }

    public synchronized void addComponentListener(ComponentListener l) {
        if (l != null) {
            componentListeners.add(l);
        }
    }

    public synchronized void removeComponentListener(ComponentListener l) {
        componentListeners.remove(l);
    }

    public synchronized ComponentListener[] getComponentListeners() {
        return componentListeners.toArray(new ComponentListener[0]);
    }

    public void addHierarchyListener(HierarchyListener l) {
        if (l != null) {
            hierarchyListeners.add(l);
            wasShowing = isShowing();
        }
    }

    public void removeHierarchyListener(HierarchyListener l) {
        hierarchyListeners.remove(l);
    }

    public synchronized HierarchyListener[] getHierarchyListeners() {
        return hierarchyListeners.toArray(new HierarchyListener[0]);
    }

    /** Tells the hierarchy listeners in a part of the screens whether their control started or stopped showing. */
    static void checkShowing(Component root) {
        if (!root.hierarchyListeners.isEmpty()) {
            boolean now = root.isShowing();
            if (now != root.wasShowing) {
                root.wasShowing = now;
                root.dispatchEvent(new HierarchyEvent(root, HierarchyEvent.HIERARCHY_CHANGED, root, root.parent,
                        HierarchyEvent.SHOWING_CHANGED));
            }
        }
        if (root instanceof Container c) {
            for (Component child : c.getComponents()) {
                checkShowing(child);
            }
        }
    }

    /** Tells the hierarchy listeners that a control got a new parent (or lost it). */
    static void parentChanged(Component root, Component changed, Container changedParent) {
        if (!root.hierarchyListeners.isEmpty()) {
            long flags = HierarchyEvent.PARENT_CHANGED;
            boolean now = root.isShowing();
            if (now != root.wasShowing) {
                root.wasShowing = now;
                flags |= HierarchyEvent.SHOWING_CHANGED;
            }
            root.dispatchEvent(new HierarchyEvent(root, HierarchyEvent.HIERARCHY_CHANGED, changed, changedParent, flags));
        }
        if (root instanceof Container c) {
            for (Component child : c.getComponents()) {
                parentChanged(child, changed, changedParent);
            }
        }
    }

    // ------------------------------------------------------------------ properties

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        if (listener == null) {
            return;
        }
        synchronized (this) {
            if (changes == null) {
                changes = new PropertyChangeSupport(this);
            }
            changes.addPropertyChangeListener(listener);
        }
    }

    public void addPropertyChangeListener(String propertyName, PropertyChangeListener listener) {
        if (listener == null) {
            return;
        }
        synchronized (this) {
            if (changes == null) {
                changes = new PropertyChangeSupport(this);
            }
            changes.addPropertyChangeListener(propertyName, listener);
        }
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
        if (changes != null) {
            changes.removePropertyChangeListener(listener);
        }
    }

    public void removePropertyChangeListener(String propertyName, PropertyChangeListener listener) {
        if (changes != null) {
            changes.removePropertyChangeListener(propertyName, listener);
        }
    }

    public PropertyChangeListener[] getPropertyChangeListeners() {
        return changes == null ? new PropertyChangeListener[0] : changes.getPropertyChangeListeners();
    }

    public PropertyChangeListener[] getPropertyChangeListeners(String propertyName) {
        return changes == null ? new PropertyChangeListener[0] : changes.getPropertyChangeListeners(propertyName);
    }

    protected void firePropertyChange(String propertyName, Object oldValue, Object newValue) {
        PropertyChangeSupport c = changes;
        if (c == null || (oldValue != null && newValue != null && oldValue.equals(newValue))) {
            return;
        }
        c.firePropertyChange(propertyName, oldValue, newValue);
    }

    protected void firePropertyChange(String propertyName, boolean oldValue, boolean newValue) {
        if (changes != null && oldValue != newValue) {
            changes.firePropertyChange(propertyName, oldValue, newValue);
        }
    }

    protected void firePropertyChange(String propertyName, int oldValue, int newValue) {
        if (changes != null && oldValue != newValue) {
            changes.firePropertyChange(propertyName, oldValue, newValue);
        }
    }

    public void firePropertyChange(String propertyName, byte oldValue, byte newValue) {
        firePropertyChange(propertyName, Byte.valueOf(oldValue), Byte.valueOf(newValue));
    }

    public void firePropertyChange(String propertyName, char oldValue, char newValue) {
        firePropertyChange(propertyName, Character.valueOf(oldValue), Character.valueOf(newValue));
    }

    public void firePropertyChange(String propertyName, short oldValue, short newValue) {
        firePropertyChange(propertyName, Short.valueOf(oldValue), Short.valueOf(newValue));
    }

    public void firePropertyChange(String propertyName, long oldValue, long newValue) {
        firePropertyChange(propertyName, Long.valueOf(oldValue), Long.valueOf(newValue));
    }

    public void firePropertyChange(String propertyName, float oldValue, float newValue) {
        firePropertyChange(propertyName, Float.valueOf(oldValue), Float.valueOf(newValue));
    }

    public void firePropertyChange(String propertyName, double oldValue, double newValue) {
        firePropertyChange(propertyName, Double.valueOf(oldValue), Double.valueOf(newValue));
    }

    // ------------------------------------------------------------------ accessibility

    public accessibility.AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) {
            accessibleContext = new accessibility.AccessibleContext(this);
        }
        return accessibleContext;
    }

    // ------------------------------------------------------------------ text

    protected String paramString() {
        return (name != null ? name + "," : "") + x + "," + y + "," + width + "x" + height
                + (!visible ? ",hidden" : "") + (!enabled ? ",disabled" : "");
    }

    @Override
    public String toString() {
        return getClass().getName() + '[' + paramString() + ']';
    }

    public void list() {
        list(System.out, 0);
    }

    public void list(java.io.PrintStream out, int indent) {
        for (int i = 0; i < indent; i++) {
            out.print(" ");
        }
        out.println(this);
    }
}
