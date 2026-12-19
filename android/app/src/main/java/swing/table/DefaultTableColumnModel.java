package swing.table;

import java.util.Enumeration;
import java.util.Vector;

/** Stands in for javax.swing.table.DefaultTableColumnModel on Android. */
public class DefaultTableColumnModel implements TableColumnModel, java.io.Serializable {
    protected Vector<TableColumn> tableColumns = new Vector<>();
    protected swing.ListSelectionModel selectionModel = new swing.DefaultListSelectionModel();
    protected int columnMargin = 1;
    protected boolean columnSelectionAllowed;

    @Override
    public void addColumn(TableColumn aColumn) {
        if (aColumn == null) {
            throw new IllegalArgumentException("Object is null");
        }
        tableColumns.addElement(aColumn);
    }

    @Override
    public void removeColumn(TableColumn column) {
        tableColumns.removeElement(column);
    }

    @Override
    public void moveColumn(int columnIndex, int newIndex) {
        TableColumn aColumn = tableColumns.elementAt(columnIndex);
        tableColumns.removeElementAt(columnIndex);
        tableColumns.insertElementAt(aColumn, newIndex);
    }

    @Override
    public void setColumnMargin(int newMargin) {
        columnMargin = newMargin;
    }

    @Override
    public int getColumnCount() {
        return tableColumns.size();
    }

    @Override
    public Enumeration<TableColumn> getColumns() {
        return tableColumns.elements();
    }

    @Override
    public int getColumnIndex(Object identifier) {
        if (identifier == null) {
            throw new IllegalArgumentException("Identifier is null");
        }
        for (int i = 0; i < tableColumns.size(); i++) {
            if (identifier.equals(tableColumns.get(i).getIdentifier())) {
                return i;
            }
        }
        throw new IllegalArgumentException("Identifier not found");
    }

    @Override
    public TableColumn getColumn(int columnIndex) {
        return tableColumns.elementAt(columnIndex);
    }

    @Override
    public int getColumnMargin() {
        return columnMargin;
    }

    @Override
    public int getColumnIndexAtX(int x) {
        if (x < 0) {
            return -1;
        }
        int cc = getColumnCount();
        for (int column = 0; column < cc; column++) {
            x = x - getColumn(column).getWidth();
            if (x < 0) {
                return column;
            }
        }
        return -1;
    }

    @Override
    public int getTotalColumnWidth() {
        int total = 0;
        for (TableColumn c : tableColumns) {
            total += c.getWidth();
        }
        return total;
    }

    @Override
    public void setColumnSelectionAllowed(boolean flag) {
        columnSelectionAllowed = flag;
    }

    @Override
    public boolean getColumnSelectionAllowed() {
        return columnSelectionAllowed;
    }

    @Override
    public int[] getSelectedColumns() {
        return selectionModel.getSelectedIndices();
    }

    @Override
    public int getSelectedColumnCount() {
        return getSelectedColumns().length;
    }

    @Override
    public void setSelectionModel(swing.ListSelectionModel newModel) {
        selectionModel = newModel;
    }

    @Override
    public swing.ListSelectionModel getSelectionModel() {
        return selectionModel;
    }
}
