package swing.event;

/** Stands in for javax.swing.event.TableModelListener on Android. */
public interface TableModelListener extends java.util.EventListener {
    void tableChanged(TableModelEvent e);
}
