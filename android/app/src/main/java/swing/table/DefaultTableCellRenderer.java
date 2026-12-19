package swing.table;

import awt.Color;
import awt.Component;
import swing.JLabel;
import swing.JTable;
import swing.border.Border;
import swing.border.EmptyBorder;

/** Stands in for javax.swing.table.DefaultTableCellRenderer on Android. */
public class DefaultTableCellRenderer extends JLabel implements TableCellRenderer, java.io.Serializable {
    protected static Border noFocusBorder = new EmptyBorder(1, 1, 1, 1);
    private Color unselectedForeground;
    private Color unselectedBackground;

    public DefaultTableCellRenderer() {
        super();
        setOpaque(true);
        setBorder(noFocusBorder);
        setName("Table.cellRenderer");
    }

    @Override
    public void setForeground(Color c) {
        super.setForeground(c);
        unselectedForeground = c;
    }

    @Override
    public void setBackground(Color c) {
        super.setBackground(c);
        unselectedBackground = c;
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                                                   int row, int column) {
        if (table == null) {
            return this;
        }
        Color fg = null;
        Color bg = null;
        if (isSelected) {
            super.setForeground(fg == null ? table.getSelectionForeground() : fg);
            super.setBackground(bg == null ? table.getSelectionBackground() : bg);
        } else {
            super.setForeground(unselectedForeground != null ? unselectedForeground : table.getForeground());
            super.setBackground(unselectedBackground != null ? unselectedBackground : table.getBackground());
        }
        setFont(table.getFont());
        setBorder(noFocusBorder);
        setValue(value);
        return this;
    }

    @Override
    public boolean isOpaque() {
        Color back = getBackground();
        Component p = getParent();
        if (p != null) {
            p = p.getParent();
        }
        boolean colorMatch = (back != null) && (p != null) && back.equals(p.getBackground()) && p.isOpaque();
        return !colorMatch && super.isOpaque();
    }

    @Override
    public void invalidate() {
    }

    @Override
    public void validate() {
    }

    @Override
    public void revalidate() {
    }

    @Override
    public void repaint() {
    }

    protected void setValue(Object value) {
        setText((value == null) ? "" : value.toString());
    }

    /** Stands in for javax.swing.table.DefaultTableCellRenderer.UIResource on Android. */
    public static class UIResource extends DefaultTableCellRenderer implements swing.plaf.UIResource {
    }
}
