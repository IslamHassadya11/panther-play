package swing;

import awt.Component;
import awt.Container;
import awt.Dimension;
import awt.Insets;
import awt.LayoutManager;
import awt.Point;
import awt.Rectangle;
import swing.border.Border;

/** Stands in for javax.swing.JScrollPane on Android. */
public class JScrollPane extends JComponent implements ScrollPaneConstants {
    private Border viewportBorder;
    protected int verticalScrollBarPolicy = VERTICAL_SCROLLBAR_AS_NEEDED;
    protected int horizontalScrollBarPolicy = HORIZONTAL_SCROLLBAR_AS_NEEDED;
    protected JViewport viewport;
    protected JScrollBar verticalScrollBar;
    protected JScrollBar horizontalScrollBar;
    protected JViewport rowHeader;
    protected JViewport columnHeader;
    protected Component lowerLeft;
    protected Component lowerRight;
    protected Component upperLeft;
    protected Component upperRight;
    private boolean wheelScrollState = true;
    private boolean syncing;

    public JScrollPane(Component view, int vsbPolicy, int hsbPolicy) {
        setLayout(new ScrollPaneLayout.UIResource());
        setVerticalScrollBarPolicy(vsbPolicy);
        setHorizontalScrollBarPolicy(hsbPolicy);
        setViewport(createViewport());
        setVerticalScrollBar(createVerticalScrollBar());
        setHorizontalScrollBar(createHorizontalScrollBar());
        if (view != null) {
            setViewportView(view);
        }
        setOpaque(true);
        updateUI();
        if (!this.getComponentOrientation().isLeftToRight()) {
            viewport.setViewPosition(new Point(Integer.MAX_VALUE, 0));
        }
        // Java's scroll pane listens to the mouse wheel, so a touch on its empty part goes to it.
        addMouseWheelListener(e -> {
            if (!isWheelScrollingEnabled()) {
                return;
            }
            JScrollBar bar = getVerticalScrollBar();
            bar.setValue(bar.getValue() + e.getUnitsToScroll() * bar.getUnitIncrement());
        });
    }

    public JScrollPane(Component view) {
        this(view, VERTICAL_SCROLLBAR_AS_NEEDED, HORIZONTAL_SCROLLBAR_AS_NEEDED);
    }

    public JScrollPane(int vsbPolicy, int hsbPolicy) {
        this(null, vsbPolicy, hsbPolicy);
    }

    public JScrollPane() {
        this(null, VERTICAL_SCROLLBAR_AS_NEEDED, HORIZONTAL_SCROLLBAR_AS_NEEDED);
    }

    @Override
    public void updateUI() {
        LookAndFeel.installColorsAndFont(this, "ScrollPane.background", "ScrollPane.foreground", "ScrollPane.font");
        if (getBorder() == null || getBorder() instanceof swing.plaf.UIResource) {
            setBorder(new ScrollBorder());
        }
    }

    /** The border of Java's standard scroll pane. */
    private static final class ScrollBorder extends swing.border.AbstractBorder implements swing.plaf.UIResource {
        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            insets.set(1, 1, 2, 2);
            return insets;
        }

