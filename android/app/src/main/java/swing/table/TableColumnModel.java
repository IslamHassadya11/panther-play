package swing.table;

import java.util.Enumeration;

/** Stands in for javax.swing.table.TableColumnModel on Android. */
public interface TableColumnModel {
    void addColumn(TableColumn aColumn);

    void removeColumn(TableColumn column);

    void moveColumn(int columnIndex, int newIndex);

    void setColumnMargin(int newMargin);

    int getColumnCount();

    Enumeration<TableColumn> getColumns();

    int getColumnIndex(Object columnIdentifier);

    TableColumn getColumn(int columnIndex);

    int getColumnMargin();

    int getColumnIndexAtX(int xPosition);

    int getTotalColumnWidth();

    void setColumnSelectionAllowed(boolean flag);

    boolean getColumnSelectionAllowed();

    int[] getSelectedColumns();

    int getSelectedColumnCount();

    void setSelectionModel(swing.ListSelectionModel newModel);

    swing.ListSelectionModel getSelectionModel();
}
