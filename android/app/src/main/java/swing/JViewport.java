package swing;

import awt.Component;
import awt.Container;
import awt.Dimension;
import awt.Graphics;
import awt.Insets;
import awt.LayoutManager;
import awt.Point;
import awt.Rectangle;
import swing.event.ChangeEvent;
import swing.event.ChangeListener;

import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.JViewport on Android: the visible part of a view; a finger drags it. */
public class JViewport extends JComponent {
    public static final int BLIT_SCROLL_MODE = 1;
    public static final int BACKINGSTORE_SCROLL_MODE = 2;
    public static final int SIMPLE_SCROLL_MODE = 0;
    protected boolean isViewSizeSet;
    protected Point lastPaintPosition;
    private int scrollMode = BLIT_SCROLL_MODE;
    private final CopyOnWriteArrayList<ChangeListener> changeListeners = new CopyOnWriteArrayList<>();

    static {
        awt.Display.setScroller(new TouchScroller());
    }

    public JViewport() {
        super();
        setLayout(createLayoutManager());
        setOpaque(true);
        updateUI();
    }

    @Override
    public void updateUI() {
        LookAndFeel.installColorsAndFont(this, "Viewport.background", "Viewport.foreground", "Viewport.font");
    }

    @Override
    public String getUIClassID() {
        return "ViewportUI";
    }

    protected LayoutManager createLayoutManager() {
        return new ViewportLayout();
    }

    @Override
    protected void addImpl(Component child, Object constraints, int index) {
        setView(child);
    }

    @Override
    public void remove(Component child) {
        child.removeComponentListener(viewListener);
        super.remove(child);
    }

    private final awt.event.ComponentAdapter viewListener = new awt.event.ComponentAdapter() {
        @Override
        public void componentResized(awt.event.ComponentEvent e) {
            fireStateChanged();
            revalidate();
        }
    };

    public Component getView() {
        return getComponentCount() > 0 ? getComponent(0) : null;
    }

    public void setView(Component view) {
        int n = getComponentCount();
        for (int i = n - 1; i >= 0; i--) {
            remove(getComponent(i));
        }
        isViewSizeSet = false;
        if (view != null) {
            super.addImpl(view, null, -1);
            view.addComponentListener(viewListener);
        }
        revalidate();
        repaint();
    }

    public Dimension getViewSize() {
        Component view = getView();
        if (view == null) {
            return new Dimension(0, 0);
        } else if (isViewSizeSet) {
            return view.getSize();
        }
        return view.getPreferredSize();
    }

    public void setViewSize(Dimension newSize) {
        Component view = getView();
        if (view != null) {
            Dimension oldSize = view.getSize();
            if (!newSize.equals(oldSize)) {
                isViewSizeSet = false;
                view.setSize(newSize);
                isViewSizeSet = true;
                fireStateChanged();
            }
        }
    }

    public Point getViewPosition() {
        Component view = getView();
        if (view != null) {
            Point p = view.getLocation();
            p.x = -p.x;
            p.y = -p.y;
            return p;
        }
        return new Point(0, 0);
    }

    public void setViewPosition(Point p) {
        Component view = getView();
        if (view == null) {
            return;
        }
        int oldX, oldY, x = p.x, y = p.y;
        Rectangle r = view.getBounds();
        oldX = r.x;
        oldY = r.y;
        int newX = -x;
        int newY = -y;
        if ((oldX != newX) || (oldY != newY)) {
            view.setLocation(newX, newY);
            fireStateChanged();
        }
    }

    public Rectangle getViewRect() {
        return new Rectangle(getViewPosition(), getExtentSize());
    }

    public Dimension getExtentSize() {
        return getSize();
    }

    public void setExtentSize(Dimension newExtent) {
        Dimension oldExtent = getExtentSize();
        if (!newExtent.equals(oldExtent)) {
            setSize(newExtent);
            fireStateChanged();
        }
    }

    public Dimension toViewCoordinates(Dimension size) {
        return new Dimension(size);
    }

    public Point toViewCoordinates(Point p) {
        return new Point(p);
    }

