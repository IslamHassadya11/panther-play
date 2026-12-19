package swing;

import swing.event.ListSelectionEvent;
import swing.event.ListSelectionListener;

import java.util.BitSet;
import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.DefaultListSelectionModel on Android. */
public class DefaultListSelectionModel implements ListSelectionModel, Cloneable, java.io.Serializable {
    private int selectionMode = MULTIPLE_INTERVAL_SELECTION;
    private final BitSet value = new BitSet(32);
    private int anchorIndex = -1;
    private int leadIndex = -1;
    private boolean isAdjusting;
    private final CopyOnWriteArrayList<ListSelectionListener> listeners = new CopyOnWriteArrayList<>();

    @Override
    public int getMinSelectionIndex() {
        return value.isEmpty() ? -1 : value.nextSetBit(0);
    }

    @Override
    public int getMaxSelectionIndex() {
        return value.isEmpty() ? -1 : value.length() - 1;
    }

    @Override
    public boolean getValueIsAdjusting() {
        return isAdjusting;
    }

    @Override
    public int getSelectionMode() {
        return selectionMode;
    }

    @Override
    public void setSelectionMode(int selectionMode) {
        this.selectionMode = selectionMode;
    }

    @Override
    public boolean isSelectedIndex(int index) {
        return index >= 0 && value.get(index);
    }

    @Override
    public boolean isSelectionEmpty() {
        return value.isEmpty();
    }

    @Override
    public void addListSelectionListener(ListSelectionListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    @Override
    public void removeListSelectionListener(ListSelectionListener l) {
        listeners.remove(l);
    }

    public ListSelectionListener[] getListSelectionListeners() {
        return listeners.toArray(new ListSelectionListener[0]);
    }

    protected void fireValueChanged(int firstIndex, int lastIndex, boolean isAdjusting) {
        ListSelectionEvent e = new ListSelectionEvent(this, firstIndex, lastIndex, isAdjusting);
        for (ListSelectionListener l : listeners) {
            l.valueChanged(e);
        }
    }

    private void changed(BitSet before) {
        if (before.equals(value)) {
            return;
        }
        BitSet x = (BitSet) before.clone();
        x.xor(value);
        int first = x.nextSetBit(0);
        int last = x.length() - 1;
        fireValueChanged(first, last, isAdjusting);
    }

    @Override
    public void setSelectionInterval(int index0, int index1) {
        if (index0 == -1 || index1 == -1) {
            return;
        }
        BitSet before = (BitSet) value.clone();
        if (selectionMode == SINGLE_SELECTION) {
            index0 = index1;
        }
        value.clear();
        value.set(Math.min(index0, index1), Math.max(index0, index1) + 1);
        anchorIndex = index0;
        leadIndex = index1;
        changed(before);
    }

    @Override
    public void addSelectionInterval(int index0, int index1) {
        if (index0 == -1 || index1 == -1) {
            return;
        }
        if (selectionMode != MULTIPLE_INTERVAL_SELECTION) {
            setSelectionInterval(index0, index1);
            return;
        }
        BitSet before = (BitSet) value.clone();
        value.set(Math.min(index0, index1), Math.max(index0, index1) + 1);
        anchorIndex = index0;
        leadIndex = index1;
        changed(before);
    }

    @Override
    public void removeSelectionInterval(int index0, int index1) {
        if (index0 == -1 || index1 == -1) {
            return;
        }
        BitSet before = (BitSet) value.clone();
        value.clear(Math.min(index0, index1), Math.max(index0, index1) + 1);
        changed(before);
    }

    @Override
    public void clearSelection() {
        BitSet before = (BitSet) value.clone();
        value.clear();
        changed(before);
    }

    @Override
    public void insertIndexInterval(int index, int length, boolean before) {
        int insMinIndex = before ? index : index + 1;
        BitSet old = (BitSet) value.clone();
        BitSet moved = new BitSet();
        for (int i = old.nextSetBit(0); i >= 0; i = old.nextSetBit(i + 1)) {
            moved.set(i >= insMinIndex ? i + length : i);
        }
        value.clear();
        value.or(moved);
        changed(old);
    }

    @Override
    public void removeIndexInterval(int index0, int index1) {
        int rmMinIndex = Math.min(index0, index1);
        int rmMaxIndex = Math.max(index0, index1);
        int gapLength = (rmMaxIndex - rmMinIndex) + 1;
        BitSet old = (BitSet) value.clone();
        BitSet moved = new BitSet();
        for (int i = old.nextSetBit(0); i >= 0; i = old.nextSetBit(i + 1)) {
            if (i < rmMinIndex) {
                moved.set(i);
            } else if (i > rmMaxIndex) {
                moved.set(i - gapLength);
            }
        }
        value.clear();
        value.or(moved);
        changed(old);
    }

    @Override
    public void setValueIsAdjusting(boolean isAdjusting) {
        boolean was = this.isAdjusting;
        this.isAdjusting = isAdjusting;
        if (was && !isAdjusting && !value.isEmpty()) {
            fireValueChanged(getMinSelectionIndex(), getMaxSelectionIndex(), false);
        }
    }

    @Override
    public int getAnchorSelectionIndex() {
        return anchorIndex;
    }

    @Override
    public int getLeadSelectionIndex() {
        return leadIndex;
    }

    @Override
    public void setAnchorSelectionIndex(int anchorIndex) {
        this.anchorIndex = anchorIndex;
    }

    @Override
    public void setLeadSelectionIndex(int leadIndex) {
        this.leadIndex = leadIndex;
    }

    @Override
    public Object clone() throws CloneNotSupportedException {
        return super.clone();
    }
}
