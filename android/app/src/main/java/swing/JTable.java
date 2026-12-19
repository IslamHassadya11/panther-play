package swing;

import awt.Color;
import awt.Component;
import awt.Container;
import awt.Dimension;
import awt.Graphics;
import awt.Point;
import awt.Rectangle;
import awt.event.MouseAdapter;
import awt.event.MouseEvent;
import swing.event.TableModelEvent;
import swing.event.TableModelListener;
import swing.table.DefaultTableCellRenderer;
import swing.table.DefaultTableColumnModel;
import swing.table.DefaultTableModel;
import swing.table.JTableHeader;
import swing.table.TableCellRenderer;
import swing.table.TableColumn;
import swing.table.TableColumnModel;
import swing.table.TableModel;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Vector;

/** Stands in for javax.swing.JTable on Android: rows drawn with renderers, sizes as Java's table. */
public class JTable extends JComponent implements TableModelListener, Scrollable {
    public static final int AUTO_RESIZE_OFF = 0;
    public static final int AUTO_RESIZE_NEXT_COLUMN = 1;
    public static final int AUTO_RESIZE_SUBSEQUENT_COLUMNS = 2;
    public static final int AUTO_RESIZE_LAST_COLUMN = 3;
    public static final int AUTO_RESIZE_ALL_COLUMNS = 4;
    protected TableModel dataModel;
    protected TableColumnModel columnModel;
    protected ListSelectionModel selectionModel;
    protected JTableHeader tableHeader;
    protected int rowHeight = 16;
    protected int rowMargin = 1;
    protected Color gridColor;
    protected boolean showHorizontalLines = true;
    protected boolean showVerticalLines = true;
    protected int autoResizeMode = AUTO_RESIZE_SUBSEQUENT_COLUMNS;
    protected boolean autoCreateColumnsFromModel = true;
    protected Dimension preferredViewportSize = new Dimension(450, 400);
    protected boolean rowSelectionAllowed = true;
    protected Color selectionForeground;
    protected Color selectionBackground;
    private boolean fillsViewportHeight;
    private RowSorter<? extends TableModel> sorter;
    private boolean autoCreateRowSorter;
    private final Map<Class<?>, TableCellRenderer> defaultRenderersByColumnClass = new HashMap<>();
    private final CellRendererPane rendererPane = new CellRendererPane();

    public JTable() {
        this(null, null, null);
    }

    public JTable(TableModel dm) {
        this(dm, null, null);
    }

    public JTable(TableModel dm, TableColumnModel cm) {
        this(dm, cm, null);
    }