    @Override
    public void scrollRectToVisible(Rectangle contentRect) {
        Component view = getView();
        if (view == null) {
            return;
        }
        Point pos = getViewPosition();
        Dimension extent = getExtentSize();
        Dimension size = view.getSize();
        int x = pos.x;
        int y = pos.y;
        if (contentRect.x < x) {
            x = contentRect.x;
        } else if (contentRect.x + contentRect.width > x + extent.width) {
            x = Math.min(contentRect.x, contentRect.x + contentRect.width - extent.width);
        }
        if (contentRect.y < y) {
            y = contentRect.y;
        } else if (contentRect.y + contentRect.height > y + extent.height) {
            y = Math.min(contentRect.y, contentRect.y + contentRect.height - extent.height);
        }
        x = Math.max(0, Math.min(x, size.width - extent.width));
        y = Math.max(0, Math.min(y, size.height - extent.height));
        setViewPosition(new Point(x, y));
    }

    @Override
    boolean scrollToVisibleHere() {
        return true;
    }

    public void setScrollMode(int mode) {
        scrollMode = mode;
    }

    public int getScrollMode() {
        return scrollMode;
    }

    public void addChangeListener(ChangeListener l) {
        if (l != null) {
            changeListeners.add(l);
        }
    }

    public void removeChangeListener(ChangeListener l) {
        changeListeners.remove(l);
    }

    public ChangeListener[] getChangeListeners() {
        return changeListeners.toArray(new ChangeListener[0]);
    }

    protected void fireStateChanged() {
        ChangeEvent e = new ChangeEvent(this);
        for (ChangeListener l : changeListeners) {
            l.stateChanged(e);
        }
    }

    @Override
    public void setBounds(int x, int y, int w, int h) {
        Dimension oldSize = getSize();
        super.setBounds(x, y, w, h);
        if (oldSize.width != w || oldSize.height != h) {
            fireStateChanged();
        }
    }

    @Override
    public final Insets getInsets() {
        return new Insets(0, 0, 0, 0);
    }

    @Override
    public final void setBorder(swing.border.Border border) {
        if (border != null) {
            throw new IllegalArgumentException("JViewport.setBorder() not supported");
        }
    }

