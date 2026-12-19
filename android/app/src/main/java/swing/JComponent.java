package swing;

import awt.Color;
import awt.Component;
import awt.Container;
import awt.Dimension;
import awt.Font;
import awt.Graphics;
import awt.Insets;
import awt.Point;
import awt.Rectangle;
import awt.event.ActionEvent;
import awt.event.ActionListener;
import awt.event.KeyEvent;
import swing.border.Border;
import swing.plaf.ComponentUI;

import java.beans.PropertyChangeListener;
import java.util.HashMap;
import java.util.Map;

/** Stands in for javax.swing.JComponent on Android: painting, borders, look delegates and key bindings as in Swing. */
public abstract class JComponent extends Container implements java.io.Serializable {
    public static final int WHEN_FOCUSED = 0;
    public static final int WHEN_ANCESTOR_OF_FOCUSED_COMPONENT = 1;
    public static final int WHEN_IN_FOCUSED_WINDOW = 2;
    public static final int UNDEFINED_CONDITION = -1;
    public static final String TOOL_TIP_TEXT_KEY = "ToolTipText";

    protected transient ComponentUI ui;
    private Border border;
    private boolean opaque;
    private boolean doubleBuffered = true;
    private boolean requestFocusEnabled = true;
    private boolean verifyInputWhenFocusTarget = true;
    private boolean autoscrolls;
    private boolean inheritsPopupMenu;
    private JPopupMenu popupMenu;
    private float alignmentX = -1f;
    private float alignmentY = -1f;
    private Map<Object, Object> clientProperties;
    private final InputMap[] inputMaps = new InputMap[3];
    private ActionMap actionMap;
    private swing.TransferHandler transferHandler;
    private final java.util.concurrent.CopyOnWriteArrayList<swing.event.AncestorListener> ancestorListeners =
            new java.util.concurrent.CopyOnWriteArrayList<>();

    public JComponent() {
        super();
        enableEvents(awt.AWTEvent.KEY_EVENT_MASK);
        setLocale(JComponent.getDefaultLocale());
    }

    private static java.util.Locale defaultLocale;

    public static java.util.Locale getDefaultLocale() {
        return defaultLocale == null ? java.util.Locale.getDefault() : defaultLocale;
    }

    public static void setDefaultLocale(java.util.Locale l) {
        defaultLocale = l;
    }

    // ------------------------------------------------------------------ look

    public void updateUI() {
    }

    public String getUIClassID() {
        return "ComponentUI";
    }

    protected void setUI(ComponentUI newUI) {
        ComponentUI old = ui;
        if (old != null) {
            old.uninstallUI(this);
        }
        ui = newUI;
        if (ui != null) {
            ui.installUI(this);
        }
        firePropertyChange("UI", old, newUI);
        revalidate();
        repaint();
    }

    public ComponentUI getUI() {
        return ui;
    }

    // ------------------------------------------------------------------ painting

    @Override
    public void paint(Graphics g) {
        Graphics cg = g.create();
        try {
            cg.setColor(getForeground() == null ? Color.BLACK : getForeground());
            Font f = getFont();
            if (f != null) {
                cg.setFont(f);
            }
            paintComponent(cg);
            paintBorder(cg);
            paintChildren(cg);
        } finally {
            cg.dispose();
        }
    }

    protected void paintComponent(Graphics g) {
        if (ui != null) {
            Graphics sg = g.create();
            try {
                ui.update(sg, this);
            } finally {
                sg.dispose();
            }
        } else if (isOpaque()) {
            Color bg = getBackground();
            if (bg != null) {
                Color old = g.getColor();
                g.setColor(bg);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(old);
            }
        }
    }

    protected void paintChildren(Graphics g) {
        super.paintChildrenOf(g);
    }

    protected void paintBorder(Graphics g) {
        Border b = getBorder();
        if (b != null) {
            b.paintBorder(this, g, 0, 0, getWidth(), getHeight());
        }
    }

    @Override
    public void update(Graphics g) {
        paint(g);
    }

    public void paintImmediately(int x, int y, int w, int h) {
        awt.Display.paintNow();
    }

    public void paintImmediately(Rectangle r) {
        paintImmediately(r.x, r.y, r.width, r.height);
    }

    public void repaint(Rectangle r) {
        repaint();
    }

    public boolean isPaintingTile() {
        return false;
    }

    public boolean isPaintingForPrint() {
        return false;
    }

    public boolean isOptimizedDrawingEnabled() {
        return true;
    }

