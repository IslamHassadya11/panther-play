package swing;

import swing.event.RowSorterEvent;
import swing.event.RowSorterListener;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.RowSorter on Android. */
public abstract class RowSorter<M> {
    private final CopyOnWriteArrayList<RowSorterListener> listeners = new CopyOnWriteArrayList<>();

    /** Stands in for javax.swing.RowSorter.SortKey on Android. */
    public static class SortKey {
        private final int column;
        private final SortOrder sortOrder;

        public SortKey(int column, SortOrder sortOrder) {
            if (sortOrder == null) {
                throw new IllegalArgumentException("sort order must be non-null");
            }
            this.column = column;
            this.sortOrder = sortOrder;
        }

        public final int getColumn() {
            return column;
        }

        public final SortOrder getSortOrder() {
            return sortOrder;
        }

        @Override
        public int hashCode() {
            return 17 * 37 + column + sortOrder.hashCode();
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof SortKey k && k.column == column && k.sortOrder == sortOrder;
        }
    }

    public RowSorter() {
    }

    public abstract M getModel();

    public abstract void toggleSortOrder(int column);

    public abstract int convertRowIndexToModel(int index);

    public abstract int convertRowIndexToView(int index);

    public abstract void setSortKeys(List<? extends SortKey> keys);

    public abstract List<? extends SortKey> getSortKeys();

    public abstract int getViewRowCount();

    public abstract int getModelRowCount();

    public abstract void modelStructureChanged();

    public abstract void allRowsChanged();

    public abstract void rowsInserted(int firstRow, int endRow);

    public abstract void rowsDeleted(int firstRow, int endRow);

    public abstract void rowsUpdated(int firstRow, int endRow);

    public abstract void rowsUpdated(int firstRow, int endRow, int column);

    public void addRowSorterListener(RowSorterListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    public void removeRowSorterListener(RowSorterListener l) {
        listeners.remove(l);
    }

    protected void fireSortOrderChanged() {
        RowSorterEvent e = new RowSorterEvent(this, RowSorterEvent.Type.SORT_ORDER_CHANGED);
        for (RowSorterListener l : listeners) {
            l.sorterChanged(e);
        }
    }

    protected void fireRowSorterChanged(int[] lastRowIndexToModel) {
        RowSorterEvent e = new RowSorterEvent(this, RowSorterEvent.Type.SORTED);
        for (RowSorterListener l : listeners) {
            l.sorterChanged(e);
        }
    }
}
