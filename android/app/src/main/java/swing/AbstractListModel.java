package swing;

import swing.event.ListDataEvent;
import swing.event.ListDataListener;

import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for javax.swing.AbstractListModel on Android. */
public abstract class AbstractListModel<E> implements ListModel<E>, java.io.Serializable {
    private final CopyOnWriteArrayList<ListDataListener> listeners = new CopyOnWriteArrayList<>();

    @Override
    public void addListDataListener(ListDataListener l) {
        if (l != null) {
            listeners.add(l);
        }
    }

    @Override
    public void removeListDataListener(ListDataListener l) {
        listeners.remove(l);
    }

    public ListDataListener[] getListDataListeners() {
        return listeners.toArray(new ListDataListener[0]);
    }

    protected void fireContentsChanged(Object source, int index0, int index1) {
        ListDataEvent e = new ListDataEvent(source, ListDataEvent.CONTENTS_CHANGED, index0, index1);
        for (int i = listeners.size() - 1; i >= 0; i--) {
            listeners.get(i).contentsChanged(e);
        }
    }

    protected void fireIntervalAdded(Object source, int index0, int index1) {
        ListDataEvent e = new ListDataEvent(source, ListDataEvent.INTERVAL_ADDED, index0, index1);
        for (int i = listeners.size() - 1; i >= 0; i--) {
            listeners.get(i).intervalAdded(e);
        }
    }

    protected void fireIntervalRemoved(Object source, int index0, int index1) {
        ListDataEvent e = new ListDataEvent(source, ListDataEvent.INTERVAL_REMOVED, index0, index1);
        for (int i = listeners.size() - 1; i >= 0; i--) {
            listeners.get(i).intervalRemoved(e);
        }
    }
}
