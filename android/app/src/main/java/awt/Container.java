package awt;

import awt.event.ContainerEvent;
import awt.event.ContainerListener;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for java.awt.Container on Android. */
public class Container extends Component {
    final List<Component> children = new ArrayList<>();
    LayoutManager layoutMgr;
    private final CopyOnWriteArrayList<ContainerListener> containerListeners = new CopyOnWriteArrayList<>();
    private boolean focusCycleRoot;
    private FocusTraversalPolicy focusTraversalPolicy;

    public Container() {
    }

    public int getComponentCount() {
        return children.size();
    }

    public Component getComponent(int n) {
        if (n < 0 || n >= children.size()) {
            throw new ArrayIndexOutOfBoundsException("No such child: " + n);
        }
        return children.get(n);
    }

    public Component[] getComponents() {
        return children.toArray(new Component[0]);
    }

    public Insets getInsets() {
        return new Insets(0, 0, 0, 0);
    }

    public Insets insets() {
        return getInsets();
    }

    public Component add(Component comp) {
        addImpl(comp, null, -1);
        return comp;
    }

    public Component add(String name, Component comp) {
        addImpl(comp, name, -1);
        return comp;
    }

    public Component add(Component comp, int index) {
        addImpl(comp, null, index);
        return comp;
    }

    public void add(Component comp, Object constraints) {
        addImpl(comp, constraints, -1);
    }

    public void add(Component comp, Object constraints, int index) {
        addImpl(comp, constraints, index);
    }

    protected void addImpl(Component comp, Object constraints, int index) {
        if (comp == null) {
            throw new NullPointerException();
        }
        for (Container c = this; c != null; c = c.parent) {
            if (c == comp) {
                throw new IllegalArgumentException("adding container's parent to itself");
            }
        }
        if (comp instanceof Window) {
            throw new IllegalArgumentException("adding a window to a container");
        }
        if (comp.parent != null) {
            comp.parent.remove(comp);
            if (index > children.size()) {
                throw new IllegalArgumentException("illegal component position");
            }
        }
        if (index > children.size() || (index < 0 && index != -1)) {
            throw new IllegalArgumentException("illegal component position");
        }
        if (index == -1) {
            children.add(comp);
        } else {
            children.add(index, comp);
        }
        comp.parent = this;
        invalidateIfValid();
        if (displayable && !comp.displayable) {
            comp.addNotify();
        }
        if (layoutMgr != null) {
            if (layoutMgr instanceof LayoutManager2 lm2) {
                lm2.addLayoutComponent(comp, constraints);
            } else if (constraints instanceof String s) {
                layoutMgr.addLayoutComponent(s, comp);
            } else if (constraints == null) {
                layoutMgr.addLayoutComponent(null, comp);
            }
        }
        comp.invalidate();
        if (!containerListeners.isEmpty()) {
            dispatchEvent(new ContainerEvent(this, ContainerEvent.COMPONENT_ADDED, comp));
        }
        Component.parentChanged(comp, comp, this);
        Display.repaint();
    }

    public void remove(int index) {
        Component comp = children.get(index);
        if (layoutMgr != null) {
            layoutMgr.removeLayoutComponent(comp);
        }
        if (comp.displayable) {
            comp.removeNotify();
        }
        children.remove(index);
        comp.parent = null;
        invalidateIfValid();
        if (!containerListeners.isEmpty()) {
            dispatchEvent(new ContainerEvent(this, ContainerEvent.COMPONENT_REMOVED, comp));
        }
        Component.parentChanged(comp, comp, this);
        Display.layoutLater();
        Display.repaint();
    }

    public void remove(Component comp) {
        int i = children.indexOf(comp);
        if (i >= 0) {
            remove(i);
        }
    }

    public void removeAll() {
        while (!children.isEmpty()) {
            remove(children.size() - 1);
        }
    }

    public boolean isAncestorOf(Component c) {
        for (Container p = c == null ? null : c.parent; p != null; p = p.parent) {
            if (p == this) {
                return true;
            }
        }
        return false;
    }

    public int getComponentZOrder(Component comp) {
        return children.indexOf(comp);
    }

    public void setComponentZOrder(Component comp, int index) {
        if (comp.parent != this) {
            add(comp, index);
            return;
        }
        children.remove(comp);
        children.add(Math.min(index, children.size()), comp);
        Display.repaint();
    }

    public LayoutManager getLayout() {
        return layoutMgr;
    }

    public void setLayout(LayoutManager mgr) {
        layoutMgr = mgr;
        invalidateIfValid();
    }

    @Override
    public void doLayout() {
        LayoutManager lm = layoutMgr;
        if (lm != null) {
            lm.layoutContainer(this);
        }
    }

    @Override
    public void invalidate() {
        LayoutManager lm = layoutMgr;
        if (lm instanceof LayoutManager2 lm2) {
            lm2.invalidateLayout(this);
        }
        super.invalidate();
    }

    @Override
    public void validate() {
        if (!valid) {
            validateTree();
        }
    }

    protected void validateTree() {
        if (!valid) {
            doLayout();
            for (Component comp : getComponents()) {
                if (comp instanceof Container c && !(comp instanceof Window) && !comp.valid) {
                    c.validateTree();
                } else {
                    comp.validate();
                }
            }
        }
        valid = true;
    }

    @Override
    public Dimension getPreferredSize() {
        if (prefSize != null) {
            return new Dimension(prefSize);
        }
        LayoutManager lm = layoutMgr;
        return lm != null ? lm.preferredLayoutSize(this) : super.getPreferredSize();
    }

