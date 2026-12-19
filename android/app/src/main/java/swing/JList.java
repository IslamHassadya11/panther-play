package swing;

import awt.Color;
import awt.Component;
import awt.Dimension;
import awt.Graphics;
import awt.Insets;
import awt.Point;
import awt.Rectangle;
import awt.event.MouseAdapter;
import awt.event.MouseEvent;
import swing.event.ListDataEvent;
import swing.event.ListDataListener;
import swing.event.ListSelectionListener;

import java.util.List;
import java.util.Vector;

/** Stands in for javax.swing.JList on Android: rows drawn with a renderer, a touch selects one. */
public class JList<E> extends JComponent implements Scrollable {
    public static final int VERTICAL = 0;
    public static final int VERTICAL_WRAP = 1;
    public static final int HORIZONTAL_WRAP = 2;
    private int fixedCellWidth = -1;
    private int fixedCellHeight = -1;
    private int horizontalScrollIncrement = -1;
    private int visibleRowCount = 8;
    private Color selectionForeground;
    private Color selectionBackground;
    private ListSelectionModel selectionModel;
    private ListModel<E> dataModel;
    private ListCellRenderer<? super E> cellRenderer;
    private int layoutOrientation = VERTICAL;
    private E prototypeCellValue;
    private final CellRendererPane rendererPane = new CellRendererPane();
    private final ListDataListener dataListener = new ListDataListener() {
        @Override
        public void intervalAdded(ListDataEvent e) {
            revalidate();
            repaint();
        }

        @Override
        public void intervalRemoved(ListDataEvent e) {
            getSelectionModel().removeIndexInterval(e.getIndex0(), e.getIndex1());
            revalidate();
            repaint();
        }

        @Override
        public void contentsChanged(ListDataEvent e) {
            revalidate();
            repaint();
        }
    };