    public void setDoubleBuffered(boolean aFlag) {
        doubleBuffered = aFlag;
    }

    public boolean isDoubleBuffered() {
        return doubleBuffered;
    }

    public Rectangle getVisibleRect() {
        Rectangle visible = new Rectangle(0, 0, getWidth(), getHeight());
        Component c = this;
        int x = 0, y = 0;
        while (c.getParent() != null && !(c.getParent() instanceof awt.Window)) {
            x += c.getX();
            y += c.getY();
            Container p = c.getParent();
            Rectangle pr = new Rectangle(-x, -y, p.getWidth(), p.getHeight());
            visible = visible.intersection(pr);
            c = p;
        }
        return visible;
    }

    public void computeVisibleRect(Rectangle visibleRect) {
        visibleRect.setBounds(getVisibleRect());
    }

    public void scrollRectToVisible(Rectangle aRect) {
        Container parent;
        int dx = getX(), dy = getY();
        for (parent = getParent(); !(parent == null) && !(parent instanceof JComponent j && j.scrollToVisibleHere());
             parent = parent.getParent()) {
            Rectangle bounds = parent.getBounds();
            dx += bounds.x;
            dy += bounds.y;
        }
        if (parent instanceof JViewport vp) {
            Rectangle r = new Rectangle(aRect);
            r.x += getX() - (vp.getView() == this ? getX() : 0);
            Point at = SwingUtilities.convertPoint(this, aRect.x, aRect.y, vp.getView());
            vp.scrollRectToVisible(new Rectangle(at.x, at.y, aRect.width, aRect.height));
        }
    }

    boolean scrollToVisibleHere() {
        return false;
    }

    // ------------------------------------------------------------------ border and sizes

    public void setBorder(Border border) {
        Border old = this.border;
        this.border = border;
        firePropertyChange("border", old, border);
        if (old != border) {
            revalidate();
            repaint();
        }
    }

    public Border getBorder() {
        return border;
    }

    @Override
    public Insets getInsets() {
        if (border != null) {
            return border.getBorderInsets(this);
        }
        return new Insets(0, 0, 0, 0);
    }

    public Insets getInsets(Insets insets) {
        Insets i = getInsets();
        if (insets == null) {
            return i;
        }
        insets.set(i.top, i.left, i.bottom, i.right);
        return insets;
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        Dimension size = null;
        if (ui != null) {
            size = ui.getPreferredSize(this);
        }
        return size != null ? size : super.getPreferredSize();
    }

    @Override
    public Dimension getMinimumSize() {
        if (isMinimumSizeSet()) {
            return super.getMinimumSize();
        }
        Dimension size = null;
        if (ui != null) {
            size = ui.getMinimumSize(this);
        }
        return size != null ? size : super.getMinimumSize();
    }

    @Override
    public Dimension getMaximumSize() {
        if (isMaximumSizeSet()) {
            return super.getMaximumSize();
        }
        Dimension size = null;
        if (ui != null) {
            size = ui.getMaximumSize(this);
        }
        return size != null ? size : super.getMaximumSize();
    }

    /** What a plain Container would measure, without the look delegate (for the layouts of subclasses). */
    Dimension containerPreferredSize() {
        return super.getPreferredSize();
    }

    @Override
    public boolean contains(int x, int y) {
        return ui != null ? ui.contains(this, x, y) : super.contains(x, y);
    }

    @Override
    public float getAlignmentX() {
        if (alignmentX >= 0) {
            return alignmentX;
        }
        return super.getAlignmentX();
    }

    public void setAlignmentX(float alignmentX) {
        this.alignmentX = alignmentX > 1.0f ? 1.0f : alignmentX < 0.0f ? 0.0f : alignmentX;
        invalidateIfValidPublic();
    }

    @Override
    public float getAlignmentY() {
        if (alignmentY >= 0) {
            return alignmentY;
        }
        return super.getAlignmentY();
    }

    public void setAlignmentY(float alignmentY) {
        this.alignmentY = alignmentY > 1.0f ? 1.0f : alignmentY < 0.0f ? 0.0f : alignmentY;
        invalidateIfValidPublic();
    }

    private void invalidateIfValidPublic() {
        if (isValid()) {
            invalidate();
        }
    }

    @Override
    public int getBaseline(int width, int height) {
        return ui != null ? ui.getBaseline(this, width, height) : -1;
    }

    // ------------------------------------------------------------------ opacity and colors

    @Override
    public boolean isOpaque() {
        return opaque;
    }