    @Override
    public Dimension getMinimumSize() {
        if (minSize != null) {
            return new Dimension(minSize);
        }
        LayoutManager lm = layoutMgr;
        return lm != null ? lm.minimumLayoutSize(this) : super.getMinimumSize();
    }

    @Override
    public Dimension getMaximumSize() {
        if (maxSize != null) {
            return new Dimension(maxSize);
        }
        if (layoutMgr instanceof LayoutManager2 lm2) {
            return lm2.maximumLayoutSize(this);
        }
        return super.getMaximumSize();
    }

    @Override
    public float getAlignmentX() {
        if (layoutMgr instanceof LayoutManager2 lm2) {
            return lm2.getLayoutAlignmentX(this);
        }
        return super.getAlignmentX();
    }

    @Override
    public float getAlignmentY() {
        if (layoutMgr instanceof LayoutManager2 lm2) {
            return lm2.getLayoutAlignmentY(this);
        }
        return super.getAlignmentY();
    }

    /** Draws the children, the first one on top (as in AWT). */
    @Override
    public void paint(Graphics g) {
        paintChildrenOf(g);
    }

    protected void paintChildrenOf(Graphics g) {
        Rectangle clip = g.getClipBounds();
        for (int i = children.size() - 1; i >= 0; i--) {
            Component c = children.get(i);
            if (!c.visible || c.width <= 0 || c.height <= 0) {
                continue;
            }
            if (clip != null && !clip.intersects(c.x, c.y, c.width, c.height)) {
                continue;
            }
            Graphics cg = g.create(c.x, c.y, c.width, c.height);
            try {
                c.paint(cg);
            } finally {
                cg.dispose();
            }
        }
    }

    @Override
    public void update(Graphics g) {
        paint(g);
    }

    public void paintComponents(Graphics g) {
        paintChildrenOf(g);
    }

    @Override
    public Component getComponentAt(int x, int y) {
        if (!contains(x, y)) {
            return null;
        }
        for (Component c : children) {
            if (c.visible && c.contains(x - c.x, y - c.y)) {
                return c;
            }
        }
        return this;
    }

    public Component findComponentAt(int x, int y) {
        if (!(contains(x, y) && visible)) {
            return null;
        }
        for (Component c : children) {
            if (!c.visible) {
                continue;
            }
            if (c instanceof Container k) {
                Component deeper = k.findComponentAt(x - c.x, y - c.y);
                if (deeper != null) {
                    return deeper;
                }
            } else if (c.contains(x - c.x, y - c.y)) {
                return c;
            }
        }
        return this;
    }

    public Component findComponentAt(Point p) {
        return findComponentAt(p.x, p.y);
    }

    /** The control a touch at (x, y) goes to: the deepest one there that listens to the mouse, as in Swing. */
    Component mouseTarget(int x, int y) {
        for (Component c : children) {
            if (c == null || !c.visible || !c.contains(x - c.x, y - c.y)) {
                continue;
            }
            if (c instanceof Container k) {
                Component deeper = k.mouseTarget(x - c.x, y - c.y);
                if (deeper != null) {
                    return deeper;
                }
            } else if (c.wantsMouse()) {
                return c;
            }
        }
        return contains(x, y) && wantsMouse() ? this : null;
    }

    @Override
    public void addNotify() {
        super.addNotify();
        for (Component c : getComponents()) {
            if (!c.displayable) {
                c.addNotify();
            }
        }
    }

    @Override
    public void removeNotify() {
        for (Component c : getComponents()) {
            if (c.displayable) {
                c.removeNotify();
            }
        }
        super.removeNotify();
    }

    @Override
    public void applyComponentOrientation(ComponentOrientation o) {
        super.applyComponentOrientation(o);
        for (Component c : getComponents()) {
            c.applyComponentOrientation(o);
        }
    }

    public void addContainerListener(ContainerListener l) {
        if (l != null) {
            containerListeners.add(l);
        }
    }

    public void removeContainerListener(ContainerListener l) {
        containerListeners.remove(l);
    }

    public ContainerListener[] getContainerListeners() {
        return containerListeners.toArray(new ContainerListener[0]);
    }

    @Override
    protected void processEvent(AWTEvent e) {
        if (e instanceof ContainerEvent ce) {
            for (ContainerListener l : containerListeners) {
                if (ce.getID() == ContainerEvent.COMPONENT_ADDED) {
                    l.componentAdded(ce);
                } else {
                    l.componentRemoved(ce);
                }
            }
            return;
        }
        super.processEvent(e);
    }

    public boolean isFocusCycleRoot() {
        return focusCycleRoot;
    }

    public void setFocusCycleRoot(boolean focusCycleRoot) {
        this.focusCycleRoot = focusCycleRoot;
    }

    public void setFocusTraversalPolicy(FocusTraversalPolicy policy) {
        focusTraversalPolicy = policy;
    }

    public FocusTraversalPolicy getFocusTraversalPolicy() {
        return focusTraversalPolicy;
    }

    public boolean isFocusTraversalPolicySet() {
        return focusTraversalPolicy != null;
    }

    public void setFocusTraversalPolicyProvider(boolean provider) {
    }

    public void transferFocusDownCycle() {
    }

    @Override
    protected boolean takesFocus() {
        return false;
    }

    @Override
    public void list(java.io.PrintStream out, int indent) {
        super.list(out, indent);
        for (Component c : getComponents()) {
            c.list(out, indent + 1);
        }
    }
}
