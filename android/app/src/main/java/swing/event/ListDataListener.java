package swing.event;

/** Stands in for javax.swing.event.ListDataListener on Android. */
public interface ListDataListener extends java.util.EventListener {
    void intervalAdded(ListDataEvent e);

    void intervalRemoved(ListDataEvent e);

    void contentsChanged(ListDataEvent e);
}