    public void setOpaque(boolean isOpaque) {
        opaqueSetByClient = true;
        setOpaqueValue(isOpaque);
    }

    private boolean opaqueSetByClient;

    private void setOpaqueValue(boolean isOpaque) {
        boolean old = opaque;
        opaque = isOpaque;
        firePropertyChange("opaque", old, isOpaque);
        repaint();
    }

    /** The look sets the opacity, unless the program set it itself (as LookAndFeel.installProperty does). */
    void installOpaque(boolean isOpaque) {
        if (!opaqueSetByClient) {
            setOpaqueValue(isOpaque);
        }
    }

    @Override
    public void setForeground(Color fg) {
        super.setForeground(fg);
    }

    @Override
    public void setBackground(Color bg) {
        super.setBackground(bg);
    }

    @Override
    public void setFont(Font font) {
        Font old = getFont();
        super.setFont(font);
        if (font != old) {
            revalidate();
            repaint();
        }
    }

    // ------------------------------------------------------------------ client properties

    public final Object getClientProperty(Object key) {
        if (clientProperties == null) {
            return null;
        }
        synchronized (clientProperties) {
            return clientProperties.get(key);
        }
    }

    public final void putClientProperty(Object key, Object value) {
        if (clientProperties == null) {
            if (value == null) {
                return;
            }
            clientProperties = new HashMap<>();
        }
        Object old;
        synchronized (clientProperties) {
            old = value == null ? clientProperties.remove(key) : clientProperties.put(key, value);
        }
        if (key instanceof String s) {
            firePropertyChange(s, old, value);
        }
    }

    // ------------------------------------------------------------------ tool tips

    public void setToolTipText(String text) {
        String old = getToolTipText();
        putClientProperty(TOOL_TIP_TEXT_KEY, text);
        if (text != null) {
            if (old == null) {
                ToolTipManager.sharedInstance().registerComponent(this);
            }
        } else {
            ToolTipManager.sharedInstance().unregisterComponent(this);
        }
    }

    public String getToolTipText() {
        return (String) getClientProperty(TOOL_TIP_TEXT_KEY);
    }

    public String getToolTipText(awt.event.MouseEvent event) {
        return getToolTipText();
    }

    public Point getToolTipLocation(awt.event.MouseEvent event) {
        return null;
    }

    public JToolTip createToolTip() {
        JToolTip tip = new JToolTip();
        tip.setComponent(this);
        return tip;
    }

    // ------------------------------------------------------------------ focus and keys

    public void setRequestFocusEnabled(boolean requestFocusEnabled) {
        this.requestFocusEnabled = requestFocusEnabled;
    }

    public boolean isRequestFocusEnabled() {
        return requestFocusEnabled;
    }

    public void setVerifyInputWhenFocusTarget(boolean verify) {
        verifyInputWhenFocusTarget = verify;
    }

    public boolean getVerifyInputWhenFocusTarget() {
        return verifyInputWhenFocusTarget;
    }

    public void setInputVerifier(InputVerifier inputVerifier) {
    }

    public void grabFocus() {
        requestFocus();
    }

    public boolean isManagingFocus() {
        return false;
    }

    public final InputMap getInputMap(int condition) {
        return getInputMap(condition, true);
    }

    public final InputMap getInputMap() {
        return getInputMap(WHEN_FOCUSED, true);
    }

    final InputMap getInputMap(int condition, boolean create) {
        if (condition < 0 || condition > 2) {
            throw new IllegalArgumentException("condition must be one of JComponent.WHEN_IN_FOCUSED_WINDOW, "
                    + "JComponent.WHEN_FOCUSED or JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT");
        }
        if (inputMaps[condition] == null && create) {
            inputMaps[condition] = condition == WHEN_IN_FOCUSED_WINDOW ? new ComponentInputMap(this) : new InputMap();
        }
        return inputMaps[condition];
    }

    public final void setInputMap(int condition, InputMap map) {
        inputMaps[condition] = map;
    }

    public final ActionMap getActionMap() {
        if (actionMap == null) {
            actionMap = new ActionMap();
        }
        return actionMap;
    }

    public final void setActionMap(ActionMap am) {
        actionMap = am;
    }

    public void registerKeyboardAction(ActionListener anAction, String aCommand, KeyStroke aKeyStroke, int aCondition) {
        InputMap inputMap = getInputMap(aCondition, true);
        ActionMap am = getActionMap();
        ActionStandin action = new ActionStandin(anAction, aCommand);
        inputMap.put(aKeyStroke, action);
        am.put(action, action);
    }

