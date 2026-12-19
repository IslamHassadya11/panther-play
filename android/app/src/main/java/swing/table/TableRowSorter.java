package swing.table;

import swing.RowFilter;
import swing.RowSorter;
import swing.SortOrder;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Stands in for javax.swing.table.TableRowSorter on Android: filters rows and sorts them by columns. */
public class TableRowSorter<M extends TableModel> extends RowSorter<M> {
    private M model;
    private final Map<Integer, Comparator<?>> comparators = new HashMap<>();
    private RowFilter<? super M, ? super Integer> filter;
    private List<SortKey> sortKeys = Collections.emptyList();
    private boolean sortsOnUpdates;
    private int maxSortKeys = 3;
    private int[] viewToModel;
    private int[] modelToView;

    public TableRowSorter() {
        this(null);
    }

    public TableRowSorter(M model) {
        setModel(model);
    }

    public void setModel(M model) {
        this.model = model;
        sort();
    }

    @Override
    public M getModel() {
        return model;
    }

    public void setComparator(int column, Comparator<?> comparator) {
        comparators.put(column, comparator);
    }

    public Comparator<?> getComparator(int column) {
        Comparator<?> c = comparators.get(column);
        if (c != null) {
            return c;
        }
        Class<?> columnClass = model.getColumnClass(column);
        if (columnClass == String.class) {
            return Collator.getInstance();
        }
        if (Comparable.class.isAssignableFrom(columnClass)) {
            return Comparator.naturalOrder();
        }
        return Collator.getInstance();
    }

    public void setRowFilter(RowFilter<? super M, ? super Integer> filter) {
        this.filter = filter;
        sort();
    }

    public RowFilter<? super M, ? super Integer> getRowFilter() {
        return filter;
    }

    public void setSortsOnUpdates(boolean sortsOnUpdates) {
        this.sortsOnUpdates = sortsOnUpdates;
    }

    public boolean getSortsOnUpdates() {
        return sortsOnUpdates;
    }

    public void setMaxSortKeys(int max) {
        maxSortKeys = max;
    }

    public void setSortable(int column, boolean sortable) {
    }

    @Override
    public void setSortKeys(List<? extends SortKey> keys) {
        List<SortKey> old = sortKeys;
        sortKeys = keys == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(keys));
        if (!sortKeys.equals(old)) {
            fireSortOrderChanged();
            sort();
        }
    }

    @Override
    public List<? extends SortKey> getSortKeys() {
        return sortKeys;
    }

    @Override
    public void toggleSortOrder(int column) {
        List<SortKey> keys = new ArrayList<>(sortKeys);
        SortKey sortKey;
        int sortIndex;
        for (sortIndex = keys.size() - 1; sortIndex >= 0; sortIndex--) {
            if (keys.get(sortIndex).getColumn() == column) {
                break;
            }
        }
        if (sortIndex == -1) {
            sortKey = new SortKey(column, SortOrder.ASCENDING);
            keys.add(0, sortKey);
        } else if (sortIndex == 0) {
            SortKey k = keys.get(0);
            keys.set(0, new SortKey(column, k.getSortOrder() == SortOrder.ASCENDING ? SortOrder.DESCENDING
                    : SortOrder.ASCENDING));
        } else {
            keys.remove(sortIndex);
            keys.add(0, new SortKey(column, SortOrder.ASCENDING));
        }
        if (keys.size() > maxSortKeys) {
            keys = keys.subList(0, maxSortKeys);
        }
        setSortKeys(keys);
    }

    /** Filters and sorts the rows again. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void sort() {
        if (model == null) {
            viewToModel = new int[0];
            modelToView = new int[0];
            return;
        }
        int n = model.getRowCount();
        List<Integer> rows = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (filter == null || ((RowFilter) filter).include(entry(i))) {
                rows.add(i);
            }
        }
        List<SortKey> keys = new ArrayList<>();
        for (SortKey k : sortKeys) {
            if (k.getSortOrder() != SortOrder.UNSORTED) {
                keys.add(k);
            }
        }
        if (!keys.isEmpty()) {
            rows.sort((a, b) -> {
                for (SortKey k : keys) {
                    Object va = model.getValueAt(a, k.getColumn());
                    Object vb = model.getValueAt(b, k.getColumn());
                    int result;
                    if (va == null) {
                        result = vb == null ? 0 : -1;
                    } else if (vb == null) {
                        result = 1;
                    } else {
                        Comparator c = getComparator(k.getColumn());
                        if (c instanceof Collator && !(va instanceof String)) {
                            result = c.compare(va.toString(), vb.toString());
                        } else {
                            result = c.compare(va, vb);
                        }
                    }
                    if (k.getSortOrder() == SortOrder.DESCENDING) {
                        result = -result;
                    }
                    if (result != 0) {
                        return result;
                    }
                }
                return a - b;
            });
        }
        viewToModel = rows.stream().mapToInt(Integer::intValue).toArray();
        modelToView = new int[n];
        java.util.Arrays.fill(modelToView, -1);
        for (int v = 0; v < viewToModel.length; v++) {
            modelToView[viewToModel[v]] = v;
        }
        fireRowSorterChanged(null);
    }

    private RowFilter.Entry<M, Integer> entry(int row) {
        return new RowFilter.Entry<M, Integer>() {
            @Override
            public M getModel() {
                return model;
            }

            @Override
            public int getValueCount() {
                return model.getColumnCount();
            }

            @Override
            public Object getValue(int index) {
                return model.getValueAt(row, index);
            }

            @Override
            public Integer getIdentifier() {
                return row;
            }
        };
    }

    @Override
    public int convertRowIndexToModel(int index) {
        if (viewToModel == null) {
            sort();
        }
        if (index < 0 || index >= viewToModel.length) {
            throw new IndexOutOfBoundsException("Invalid index");
        }
        return viewToModel[index];
    }

    @Override
    public int convertRowIndexToView(int index) {
        if (modelToView == null || modelToView.length != model.getRowCount()) {
            sort();
        }
        if (index < 0 || index >= modelToView.length) {
            throw new IndexOutOfBoundsException("Invalid index");
        }
        return modelToView[index];
    }

    @Override
    public int getViewRowCount() {
        if (viewToModel == null) {
            sort();
        }
        return viewToModel.length;
    }

    @Override
    public int getModelRowCount() {
        return model == null ? 0 : model.getRowCount();
    }

    @Override
    public void modelStructureChanged() {
        sort();
    }

    @Override
    public void allRowsChanged() {
        sort();
    }

    @Override
    public void rowsInserted(int firstRow, int endRow) {
        sort();
    }

    @Override
    public void rowsDeleted(int firstRow, int endRow) {
        sort();
    }

    @Override
    public void rowsUpdated(int firstRow, int endRow) {
        if (sortsOnUpdates || filter != null) {
            sort();
        }
    }

    @Override
    public void rowsUpdated(int firstRow, int endRow, int column) {
        rowsUpdated(firstRow, endRow);
    }
}
