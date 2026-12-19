package swing.table;

import awt.Color;
import awt.Component;
import awt.Dimension;
import awt.Graphics;
import awt.Rectangle;
import awt.event.MouseAdapter;
import awt.event.MouseEvent;
import swing.CellRendererPane;
import swing.JComponent;
import swing.JTable;
import swing.LookAndFeel;
import swing.SwingConstants;
import swing.UIManager;

/** Stands in for javax.swing.table.JTableHeader on Android: the titles over a table's columns. */
public class JTableHeader extends JComponent {
    protected JTable table;
    protected TableColumnModel columnModel;
    protected boolean reorderingAllowed = true;
    protected boolean resizingAllowed = true;
    private TableCellRenderer defaultRenderer;
    private final CellRendererPane rendererPane = new CellRendererPane();

    public JTableHeader() {
        this(null);
    }

    public JTableHeader(TableColumnModel cm) {
        columnModel = cm == null ? new DefaultTableColumnModel() : cm;
        setFocusable(false);
        add(rendererPane);
        updateUI();
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (table == null || table.getRowSorter() == null) {
                    return;
                }
                int column = columnAtPoint(e.getPoint());
                if (column >= 0) {
                    table.getRowSorter().toggleSortOrder(table.convertColumnIndexToModel(column));
                }
            }
        });
    }

    @Override
    public void updateUI() {
        LookAndFeel.installColorsAndFont(this, "TableHeader.background", "TableHeader.foreground", "TableHeader.font");
        LookAndFeel.installProperty(this, "opaque", Boolean.TRUE);
        if (defaultRenderer == null || defaultRenderer instanceof swing.plaf.UIResource) {
            defaultRenderer = new HeaderRenderer();
        }
    }

    @Override
    public String getUIClassID() {
        return "TableHeaderUI";
    }

    /** The title cell of Java's standard table header: centered text on the header color, with a frame. */
    private static final class HeaderRenderer extends DefaultTableCellRenderer implements swing.plaf.UIResource {
        HeaderRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JTableHeader header = table == null ? null : table.getTableHeader();
            if (header != null) {
                super.setForeground(header.getForeground());
                super.setBackground(header.getBackground());
                setFont(header.getFont());
            }
            setText(value == null ? "" : value.toString());
            setBorder(new swing.border.CompoundBorder(new swing.border.MatteBorder(0, 0, 1, 1, new Color(0x7A8A99)),
                    new swing.border.EmptyBorder(2, 2, 1, 1)));
            return this;
        }
    }

    public void setTable(JTable table) {
        JTable old = this.table;
        this.table = table;
        firePropertyChange("table", old, table);
    }

    public JTable getTable() {
        return table;
    }

    public void setReorderingAllowed(boolean reorderingAllowed) {
        this.reorderingAllowed = reorderingAllowed;
    }

    public boolean getReorderingAllowed() {
        return reorderingAllowed;
    }

    public void setResizingAllowed(boolean resizingAllowed) {
        this.resizingAllowed = resizingAllowed;
    }

    public boolean getResizingAllowed() {
        return resizingAllowed;
    }

    public void setDefaultRenderer(TableCellRenderer defaultRenderer) {
        this.defaultRenderer = defaultRenderer;
        repaint();
    }

    public TableCellRenderer getDefaultRenderer() {
        return defaultRenderer;
    }

    public void setColumnModel(TableColumnModel columnModel) {
        this.columnModel = columnModel;
        revalidate();
        repaint();
    }

    public TableColumnModel getColumnModel() {
        return columnModel;
    }

    public int columnAtPoint(awt.Point point) {
        int x = point.x;
        if (!getComponentOrientation().isLeftToRight()) {
            x = getWidth() - x - 1;
        }
        return getColumnModel().getColumnIndexAtX(x);
    }

    public Rectangle getHeaderRect(int column) {
        Rectangle r = new Rectangle();
        if (table != null) {
            Rectangle cell = table.getCellRect(0, column, true);
            r.x = cell.x;
            r.width = cell.width;
        }
        r.height = getHeight();
        return r;
    }

    private Component rendererFor(int column) {
        TableColumn aColumn = columnModel.getColumn(column);
        TableCellRenderer renderer = aColumn.getHeaderRenderer();
        if (renderer == null) {
            renderer = defaultRenderer;
        }
        return renderer.getTableCellRendererComponent(table, aColumn.getHeaderValue(), false, false, -1, column);
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        int height = 0;
        long width = 0;
        for (int column = 0; column < columnModel.getColumnCount(); column++) {
            Component comp = rendererFor(column);
            rendererPane.add(comp);
            height = Math.max(height, comp.getPreferredSize().height);
            width += columnModel.getColumn(column).getPreferredWidth();
        }
        return new Dimension((int) Math.min(width, Integer.MAX_VALUE), height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (isOpaque()) {
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
        }
        if (table == null) {
            return;
        }
        for (int column = 0; column < columnModel.getColumnCount(); column++) {
            Rectangle r = getHeaderRect(column);
            Component comp = rendererFor(column);
            rendererPane.add(comp);
            rendererPane.paintComponent(g, comp, this, r.x, 0, r.width, getHeight(), true);
        }
    }

    public void resizeAndRepaint() {
        revalidate();
        repaint();
    }
}