    public void registerKeyboardAction(ActionListener anAction, KeyStroke aKeyStroke, int aCondition) {
        registerKeyboardAction(anAction, null, aKeyStroke, aCondition);
    }

    public void unregisterKeyboardAction(KeyStroke aKeyStroke) {
        for (int i = 0; i < 3; i++) {
            InputMap im = getInputMap(i, false);
            if (im != null) {
                Object key = im.get(aKeyStroke);
                im.remove(aKeyStroke);
                if (key != null) {
                    getActionMap().remove(key);
                }
            }
        }
    }

    public void resetKeyboardActions() {
        for (int i = 0; i < 3; i++) {
            if (inputMaps[i] != null) {
                inputMaps[i].clear();
            }
        }
        if (actionMap != null) {
            actionMap.clear();
        }
    }

    public KeyStroke[] getRegisteredKeyStrokes() {
        java.util.List<KeyStroke> out = new java.util.ArrayList<>();
        for (int i = 0; i < 3; i++) {
            InputMap im = getInputMap(i, false);
            if (im != null && im.keys() != null) {
                out.addAll(java.util.Arrays.asList(im.keys()));
            }
        }
        return out.toArray(new KeyStroke[0]);
    }

    private static final class ActionStandin implements Action, SwingUtilities.JComponentActionStandin {
        private final ActionListener actionListener;
        private final String command;

        ActionStandin(ActionListener actionListener, String command) {
            this.actionListener = actionListener;
            this.command = command;
        }

        @Override
        public Object getValue(String key) {
            return Action.ACTION_COMMAND_KEY.equals(key) ? command : null;
        }

        @Override
        public void putValue(String key, Object value) {
        }

        @Override
        public void setEnabled(boolean b) {
        }

        @Override
        public boolean isEnabled() {
            return true;
        }

        @Override
        public void addPropertyChangeListener(PropertyChangeListener listener) {
        }

        @Override
        public void removePropertyChangeListener(PropertyChangeListener listener) {
        }

        @Override
        public void actionPerformed(ActionEvent ae) {
            if (actionListener != null) {
                actionListener.actionPerformed(ae);
            }
        }
    }

    @Override
    protected void processKeyEvent(KeyEvent e) {
        super.processKeyEvent(e);
        if (!e.isConsumed()) {
            processComponentKeyEvent(e);
        }
        if (!e.isConsumed()) {
            processKeyBindingsFor(e);
        }
    }

    protected void processComponentKeyEvent(KeyEvent e) {
    }

    /** The key bindings of the focused control, its parents, then every control of the window (as in Swing). */
    private void processKeyBindingsFor(KeyEvent e) {
        KeyStroke ks = e.getID() == KeyEvent.KEY_TYPED ? KeyStroke.getKeyStroke(e.getKeyChar())
                : KeyStroke.getKeyStroke(e.getKeyCode(), e.getModifiers() | e.getModifiersEx() & ~0x3f,
                e.getID() == KeyEvent.KEY_RELEASED);
        KeyStroke plain = e.getID() == KeyEvent.KEY_TYPED ? ks
                : KeyStroke.getKeyStroke(e.getKeyCode(), modifiersOld(e), e.getID() == KeyEvent.KEY_RELEASED);
        if (processKeyBinding(ks, e, WHEN_FOCUSED, true) || processKeyBinding(plain, e, WHEN_FOCUSED, true)) {
            return;
        }
        for (Container parent = getParent(); parent != null; parent = parent.getParent()) {
            if (parent instanceof JComponent jc && (jc.processKeyBinding(ks, e, WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, true)
                    || jc.processKeyBinding(plain, e, WHEN_ANCESTOR_OF_FOCUSED_COMPONENT, true))) {
                return;
            }
            if (parent instanceof awt.Window) {
                break;
            }
        }
        awt.Window w = SwingUtilities.getWindowAncestor(this);
        if (w != null) {
            processInWindow(w, ks, plain, e);
        }
    }

    private static int modifiersOld(KeyEvent e) {
        int m = 0;
        if (e.isShiftDown()) {
            m |= awt.event.InputEvent.SHIFT_DOWN_MASK;
        }
        if (e.isControlDown()) {
            m |= awt.event.InputEvent.CTRL_DOWN_MASK;
        }
        if (e.isAltDown()) {
            m |= awt.event.InputEvent.ALT_DOWN_MASK;
        }
        if (e.isMetaDown()) {
            m |= awt.event.InputEvent.META_DOWN_MASK;
        }
        return m;
    }