    public JTable(TableModel dm, TableColumnModel cm, ListSelectionModel sm) {
        super();
        setLayout(null);
        if (cm == null) {
            cm = new DefaultTableColumnModel();
            autoCreateColumnsFromModel = true;
        }
        columnModel = cm;
        if (sm == null) {
            sm = new DefaultListSelectionModel();
        }
        setSelectionModel(sm);
        if (dm == null) {
            dm = new DefaultTableModel();
        }
        setModel(dm);
        tableHeader = new JTableHeader(columnModel);
        tableHeader.setTable(this);
        add(rendererPane);
        setOpaque(true);
        updateUI();
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled()) {
                    return;
                }
                int row = rowAtPoint(e.getPoint());
                if (row >= 0 && rowSelectionAllowed) {
                    setRowSelectionInterval(row, row);
                }
                if (isRequestFocusEnabled()) {
                    requestFocusInWindow();
                }
            }
        });
    }

    public JTable(int numRows, int numColumns) {
        this(new DefaultTableModel(numRows, numColumns));
    }

    public JTable(Vector<? extends Vector> rowData, Vector<?> columnNames) {
        this(new DefaultTableModel(rowData, columnNames));
    }

    public JTable(Object[][] rowData, Object[] columnNames) {
        this(new DefaultTableModel(rowData, columnNames));
    }

    @Override
    public void updateUI() {
        LookAndFeel.installColorsAndFont(this, "Table.background", "Table.foreground", "Table.font");
        if (gridColor == null || gridColor instanceof swing.plaf.UIResource) {
            gridColor = UIManager.getColor("Table.gridColor");
        }
        if (selectionBackground == null || selectionBackground instanceof swing.plaf.UIResource) {
            selectionBackground = UIManager.getColor("Table.selectionBackground");
        }
        if (selectionForeground == null || selectionForeground instanceof swing.plaf.UIResource) {
            selectionForeground = UIManager.getColor("Table.selectionForeground");
        }
        if (!defaultRenderersByColumnClass.containsKey(Object.class)) {
            defaultRenderersByColumnClass.put(Object.class, new DefaultTableCellRenderer.UIResource());
            DefaultTableCellRenderer number = new DefaultTableCellRenderer.UIResource();
            number.setHorizontalAlignment(SwingConstants.RIGHT);
            defaultRenderersByColumnClass.put(Number.class, number);
        }
    }

    @Override
    public String getUIClassID() {
        return "TableUI";
    }

    @Override
    protected boolean takesFocus() {
        return true;
    }

    // ------------------------------------------------------------------ the scroll pane around it

    @Override
    public void addNotify() {
        super.addNotify();
        configureEnclosingScrollPane();
    }

    protected void configureEnclosingScrollPane() {
        Container parent = getParent();
        if (parent instanceof JViewport port) {
            Container gp = port.getParent();
            if (gp instanceof JScrollPane scrollPane) {
                JViewport viewport = scrollPane.getViewport();
                if (viewport == null || viewport.getView() != this) {
                    return;
                }
                scrollPane.setColumnHeaderView(getTableHeader());
            }
        }
    }

    // ------------------------------------------------------------------ properties

    public void setTableHeader(JTableHeader tableHeader) {
        if (this.tableHeader != tableHeader) {
            JTableHeader old = this.tableHeader;
            if (old != null) {
                old.setTable(null);
            }
            this.tableHeader = tableHeader;
            if (tableHeader != null) {
                tableHeader.setTable(this);
            }
            firePropertyChange("tableHeader", old, tableHeader);
        }
    }

    public JTableHeader getTableHeader() {
        return tableHeader;
    }

    public void setRowHeight(int rowHeight) {
        if (rowHeight <= 0) {
            throw new IllegalArgumentException("New row height less than 1");
        }
        int old = this.rowHeight;
        this.rowHeight = rowHeight;
        firePropertyChange("rowHeight", old, rowHeight);
        revalidate();
        repaint();
    }

    public int getRowHeight() {
        return rowHeight;
    }

    public int getRowHeight(int row) {
        return rowHeight;
    }

    public void setRowMargin(int rowMargin) {
        this.rowMargin = rowMargin;
        repaint();
    }

    public int getRowMargin() {
        return rowMargin;
    }

    public void setIntercellSpacing(Dimension intercellSpacing) {
        setRowMargin(intercellSpacing.height);
        getColumnModel().setColumnMargin(intercellSpacing.width);
        repaint();
    }

    public Dimension getIntercellSpacing() {
        return new Dimension(getColumnModel().getColumnMargin(), rowMargin);
    }

    public void setGridColor(Color gridColor) {
        this.gridColor = gridColor;
        repaint();
    }

    public Color getGridColor() {
        return gridColor;
    }

    public void setShowGrid(boolean showGrid) {
        setShowHorizontalLines(showGrid);
        setShowVerticalLines(showGrid);
    }

    public void setShowHorizontalLines(boolean showHorizontalLines) {
        this.showHorizontalLines = showHorizontalLines;
        repaint();
    }

    public void setShowVerticalLines(boolean showVerticalLines) {
        this.showVerticalLines = showVerticalLines;
        repaint();
    }

    public boolean getShowHorizontalLines() {
        return showHorizontalLines;
    }

    public boolean getShowVerticalLines() {
        return showVerticalLines;
    }

    public void setAutoResizeMode(int mode) {
        autoResizeMode = mode;
        revalidate();
    }

    public int getAutoResizeMode() {
        return autoResizeMode;
    }

    public void setAutoCreateColumnsFromModel(boolean flag) {
        autoCreateColumnsFromModel = flag;
    }

    public boolean getAutoCreateColumnsFromModel() {
        return autoCreateColumnsFromModel;
    }

    public void setFillsViewportHeight(boolean fillsViewportHeight) {
        this.fillsViewportHeight = fillsViewportHeight;
        revalidate();
        repaint();
    }

    public boolean getFillsViewportHeight() {
        return fillsViewportHeight;
    }

    public void setPreferredScrollableViewportSize(Dimension size) {
        preferredViewportSize = size;
    }

    public void setRowSelectionAllowed(boolean rowSelectionAllowed) {
        this.rowSelectionAllowed = rowSelectionAllowed;
    }

    public boolean getRowSelectionAllowed() {
        return rowSelectionAllowed;
    }

    public void setColumnSelectionAllowed(boolean columnSelectionAllowed) {
        columnModel.setColumnSelectionAllowed(columnSelectionAllowed);
    }

    public void setCellSelectionEnabled(boolean cellSelectionEnabled) {
    }

    public void setSelectionForeground(Color selectionForeground) {
        this.selectionForeground = selectionForeground;
        repaint();
    }

    public Color getSelectionForeground() {
        return selectionForeground;
    }

    public void setSelectionBackground(Color selectionBackground) {
        this.selectionBackground = selectionBackground;
        repaint();
    }

    public Color getSelectionBackground() {
        return selectionBackground;
    }

    public void setDragEnabled(boolean b) {
    }

    public void setDefaultRenderer(Class<?> columnClass, TableCellRenderer renderer) {
        if (renderer != null) {
            defaultRenderersByColumnClass.put(columnClass, renderer);
        } else {
            defaultRenderersByColumnClass.remove(columnClass);
        }
    }

    public TableCellRenderer getDefaultRenderer(Class<?> columnClass) {
        if (columnClass == null) {
            return null;
        }
        TableCellRenderer renderer = defaultRenderersByColumnClass.get(columnClass);
        if (renderer != null) {
            return renderer;
        }
        Class<?> c = columnClass.getSuperclass();
        if (c == null && columnClass != Object.class) {
            c = Object.class;
        }
        return getDefaultRenderer(c);
    }

    public void setDefaultEditor(Class<?> columnClass, Object editor) {
    }

    public void setAutoCreateRowSorter(boolean autoCreateRowSorter) {
        this.autoCreateRowSorter = autoCreateRowSorter;
        if (autoCreateRowSorter) {
            setRowSorter(new swing.table.TableRowSorter<>(getModel()));
        }
    }

    public void setRowSorter(RowSorter<? extends TableModel> sorter) {
        RowSorter<? extends TableModel> old = this.sorter;
        this.sorter = sorter;
        if (sorter != null) {
            sorter.addRowSorterListener(e -> {
                clearSelection();
                revalidate();
                repaint();
                if (tableHeader != null) {
                    tableHeader.repaint();
                }
            });
        }
        firePropertyChange("rowSorter", old, sorter);
        revalidate();
        repaint();
    }

    public RowSorter<? extends TableModel> getRowSorter() {
        return sorter;
    }

    // ------------------------------------------------------------------ selection

    public void setSelectionMode(int selectionMode) {
        clearSelection();
        getSelectionModel().setSelectionMode(selectionMode);
    }

    public void setSelectionModel(ListSelectionModel newModel) {
        if (newModel == null) {
            throw new IllegalArgumentException("Cannot set a null SelectionModel");
        }
        selectionModel = newModel;
        newModel.addListSelectionListener(e -> repaint());
        repaint();
    }

    public ListSelectionModel getSelectionModel() {
        return selectionModel;
    }

    public void clearSelection() {
        selectionModel.clearSelection();
    }

    public void setRowSelectionInterval(int index0, int index1) {
        selectionModel.setSelectionInterval(index0, index1);
    }

    public void addRowSelectionInterval(int index0, int index1) {
        selectionModel.addSelectionInterval(index0, index1);
    }

    public int getSelectedRow() {
        return selectionModel.getMinSelectionIndex();
    }

    public int[] getSelectedRows() {
        return selectionModel.getSelectedIndices();
    }

    public int getSelectedRowCount() {
        return getSelectedRows().length;
    }

    public int getSelectedColumn() {
        return columnModel.getSelectionModel().getMinSelectionIndex();
    }

    public boolean isRowSelected(int row) {
        return selectionModel.isSelectedIndex(row);
    }

    public boolean isCellSelected(int row, int column) {
        return isRowSelected(row);
    }

    public void changeSelection(int rowIndex, int columnIndex, boolean toggle, boolean extend) {
        setRowSelectionInterval(rowIndex, rowIndex);
    }

    // ------------------------------------------------------------------ model and columns

    public void setModel(TableModel dataModel) {
        if (dataModel == null) {
            throw new IllegalArgumentException("Cannot set a null TableModel");
        }
        if (this.dataModel != dataModel) {
            TableModel old = this.dataModel;
            if (old != null) {
                old.removeTableModelListener(this);
            }
            this.dataModel = dataModel;
            dataModel.addTableModelListener(this);
            tableChanged(new TableModelEvent(dataModel, TableModelEvent.HEADER_ROW));
            firePropertyChange("model", old, dataModel);
            if (autoCreateRowSorter) {
                setRowSorter(new swing.table.TableRowSorter<>(dataModel));
            }
        }
    }

    public TableModel getModel() {
        return dataModel;
    }

    public void setColumnModel(TableColumnModel columnModel) {
        this.columnModel = columnModel;
        if (tableHeader != null) {
            tableHeader.setColumnModel(columnModel);
        }
        revalidate();
        repaint();
    }

    public TableColumnModel getColumnModel() {
        return columnModel;
    }

    public void createDefaultColumnsFromModel() {
        TableModel m = getModel();
        if (m != null) {
            TableColumnModel cm = getColumnModel();
            while (cm.getColumnCount() > 0) {
                cm.removeColumn(cm.getColumn(0));
            }
            for (int i = 0; i < m.getColumnCount(); i++) {
                TableColumn newColumn = new TableColumn(i);
                newColumn.setHeaderValue(m.getColumnName(i));
                addColumn(newColumn);
            }
        }
    }

    public void addColumn(TableColumn aColumn) {
        if (aColumn.getHeaderValue() == null) {
            int modelColumn = aColumn.getModelIndex();
            String columnName = getModel().getColumnName(modelColumn);
            aColumn.setHeaderValue(columnName);
        }
        getColumnModel().addColumn(aColumn);
    }

    public void removeColumn(TableColumn aColumn) {
        getColumnModel().removeColumn(aColumn);
        revalidate();
    }

    public void moveColumn(int column, int targetColumn) {
        getColumnModel().moveColumn(column, targetColumn);
    }

    public TableColumn getColumn(Object identifier) {
        TableColumnModel cm = getColumnModel();
        return cm.getColumn(cm.getColumnIndex(identifier));
    }

    public int convertColumnIndexToModel(int viewColumnIndex) {
        if (viewColumnIndex < 0) {
            return viewColumnIndex;
        }
        return getColumnModel().getColumn(viewColumnIndex).getModelIndex();
    }

    public int convertColumnIndexToView(int modelColumnIndex) {
        if (modelColumnIndex < 0) {
            return modelColumnIndex;
        }
        TableColumnModel cm = getColumnModel();
        for (int column = 0; column < getColumnCount(); column++) {
            if (cm.getColumn(column).getModelIndex() == modelColumnIndex) {
                return column;
            }
        }
        return -1;
    }

    public int convertRowIndexToView(int modelRowIndex) {
        RowSorter<?> s = getRowSorter();
        return s != null ? s.convertRowIndexToView(modelRowIndex) : modelRowIndex;
    }

    public int convertRowIndexToModel(int viewRowIndex) {
        RowSorter<?> s = getRowSorter();
        return s != null ? s.convertRowIndexToModel(viewRowIndex) : viewRowIndex;
    }

    public int getRowCount() {
        RowSorter<?> s = getRowSorter();
        return s != null ? s.getViewRowCount() : getModel().getRowCount();
    }

    public int getColumnCount() {
        return getColumnModel().getColumnCount();
    }

    public String getColumnName(int column) {
        return getModel().getColumnName(convertColumnIndexToModel(column));
    }

    public Class<?> getColumnClass(int column) {
        return getModel().getColumnClass(convertColumnIndexToModel(column));
    }

    public Object getValueAt(int row, int column) {
        return getModel().getValueAt(convertRowIndexToModel(row), convertColumnIndexToModel(column));
    }

    public void setValueAt(Object aValue, int row, int column) {
        getModel().setValueAt(aValue, convertRowIndexToModel(row), convertColumnIndexToModel(column));
    }

    public boolean isCellEditable(int row, int column) {
        return false;
    }

    @Override
    public void tableChanged(TableModelEvent e) {
        if (e == null || e.getFirstRow() == TableModelEvent.HEADER_ROW) {
            clearSelectionQuietly();
            if (getAutoCreateColumnsFromModel() && columnModel != null) {
                createDefaultColumnsFromModel();
            }
            if (sorter != null) {
                sorter.modelStructureChanged();
            }
            revalidate();
            repaint();
            return;
        }
        if (sorter != null) {
            switch (e.getType()) {
                case TableModelEvent.INSERT -> sorter.rowsInserted(e.getFirstRow(), e.getLastRow());
                case TableModelEvent.DELETE -> sorter.rowsDeleted(e.getFirstRow(), e.getLastRow());
                default -> {
                    if (e.getLastRow() == Integer.MAX_VALUE) {
                        sorter.allRowsChanged();
                    } else {
                        sorter.rowsUpdated(e.getFirstRow(), e.getLastRow());
                    }
                }
            }
        }
        if (e.getType() == TableModelEvent.DELETE || e.getType() == TableModelEvent.INSERT
                || e.getLastRow() == Integer.MAX_VALUE) {
            clearSelectionQuietly();
        }
        revalidate();
        repaint();
    }

    private void clearSelectionQuietly() {
        if (selectionModel != null) {
            selectionModel.clearSelection();
        }
    }

    // ------------------------------------------------------------------ geometry

    public int rowAtPoint(Point point) {
        int y = point.y;
        int result = (rowHeight <= 0) ? -1 : y / rowHeight;
        if (result < 0 || result >= getRowCount()) {
            return -1;
        }
        return result;
    }

    public int columnAtPoint(Point point) {
        int x = point.x;
        if (!getComponentOrientation().isLeftToRight()) {
            x = getWidth() - x - 1;
        }
        return getColumnModel().getColumnIndexAtX(x);
    }

    public Rectangle getCellRect(int row, int column, boolean includeSpacing) {
        Rectangle r = new Rectangle();
        boolean valid = true;
        if (row < 0) {
            valid = false;
        } else if (row >= getRowCount()) {
            r.y = getHeight();
            valid = false;
        } else {
            r.height = getRowHeight(row);
            r.y = row * r.height;
        }
        if (column < 0) {
            if (!getComponentOrientation().isLeftToRight()) {
                r.x = getWidth();
            }
            valid = false;
        } else if (column >= getColumnCount()) {
            if (getComponentOrientation().isLeftToRight()) {
                r.x = getWidth();
            }
            valid = false;
        } else {
            TableColumnModel cm = getColumnModel();
            if (getComponentOrientation().isLeftToRight()) {
                for (int i = 0; i < column; i++) {
                    r.x += cm.getColumn(i).getWidth();
                }
            } else {
                for (int i = cm.getColumnCount() - 1; i > column; i--) {
                    r.x += cm.getColumn(i).getWidth();
                }
            }
            r.width = cm.getColumn(column).getWidth();
        }
        if (valid && !includeSpacing) {
            int rm = Math.min(getRowMargin(), r.height);
            int cm = Math.min(getColumnModel().getColumnMargin(), r.width);
            r.setBounds(r.x + cm / 2, r.y + rm / 2, r.width - cm, r.height - rm);
        }
        return r;
    }

    @Override
    public void doLayout() {
        if (autoResizeMode == AUTO_RESIZE_OFF) {
            for (int i = 0; i < columnModel.getColumnCount(); i++) {
                TableColumn c = columnModel.getColumn(i);
                c.setWidth(c.getPreferredWidth());
            }
            return;
        }
        long target = getWidth();
        int n = columnModel.getColumnCount();
        long totalPreferred = 0;
        for (int i = 0; i < n; i++) {
            totalPreferred += columnModel.getColumn(i).getPreferredWidth();
        }
        // Java's way: the difference is shared out in proportion to how far each column can grow or shrink.
        boolean shrinking = target < totalPreferred;
        long lowerTotal = 0;
        long upperTotal = 0;
        long[] lower = new long[n];
        long[] upper = new long[n];
        for (int i = 0; i < n; i++) {
            TableColumn c = columnModel.getColumn(i);
            lower[i] = shrinking ? c.getMinWidth() : c.getPreferredWidth();
            upper[i] = shrinking ? c.getPreferredWidth() : c.getMaxWidth();
            lowerTotal += lower[i];
            upperTotal += upper[i];
        }
        target = Math.min(Math.max(lowerTotal, target), upperTotal);
        for (int i = 0; i < n; i++) {
            int newSize;
            if (lowerTotal == upperTotal) {
                newSize = (int) lower[i];
            } else {
                double f = (double) (target - lowerTotal) / (upperTotal - lowerTotal);
                newSize = (int) Math.round(lower[i] + f * (upper[i] - lower[i]));
            }
            columnModel.getColumn(i).setWidth(newSize);
            target -= newSize;
            lowerTotal -= lower[i];
            upperTotal -= upper[i];
        }
        if (tableHeader != null) {
            tableHeader.repaint();
        }
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        long width = 0;
        for (int i = 0; i < columnModel.getColumnCount(); i++) {
            width += columnModel.getColumn(i).getPreferredWidth();
        }
        int height = 0;
        int rowCount = getRowCount();
        if (rowCount > 0 && getColumnCount() > 0) {
            height = rowCount * rowHeight;
        }
        return new Dimension((int) Math.min(width, Integer.MAX_VALUE), height);
    }

    @Override
    public Dimension getMinimumSize() {
        if (isMinimumSizeSet()) {
            return super.getMinimumSize();
        }
        long width = 0;
        for (int i = 0; i < columnModel.getColumnCount(); i++) {
            width += columnModel.getColumn(i).getMinWidth();
        }
        return new Dimension((int) Math.min(width, Integer.MAX_VALUE), getPreferredSize().height);
    }

    // ------------------------------------------------------------------ drawing

    public TableCellRenderer getCellRenderer(int row, int column) {
        TableColumn tableColumn = getColumnModel().getColumn(column);
        TableCellRenderer renderer = tableColumn.getCellRenderer();
        if (renderer == null) {
            renderer = getDefaultRenderer(getColumnClass(column));
        }
        return renderer;
    }

    public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
        Object value = getValueAt(row, column);
        boolean isSelected = !isPaintingForPrint() && isCellSelected(row, column);
        return renderer.getTableCellRendererComponent(this, value, isSelected, false, row, column);
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (isOpaque()) {
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
        }
        int rows = getRowCount();
        int cols = getColumnCount();
        if (rows <= 0 || cols <= 0) {
            return;
        }
        Rectangle clip = g.getClipBounds();
        int rMin = 0, rMax = rows - 1;
        if (clip != null) {
            rMin = Math.max(0, clip.y / Math.max(1, rowHeight));
            rMax = Math.min(rows - 1, (clip.y + clip.height) / Math.max(1, rowHeight));
        }
        int tableWidth = getColumnModel().getTotalColumnWidth();
        g.setColor(gridColor);
        if (showHorizontalLines) {
            for (int row = rMin; row <= rMax; row++) {
                int y = (row + 1) * rowHeight - 1;
                g.drawLine(0, y, tableWidth - 1, y);
            }
        }
        if (showVerticalLines) {
            int x = 0;
            int bottom = (rMax + 1) * rowHeight;
            for (int column = 0; column < cols; column++) {
                x += getColumnModel().getColumn(column).getWidth();
                int lx = getComponentOrientation().isLeftToRight() ? x - 1 : getWidth() - x;
                g.drawLine(lx, rMin * rowHeight, lx, bottom - 1);
            }
        }
        for (int row = rMin; row <= rMax; row++) {
            for (int column = 0; column < cols; column++) {
                Rectangle cell = getCellRect(row, column, false);
                TableCellRenderer renderer = getCellRenderer(row, column);
                Component comp = prepareRenderer(renderer, row, column);
                rendererPane.paintComponent(g, comp, this, cell.x, cell.y, cell.width, cell.height, true);
            }
        }
    }

    // ------------------------------------------------------------------ scrolling

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return preferredViewportSize;
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return orientation == SwingConstants.HORIZONTAL ? 100 : getRowHeight();
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return orientation == SwingConstants.VERTICAL ? visibleRect.height : visibleRect.width;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return autoResizeMode != AUTO_RESIZE_OFF;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        Container parent = getParent();
        return getFillsViewportHeight() && parent instanceof JViewport && parent.getHeight() > getPreferredSize().height;
    }

    @Override
    public void scrollRectToVisible(Rectangle aRect) {
        Container parent = getParent();
        if (parent instanceof JViewport vp) {
            vp.scrollRectToVisible(aRect);
        }
    }
}