    @Override
    public boolean isOptimizedDrawingEnabled() {
        return false;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (isOpaque()) {
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }

    @Override
    public void paint(Graphics g) {
        super.paint(g);
    }

    /** Stands in for javax.swing.ViewportLayout on Android (the same arithmetic as Java). */
    public static class ViewportLayout implements LayoutManager, java.io.Serializable {
        @Override
        public void addLayoutComponent(String name, Component c) {
        }

        @Override
        public void removeLayoutComponent(Component c) {
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            Component view = ((JViewport) parent).getView();
            if (view == null) {
                return new Dimension(0, 0);
            } else if (view instanceof Scrollable s) {
                return s.getPreferredScrollableViewportSize();
            }
            return view.getPreferredSize();
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return new Dimension(4, 4);
        }

        @Override
        public void layoutContainer(Container parent) {
            JViewport vp = (JViewport) parent;
            Component view = vp.getView();
            Scrollable scrollableView = null;
            if (view == null) {
                return;
            } else if (view instanceof Scrollable s) {
                scrollableView = s;
            }
            Dimension viewPrefSize = view.getPreferredSize();
            Dimension vpSize = vp.getSize();
            Dimension extentSize = vp.toViewCoordinates(vpSize);
            Dimension viewSize = new Dimension(viewPrefSize);
            if (scrollableView != null) {
                if (scrollableView.getScrollableTracksViewportWidth()) {
                    viewSize.width = vpSize.width;
                }
                if (scrollableView.getScrollableTracksViewportHeight()) {
                    viewSize.height = vpSize.height;
                }
            }
            Point viewPosition = vp.getViewPosition();
            if (scrollableView == null || vp.getParent() == null
                    || vp.getParent().getComponentOrientation().isLeftToRight()) {
                if ((viewPosition.x + extentSize.width) > viewSize.width) {
                    viewPosition.x = Math.max(0, viewSize.width - extentSize.width);
                }
            } else {
                if (extentSize.width > viewSize.width) {
                    viewPosition.x = viewSize.width - extentSize.width;
                } else {
                    viewPosition.x = Math.max(0, Math.min(viewSize.width - extentSize.width, viewPosition.x));
                }
            }
            if ((viewPosition.y + extentSize.height) > viewSize.height) {
                viewPosition.y = Math.max(0, viewSize.height - extentSize.height);
            }
            if (scrollableView == null) {
                if ((viewPosition.x == 0) && (vpSize.width > viewPrefSize.width)) {
                    viewSize.width = vpSize.width;
                }
                if ((viewPosition.y == 0) && (vpSize.height > viewPrefSize.height)) {
                    viewSize.height = vpSize.height;
                }
            }
            vp.setViewPosition(viewPosition);
            vp.setViewSize(viewSize);
        }
    }

    /** Scrolling a view with a finger, and its glide after a flick. */
    static final class TouchScroller implements awt.Display.Scroller {
        private Timer fling;
        private boolean vertical;

        private static boolean canScroll(JViewport vp, boolean vertical) {
            Component view = vp.getView();
            if (view == null || !vp.isShowing()) {
                return false;
            }
            Dimension extent = vp.getExtentSize();
            Dimension size = view.getSize();
            return vertical ? size.height > extent.height : size.width > extent.width;
        }

        @Override
        public Component scrollerFor(Component target, int dx, int dy) {
            vertical = Math.abs(dy) >= Math.abs(dx);
            Component c = target;
            if (c instanceof JScrollPane sp && canScroll(sp.getViewport(), vertical)) {
                return sp.getViewport();
            }
            for (; c != null; c = c.getParent()) {
                if (c instanceof JViewport vp && canScroll(vp, vertical)) {
                    return vp;
                }
                if (c instanceof JScrollBar && c.getParent() instanceof JScrollPane sp && canScroll(sp.getViewport(), vertical)) {
                    return sp.getViewport();
                }
            }
            return null;
        }

        @Override
        public void scrollBy(Component scroller, int dx, int dy) {
            JViewport vp = (JViewport) scroller;
            Component view = vp.getView();
            if (view == null) {
                return;
            }
            Point p = vp.getViewPosition();
            Dimension extent = vp.getExtentSize();
            Dimension size = view.getSize();
            if (vertical) {
                p.y = Math.max(0, Math.min(size.height - extent.height, p.y + dy));
            } else {
                boolean ltr = vp.getParent() == null || vp.getParent().getComponentOrientation().isLeftToRight();
                p.x = Math.max(0, Math.min(size.width - extent.width, p.x + dx));
            }
            vp.setViewPosition(p);
        }

        @Override
        public void fling(Component scroller, float vx, float vy) {
            stop();
            float[] v = {vertical ? 0 : vx, vertical ? vy : 0};
            float[] rest = {0, 0};
            if (Math.hypot(v[0], v[1]) < 120) {
                return;
            }
            long[] last = {System.nanoTime()};
            fling = new Timer(16, e -> {
                long now = System.nanoTime();
                float dt = (now - last[0]) / 1e9f;
                last[0] = now;
                rest[0] += v[0] * dt;
                rest[1] += v[1] * dt;
                int mx = (int) rest[0];
                int my = (int) rest[1];
                rest[0] -= mx;
                rest[1] -= my;
                Point before = ((JViewport) scroller).getViewPosition();
                scrollBy(scroller, mx, my);
                Point after = ((JViewport) scroller).getViewPosition();
                float decay = (float) Math.pow(0.04, dt);
                v[0] *= decay;
                v[1] *= decay;
                boolean stuck = before.equals(after) && (mx != 0 || my != 0);
                if (Math.hypot(v[0], v[1]) < 30 || stuck) {
                    stop();
                }
            });
            fling.start();
        }

        @Override
        public void stop() {
            if (fling != null) {
                fling.stop();
                fling = null;
            }
        }
    }
}