    /** The bindings for the whole window: the deepest showing controls first. */
    static boolean processInWindow(Container c, KeyStroke ks, KeyStroke plain, KeyEvent e) {
        for (Component child : c.getComponents()) {
            if (!child.isVisible()) {
                continue;
            }
            if (child instanceof Container k && processInWindow(k, ks, plain, e)) {
                return true;
            }
        }
        if (c instanceof JComponent jc && jc.isShowing() && jc.isEnabled()) {
            return jc.processKeyBinding(ks, e, WHEN_IN_FOCUSED_WINDOW, true)
                    || jc.processKeyBinding(plain, e, WHEN_IN_FOCUSED_WINDOW, true);
        }
        return false;
    }

    protected boolean processKeyBinding(KeyStroke ks, KeyEvent e, int condition, boolean pressed) {
        InputMap map = getInputMap(condition, false);
        ActionMap am = actionMap;
        if (map != null && am != null && isEnabled()) {
            Object binding = map.get(ks);
            Action action = binding == null ? null : am.get(binding);
            if (action != null) {
                return SwingUtilities.notifyAction(action, ks, e, this, e.getModifiers());
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ misc

    public JRootPane getRootPane() {
        return SwingUtilities.getRootPane(this);
    }

    public Container getTopLevelAncestor() {
        for (Container p = this; p != null; p = p.getParent()) {
            if (p instanceof awt.Window) {
                return p;
            }
        }
        return null;
    }

    public void setAutoscrolls(boolean autoscrolls) {
        this.autoscrolls = autoscrolls;
    }

    public boolean getAutoscrolls() {
        return autoscrolls;
    }

    public void setComponentPopupMenu(JPopupMenu popup) {
        popupMenu = popup;
    }

    public JPopupMenu getComponentPopupMenu() {
        return popupMenu;
    }

    public void setInheritsPopupMenu(boolean value) {
        inheritsPopupMenu = value;
    }

    public boolean getInheritsPopupMenu() {
        return inheritsPopupMenu;
    }

    public void setTransferHandler(TransferHandler newHandler) {
        transferHandler = newHandler;
    }

    public TransferHandler getTransferHandler() {
        return transferHandler;
    }

    public void addAncestorListener(swing.event.AncestorListener listener) {
        if (listener != null) {
            ancestorListeners.add(listener);
        }
    }

    public void removeAncestorListener(swing.event.AncestorListener listener) {
        ancestorListeners.remove(listener);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        for (swing.event.AncestorListener l : ancestorListeners) {
            l.ancestorAdded(new swing.event.AncestorEvent(this, swing.event.AncestorEvent.ANCESTOR_ADDED, this, getParent()));
        }
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        for (swing.event.AncestorListener l : ancestorListeners) {
            l.ancestorRemoved(new swing.event.AncestorEvent(this, swing.event.AncestorEvent.ANCESTOR_REMOVED, this, getParent()));
        }
    }

    @Override
    public void revalidate() {
        super.revalidate();
    }

    public boolean isValidateRoot() {
        return false;
    }

    @Override
    public void firePropertyChange(String propertyName, boolean oldValue, boolean newValue) {
        super.firePropertyChange(propertyName, oldValue, newValue);
    }

    @Override
    public void firePropertyChange(String propertyName, int oldValue, int newValue) {
        super.firePropertyChange(propertyName, oldValue, newValue);
    }

    @Override
    public void firePropertyChange(String propertyName, char oldValue, char newValue) {
        super.firePropertyChange(propertyName, oldValue, newValue);
    }

    @Override
    protected void firePropertyChange(String propertyName, Object oldValue, Object newValue) {
        super.firePropertyChange(propertyName, oldValue, newValue);
    }

    @Override
    protected boolean takesFocus() {
        return false;
    }

    public static boolean isLightweightComponent(Component c) {
        return !(c instanceof awt.Window);
    }

    @Override
    public accessibility.AccessibleContext getAccessibleContext() {
        return super.getAccessibleContext();
    }

    @Override
    protected String paramString() {
        return super.paramString() + (opaque ? ",opaque" : "");
    }

    /** Stands in for javax.swing.JComponent.AccessibleJComponent on Android. */
    public abstract class AccessibleJComponent extends accessibility.AccessibleContext {
        protected AccessibleJComponent() {
            super(JComponent.this);
        }
    }
}
