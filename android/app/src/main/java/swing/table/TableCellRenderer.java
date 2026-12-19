package swing.table;

import awt.Component;
import swing.JTable;

/** Stands in for javax.swing.table.TableCellRenderer on Android. */
@FunctionalInterface
public interface TableCellRenderer {
    Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row,
                                            int column);
}