        @Override
        public void paintBorder(Component c, awt.Graphics g, int x, int y, int w, int h) {
            g.translate(x, y);
            g.setColor(new awt.Color(0x7A8A99));
            g.drawRect(0, 0, w - 2, h - 2);
            g.setColor(awt.Color.WHITE);
            g.drawLine(w - 1, 1, w - 1, h - 1);
            g.drawLine(1, h - 1, w - 1, h - 1);
            g.translate(-x, -y);
        }
    }

    @Override
    public String getUIClassID() {
        return "ScrollPaneUI";
    }

    @Override
    public void setLayout(LayoutManager layout) {
        if (layout instanceof ScrollPaneLayout spl) {
            super.setLayout(layout);
            spl.syncWithScrollPane(this);
        } else if (layout == null) {
            super.setLayout(layout);
        } else {
            throw new ClassCastException("layout of JScrollPane must be a ScrollPaneLayout");
        }
    }

    @Override
    public boolean isValidateRoot() {
        return true;
    }

    public int getVerticalScrollBarPolicy() {
        return verticalScrollBarPolicy;
    }

    public void setVerticalScrollBarPolicy(int policy) {
        int old = verticalScrollBarPolicy;
        verticalScrollBarPolicy = policy;
        firePropertyChange("verticalScrollBarPolicy", old, policy);
        revalidate();
        repaint();
    }

    public int getHorizontalScrollBarPolicy() {
        return horizontalScrollBarPolicy;
    }

    public void setHorizontalScrollBarPolicy(int policy) {
        int old = horizontalScrollBarPolicy;
        horizontalScrollBarPolicy = policy;
        firePropertyChange("horizontalScrollBarPolicy", old, policy);
        revalidate();
        repaint();
    }

    public Border getViewportBorder() {
        return viewportBorder;
    }

    public void setViewportBorder(Border viewportBorder) {
        Border old = this.viewportBorder;
        this.viewportBorder = viewportBorder;
        firePropertyChange("viewportBorder", old, viewportBorder);
    }

    public Rectangle getViewportBorderBounds() {
        Rectangle borderR = new Rectangle(getSize());
        Insets insets = getInsets();
        borderR.x = insets.left;
        borderR.y = insets.top;
        borderR.width -= insets.left + insets.right;
        borderR.height -= insets.top + insets.bottom;
        return borderR;
    }

    /** Stands in for javax.swing.JScrollPane.ScrollBar on Android: steps by the view's own increments. */
    protected class ScrollBar extends JScrollBar implements swing.plaf.UIResource {
        private boolean unitIncrementSet;
        private boolean blockIncrementSet;

        public ScrollBar(int orientation) {
            super(orientation);
        }

        @Override
        public void setUnitIncrement(int unitIncrement) {
            unitIncrementSet = true;
            super.setUnitIncrement(unitIncrement);
        }

        @Override
        public int getUnitIncrement(int direction) {
            JViewport vp = getViewport();
            if (!unitIncrementSet && (vp != null) && (vp.getView() instanceof Scrollable view)) {
                Rectangle vr = vp.getViewRect();
                return view.getScrollableUnitIncrement(vr, getOrientation(), direction);
            }
            return super.getUnitIncrement(direction);
        }

        @Override
        public void setBlockIncrement(int blockIncrement) {
            blockIncrementSet = true;
            super.setBlockIncrement(blockIncrement);
        }

        @Override
        public int getBlockIncrement(int direction) {
            JViewport vp = getViewport();
            if (blockIncrementSet || vp == null) {
                return super.getBlockIncrement(direction);
            } else if (vp.getView() instanceof Scrollable view) {
                Rectangle vr = vp.getViewRect();
                return view.getScrollableBlockIncrement(vr, getOrientation(), direction);
            } else if (getOrientation() == VERTICAL) {
                return vp.getExtentSize().height;
            }
            return vp.getExtentSize().width;
        }
    }

    public JScrollBar createHorizontalScrollBar() {
        return new ScrollBar(JScrollBar.HORIZONTAL);
    }

    public JScrollBar getHorizontalScrollBar() {
        return horizontalScrollBar;
    }

    public void setHorizontalScrollBar(JScrollBar horizontalScrollBar) {
        JScrollBar old = getHorizontalScrollBar();
        if (old != null) {
            remove(old);
        }
        this.horizontalScrollBar = horizontalScrollBar;
        if (horizontalScrollBar != null) {
            add(horizontalScrollBar, HORIZONTAL_SCROLLBAR);
            horizontalScrollBar.getModel().addChangeListener(e -> scrollBarMoved());
        }
        revalidate();
        repaint();
    }

    public JScrollBar createVerticalScrollBar() {
        return new ScrollBar(JScrollBar.VERTICAL);
    }

    public JScrollBar getVerticalScrollBar() {
        return verticalScrollBar;
    }

    public void setVerticalScrollBar(JScrollBar verticalScrollBar) {
        JScrollBar old = getVerticalScrollBar();
        if (old != null) {
            remove(old);
        }
        this.verticalScrollBar = verticalScrollBar;
        if (verticalScrollBar != null) {
            add(verticalScrollBar, VERTICAL_SCROLLBAR);
            verticalScrollBar.getModel().addChangeListener(e -> scrollBarMoved());
        }
        revalidate();
        repaint();
    }

    protected JViewport createViewport() {
        return new JViewport();
    }

    public JViewport getViewport() {
        return viewport;
    }

    public void setViewport(JViewport viewport) {
        JViewport old = getViewport();
        if (old != null) {
            remove(old);
        }
        this.viewport = viewport;
        if (viewport != null) {
            add(viewport, VIEWPORT);
            viewport.addChangeListener(e -> viewportChanged());
        }
        revalidate();
        repaint();
    }

    public void setViewportView(Component view) {
        if (getViewport() == null) {
            setViewport(createViewport());
        }
        getViewport().setView(view);
    }

    public JViewport getRowHeader() {
        return rowHeader;
    }

    public void setRowHeader(JViewport rowHeader) {
        if (this.rowHeader != null) {
            remove(this.rowHeader);
        }
        this.rowHeader = rowHeader;
        if (rowHeader != null) {
            add(rowHeader, ROW_HEADER);
        }
        revalidate();
    }

    public void setRowHeaderView(Component view) {
        if (getRowHeader() == null) {
            setRowHeader(createViewport());
        }
        getRowHeader().setView(view);
    }

    public JViewport getColumnHeader() {
        return columnHeader;
    }

    public void setColumnHeader(JViewport columnHeader) {
        if (this.columnHeader != null) {
            remove(this.columnHeader);
        }
        this.columnHeader = columnHeader;
        if (columnHeader != null) {
            add(columnHeader, COLUMN_HEADER);
        }
        revalidate();
    }

    public void setColumnHeaderView(Component view) {
        if (getColumnHeader() == null) {
            setColumnHeader(createViewport());
        }
        getColumnHeader().setView(view);
    }

    public Component getCorner(String key) {
        boolean isLeftToRight = getComponentOrientation().isLeftToRight();
        if (key.equals(LOWER_LEADING_CORNER)) {
            key = isLeftToRight ? LOWER_LEFT_CORNER : LOWER_RIGHT_CORNER;
        } else if (key.equals(LOWER_TRAILING_CORNER)) {
            key = isLeftToRight ? LOWER_RIGHT_CORNER : LOWER_LEFT_CORNER;
        } else if (key.equals(UPPER_LEADING_CORNER)) {
            key = isLeftToRight ? UPPER_LEFT_CORNER : UPPER_RIGHT_CORNER;
        } else if (key.equals(UPPER_TRAILING_CORNER)) {
            key = isLeftToRight ? UPPER_RIGHT_CORNER : UPPER_LEFT_CORNER;
        }
        return switch (key) {
            case LOWER_LEFT_CORNER -> lowerLeft;
            case LOWER_RIGHT_CORNER -> lowerRight;
            case UPPER_LEFT_CORNER -> upperLeft;
            case UPPER_RIGHT_CORNER -> upperRight;
            default -> null;
        };
    }

    public void setCorner(String key, Component corner) {
        boolean isLeftToRight = getComponentOrientation().isLeftToRight();
        if (key.equals(LOWER_LEADING_CORNER)) {
            key = isLeftToRight ? LOWER_LEFT_CORNER : LOWER_RIGHT_CORNER;
        } else if (key.equals(LOWER_TRAILING_CORNER)) {
            key = isLeftToRight ? LOWER_RIGHT_CORNER : LOWER_LEFT_CORNER;
        } else if (key.equals(UPPER_LEADING_CORNER)) {
            key = isLeftToRight ? UPPER_LEFT_CORNER : UPPER_RIGHT_CORNER;
        } else if (key.equals(UPPER_TRAILING_CORNER)) {
            key = isLeftToRight ? UPPER_RIGHT_CORNER : UPPER_LEFT_CORNER;
        }
        Component old = getCorner(key);
        if (old != null) {
            remove(old);
        }
        switch (key) {
            case LOWER_LEFT_CORNER -> lowerLeft = corner;
            case LOWER_RIGHT_CORNER -> lowerRight = corner;
            case UPPER_LEFT_CORNER -> upperLeft = corner;
            case UPPER_RIGHT_CORNER -> upperRight = corner;
            default -> throw new IllegalArgumentException("invalid corner key");
        }
        if (corner != null) {
            add(corner, key);
        }
        revalidate();
        repaint();
    }

    public void setWheelScrollingEnabled(boolean handleWheel) {
        wheelScrollState = handleWheel;
    }

    public boolean isWheelScrollingEnabled() {
        return wheelScrollState;
    }

    @Override
    public boolean isOptimizedDrawingEnabled() {
        return true;
    }

    /** The scroll bars follow the view's place (as Swing's scroll pane look does). */
    private void viewportChanged() {
        if (syncing || viewport == null) {
            return;
        }
        syncing = true;
        try {
            Component view = viewport.getView();
            Dimension extent = viewport.getExtentSize();
            Dimension size = view == null ? new Dimension() : view.getSize();
            Point pos = viewport.getViewPosition();
            if (verticalScrollBar != null) {
                int max = Math.max(size.height, extent.height);
                int value = Math.max(0, Math.min(pos.y, max - extent.height));
                verticalScrollBar.setValues(value, extent.height, 0, max);
            }
            if (horizontalScrollBar != null) {
                int max = Math.max(size.width, extent.width);
                int value = Math.max(0, Math.min(pos.x, max - extent.width));
                horizontalScrollBar.setValues(value, extent.width, 0, max);
            }
            if (columnHeader != null) {
                Point p = columnHeader.getViewPosition();
                if (p.x != pos.x) {
                    columnHeader.setViewPosition(new Point(pos.x, p.y));
                }
            }
            if (rowHeader != null) {
                Point p = rowHeader.getViewPosition();
                if (p.y != pos.y) {
                    rowHeader.setViewPosition(new Point(p.x, pos.y));
                }
            }
        } finally {
            syncing = false;
        }
    }

    /** The view follows its scroll bars. */
    private void scrollBarMoved() {
        if (syncing || viewport == null) {
            return;
        }
        syncing = true;
        try {
            Point p = viewport.getViewPosition();
            if (verticalScrollBar != null) {
                p.y = verticalScrollBar.getValue();
            }
            if (horizontalScrollBar != null) {
                p.x = horizontalScrollBar.getValue();
            }
            viewport.setViewPosition(p);
            if (columnHeader != null) {
                Point cp = columnHeader.getViewPosition();
                columnHeader.setViewPosition(new Point(p.x, cp.y));
            }
            if (rowHeader != null) {
                Point rp = rowHeader.getViewPosition();
                rowHeader.setViewPosition(new Point(rp.x, p.y));
            }
        } finally {
            syncing = false;
        }
    }

    @Override
    public void setComponentOrientation(awt.ComponentOrientation co) {
        super.setComponentOrientation(co);
        if (verticalScrollBar != null) {
            verticalScrollBar.setComponentOrientation(co);
        }
        if (horizontalScrollBar != null) {
            horizontalScrollBar.setComponentOrientation(co);
        }
    }
}