    public JList(ListModel<E> dataModel) {
        if (dataModel == null) {
            throw new IllegalArgumentException("dataModel must be non null");
        }
        this.dataModel = dataModel;
        dataModel.addListDataListener(dataListener);
        selectionModel = new DefaultListSelectionModel();
        selectionModel.addListSelectionListener(e -> repaint());
        setAutoscrolls(true);
        setOpaque(true);
        add(rendererPane);
        updateUI();
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled()) {
                    return;
                }
                int row = locationToIndex(e.getPoint());
                if (row >= 0) {
                    Rectangle r = getCellBounds(row, row);
                    if (r != null && r.contains(e.getPoint())) {
                        getSelectionModel().setValueIsAdjusting(true);
                        setSelectedIndex(row);
                    }
                }
                if (isRequestFocusEnabled()) {
                    requestFocusInWindow();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                getSelectionModel().setValueIsAdjusting(false);
            }
        });
    }

    @SuppressWarnings("unchecked")
    public JList(E[] listData) {
        this(new AbstractListModel<E>() {
            @Override
            public int getSize() {
                return listData.length;
            }

            @Override
            public E getElementAt(int i) {
                return listData[i];
            }
        });
    }

    public JList(Vector<? extends E> listData) {
        this(new AbstractListModel<E>() {
            @Override
            public int getSize() {
                return listData.size();
            }

            @Override
            public E getElementAt(int i) {
                return listData.elementAt(i);
            }
        });
    }

    public JList() {
        this(new AbstractListModel<E>() {
            @Override
            public int getSize() {
                return 0;
            }

            @Override
            public E getElementAt(int i) {
                throw new IndexOutOfBoundsException("No Data Model");
            }
        });
    }

    @Override
    public void updateUI() {
        LookAndFeel.installColorsAndFont(this, "List.background", "List.foreground", "List.font");
        if (selectionBackground == null || selectionBackground instanceof swing.plaf.UIResource) {
            selectionBackground = UIManager.getColor("List.selectionBackground");
        }
        if (selectionForeground == null || selectionForeground instanceof swing.plaf.UIResource) {
            selectionForeground = UIManager.getColor("List.selectionForeground");
        }
        if (cellRenderer == null || cellRenderer instanceof swing.plaf.UIResource) {
            cellRenderer = new DefaultListCellRenderer.UIResource();
        }
    }

    @Override
    public String getUIClassID() {
        return "ListUI";
    }

    @Override
    protected boolean takesFocus() {
        return true;
    }

    public E getPrototypeCellValue() {
        return prototypeCellValue;
    }

    public void setPrototypeCellValue(E prototypeCellValue) {
        this.prototypeCellValue = prototypeCellValue;
        revalidate();
    }

    public int getFixedCellWidth() {
        return fixedCellWidth;
    }

    public void setFixedCellWidth(int width) {
        fixedCellWidth = width;
        revalidate();
        repaint();
    }

    public int getFixedCellHeight() {
        return fixedCellHeight;
    }

    public void setFixedCellHeight(int height) {
        fixedCellHeight = height;
        revalidate();
        repaint();
    }

    public ListCellRenderer<? super E> getCellRenderer() {
        return cellRenderer;
    }

    public void setCellRenderer(ListCellRenderer<? super E> cellRenderer) {
        ListCellRenderer<? super E> old = this.cellRenderer;
        this.cellRenderer = cellRenderer;
        firePropertyChange("cellRenderer", old, cellRenderer);
        revalidate();
        repaint();
    }

    public Color getSelectionForeground() {
        return selectionForeground;
    }

    public void setSelectionForeground(Color selectionForeground) {
        this.selectionForeground = selectionForeground;
        repaint();
    }

    public Color getSelectionBackground() {
        return selectionBackground;
    }

    public void setSelectionBackground(Color selectionBackground) {
        this.selectionBackground = selectionBackground;
        repaint();
    }

    public int getVisibleRowCount() {
        return visibleRowCount;
    }

    public void setVisibleRowCount(int visibleRowCount) {
        this.visibleRowCount = Math.max(0, visibleRowCount);
        revalidate();
    }

    public int getLayoutOrientation() {
        return layoutOrientation;
    }

    public void setLayoutOrientation(int layoutOrientation) {
        this.layoutOrientation = layoutOrientation;
        revalidate();
    }

    public ListModel<E> getModel() {
        return dataModel;
    }

    public void setModel(ListModel<E> model) {
        if (model == null) {
            throw new IllegalArgumentException("model must be non null");
        }
        ListModel<E> old = dataModel;
        old.removeListDataListener(dataListener);
        dataModel = model;
        model.addListDataListener(dataListener);
        firePropertyChange("model", old, model);
        clearSelection();
        revalidate();
        repaint();
    }

    public void setListData(E[] listData) {
        setModel(new AbstractListModel<E>() {
            @Override
            public int getSize() {
                return listData.length;
            }

            @Override
            public E getElementAt(int i) {
                return listData[i];
            }
        });
    }

    public void setListData(Vector<? extends E> listData) {
        setModel(new AbstractListModel<E>() {
            @Override
            public int getSize() {
                return listData.size();
            }

            @Override
            public E getElementAt(int i) {
                return listData.elementAt(i);
            }
        });
    }

    public ListSelectionModel getSelectionModel() {
        return selectionModel;
    }

    public void setSelectionModel(ListSelectionModel selectionModel) {
        this.selectionModel = selectionModel;
        repaint();
    }

    public void setSelectionMode(int selectionMode) {
        getSelectionModel().setSelectionMode(selectionMode);
    }

    public int getSelectionMode() {
        return getSelectionModel().getSelectionMode();
    }

    public void addListSelectionListener(ListSelectionListener listener) {
        getSelectionModel().addListSelectionListener(e -> listener.valueChanged(
                new swing.event.ListSelectionEvent(JList.this, e.getFirstIndex(), e.getLastIndex(), e.getValueIsAdjusting())));
    }

    public void removeListSelectionListener(ListSelectionListener listener) {
    }

    public int getSelectedIndex() {
        return getMinSelectionIndex();
    }

    public int getMinSelectionIndex() {
        return getSelectionModel().getMinSelectionIndex();
    }

    public int getMaxSelectionIndex() {
        return getSelectionModel().getMaxSelectionIndex();
    }

    public int getAnchorSelectionIndex() {
        return getSelectionModel().getAnchorSelectionIndex();
    }

    public int getLeadSelectionIndex() {
        return getSelectionModel().getLeadSelectionIndex();
    }

    public boolean isSelectedIndex(int index) {
        return getSelectionModel().isSelectedIndex(index);
    }

    public boolean isSelectionEmpty() {
        return getSelectionModel().isSelectionEmpty();
    }

    public void clearSelection() {
        getSelectionModel().clearSelection();
    }

    public void setSelectionInterval(int anchor, int lead) {
        getSelectionModel().setSelectionInterval(anchor, lead);
    }

    public void setSelectedIndex(int index) {
        if (index >= getModel().getSize()) {
            return;
        }
        getSelectionModel().setSelectionInterval(index, index);
    }

    public void setSelectedIndices(int[] indices) {
        ListSelectionModel sm = getSelectionModel();
        sm.clearSelection();
        for (int i : indices) {
            if (i < getModel().getSize()) {
                sm.addSelectionInterval(i, i);
            }
        }
    }

    public int[] getSelectedIndices() {
        return getSelectionModel().getSelectedIndices();
    }

    public E getSelectedValue() {
        int i = getMinSelectionIndex();
        return (i == -1) ? null : getModel().getElementAt(i);
    }

    public List<E> getSelectedValuesList() {
        List<E> out = new java.util.ArrayList<>();
        for (int i : getSelectedIndices()) {
            out.add(getModel().getElementAt(i));
        }
        return out;
    }

    public void setSelectedValue(Object anObject, boolean shouldScroll) {
        if (anObject == null) {
            clearSelection();
            return;
        }
        for (int i = 0; i < getModel().getSize(); i++) {
            if (anObject.equals(getModel().getElementAt(i))) {
                setSelectedIndex(i);
                if (shouldScroll) {
                    ensureIndexIsVisible(i);
                }
                return;
            }
        }
    }

    public void ensureIndexIsVisible(int index) {
        Rectangle cellBounds = getCellBounds(index, index);
        if (cellBounds != null) {
            scrollRectToVisible(cellBounds);
        }
    }

    // ------------------------------------------------------------------ rows

    @SuppressWarnings("unchecked")
    private Component rendererFor(int index) {
        E value = getModel().getElementAt(index);
        ListCellRenderer<E> r = (ListCellRenderer<E>) cellRenderer;
        return r.getListCellRendererComponent(this, value, index, isSelectedIndex(index), false);
    }

    private int rowHeight(int index) {
        if (fixedCellHeight != -1) {
            return fixedCellHeight;
        }
        if (cellRenderer == null) {
            return 0;
        }
        Component c = rendererFor(index);
        rendererPane.add(c);
        int h = c.getPreferredSize().height;
        return h;
    }

    private int cellWidth() {
        if (fixedCellWidth != -1) {
            return fixedCellWidth;
        }
        int w = 0;
        for (int i = 0; cellRenderer != null && i < getModel().getSize(); i++) {
            Component c = rendererFor(i);
            rendererPane.add(c);
            w = Math.max(w, c.getPreferredSize().width);
        }
        return w;
    }

    public Rectangle getCellBounds(int index0, int index1) {
        int n = getModel().getSize();
        if (index0 < 0 || index0 >= n) {
            return null;
        }
        int last = Math.min(Math.max(index0, index1), n - 1);
        int first = Math.min(index0, index1);
        Insets in = getInsets();
        int y = in.top;
        for (int i = 0; i < first; i++) {
            y += rowHeight(i);
        }
        int h = 0;
        for (int i = first; i <= last; i++) {
            h += rowHeight(i);
        }
        return new Rectangle(in.left, y, getWidth() - in.left - in.right, h);
    }

    public Point indexToLocation(int index) {
        Rectangle r = getCellBounds(index, index);
        return r == null ? null : r.getLocation();
    }

    public int locationToIndex(Point location) {
        int n = getModel().getSize();
        if (n == 0) {
            return -1;
        }
        Insets in = getInsets();
        int y = in.top;
        for (int i = 0; i < n; i++) {
            int h = rowHeight(i);
            if (location.y < y + h) {
                return i;
            }
            y += h;
        }
        return n - 1;
    }

    public int getFirstVisibleIndex() {
        Rectangle r = getVisibleRect();
        return locationToIndex(r.getLocation());
    }

    public int getLastVisibleIndex() {
        Rectangle r = getVisibleRect();
        return locationToIndex(new Point(r.x, r.y + r.height - 1));
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        Insets in = getInsets();
        int h = 0;
        for (int i = 0; i < getModel().getSize(); i++) {
            h += rowHeight(i);
        }
        return new Dimension(cellWidth() + in.left + in.right, h + in.top + in.bottom);
    }

    @Override
    public Dimension getMinimumSize() {
        return isMinimumSizeSet() ? super.getMinimumSize() : getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (isOpaque()) {
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
        }
        int n = getModel().getSize();
        Insets in = getInsets();
        int y = in.top;
        int w = getWidth() - in.left - in.right;
        Rectangle clip = g.getClipBounds();
        for (int i = 0; cellRenderer != null && i < n; i++) {
            Component c = rendererFor(i);
            rendererPane.add(c);
            int h = fixedCellHeight != -1 ? fixedCellHeight : c.getPreferredSize().height;
            if (clip == null || clip.intersects(in.left, y, w, h)) {
                rendererPane.paintComponent(g, c, this, in.left, y, w, h, true);
            }
            y += h;
        }
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        Insets insets = getInsets();
        int dx = insets.left + insets.right;
        int dy = insets.top + insets.bottom;
        int visibleRowCount = getVisibleRowCount();
        int fixedCellWidth = getFixedCellWidth();
        int fixedCellHeight = getFixedCellHeight();
        if ((fixedCellWidth > 0) && (fixedCellHeight > 0)) {
            int width = fixedCellWidth + dx;
            int height = (visibleRowCount * fixedCellHeight) + dy;
            return new Dimension(width, height);
        } else if (getModel().getSize() > 0) {
            int width = getPreferredSize().width;
            int height;
            Rectangle r = getCellBounds(0, 0);
            if (r != null) {
                height = (visibleRowCount * r.height) + dy;
            } else {
                height = 1;
            }
            return new Dimension(width, height);
        }
        fixedCellWidth = (fixedCellWidth > 0) ? fixedCellWidth : 256;
        fixedCellHeight = (fixedCellHeight > 0) ? fixedCellHeight : 16;
        return new Dimension(fixedCellWidth, fixedCellHeight * visibleRowCount);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        if (orientation == SwingConstants.VERTICAL) {
            int row = locationToIndex(visibleRect.getLocation());
            if (row == -1) {
                return 0;
            }
            Rectangle r = getCellBounds(row, row);
            return r == null ? 0 : r.height;
        }
        return 1;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? visibleRect.height : visibleRect.width;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        awt.Container parent = getParent();
        if (parent instanceof JViewport) {
            return parent.getWidth() > getPreferredSize().width;
        }
        return false;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        awt.Container parent = getParent();
        if (parent instanceof JViewport) {
            return parent.getHeight() > getPreferredSize().height;
        }
        return false;
    }

}
